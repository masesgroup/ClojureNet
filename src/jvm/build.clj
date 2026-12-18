(ns build
  "Packaging of the ClojureNet jars. One jar per supported .NET runtime:
   the Clojure sources are identical, only the JCOReflector dependency changes.
   pom/pom.xml is the reference POM: generate-poms derives from it one pom_<framework>.xml per
   framework (temporary, git-ignored), used by package-jars and by the deploy.
   Usage: clj -T:build generate-poms :framework '\"net10.0\"'   (no :framework: all of them)
          clj -T:build package-jars :framework '\"net10.0\"'
          clj -T:build sync-deps   (versions of deps.edn equal to the ones of pom/pom.xml)"
  (:require [clojure.string :as str]
            [clojure.tools.build.api :as b]
            [clojure.xml :as xml]))

(def class-dir "target/classes")

(defn- pom-field
  "Value of a top-level element of the pom (e.g. :version, :artifactId)."
  [pom-file tag]
  (->> (:content (xml/parse pom-file))
       (filter #(= tag (:tag %)))
       first
       :content
       first))

(def ^:private base-pom "pom/pom.xml")

(def ^:private frameworks
  "Supported frameworks and the name shown in the POM."
  [["net462" ".NET Framework 4.6.2"]
   ["net10.0" ".NET 10"]
   ["net11.0" ".NET 11"]])

(def ^:private jcoreflector-marker
  "The reference POM depends on the net462 artifact: it is always published with the others."
  "<artifactId>jcoreflector_net462</artifactId>")

(defn generate-poms
  "Creates pom_<framework>.xml from the reference pom/pom.xml, for the framework given or, without
   :framework, for all of them. Replaces the placeholders and the artifactId of JCOReflector.
   Usage: clojure -T:build generate-poms :framework '\"net10.0\"'"
  [{:keys [framework]}]
  (let [base (slurp base-pom :encoding "UTF-8")
        selected (filter (fn [[fw _]] (or (nil? framework) (= fw framework))) frameworks)]
    (when-not (str/includes? base jcoreflector-marker)
      (throw (ex-info "JCOReflector dependency not found in the reference POM" {:file base-pom})))
    (when (empty? selected)
      (throw (ex-info "Unknown framework" {:framework framework :supported (map first frameworks)})))
    (doseq [[fw fw-name] selected]
      (let [file (str "pom_" fw ".xml")]
        (spit file
              (-> base
                  (str/replace jcoreflector-marker (str "<artifactId>jcoreflector_" fw "</artifactId>"))
                  (str/replace "POM_FRAMEWORK_NAME_PLACEHOLDER" fw-name)
                  (str/replace "POM_FRAMEWORK_PLACEHOLDER" fw))
              :encoding "UTF-8")
        (binding [*out* *err*] (println "Generated" file))))))

(defn clean [_]
  (b/delete {:path "target"}))

(defn package-jars
  [{:keys [framework]}]
  (clean nil)
  (let [pom-file    (str "pom_" framework ".xml")
        ;; artifactId and version come from the pom, the single source of truth, as for Maven
        artifact    (pom-field pom-file :artifactId)
        ver         (pom-field pom-file :version)
        target-jar  (format "target/%s-%s.jar" artifact ver)
        sources-jar (format "target/%s-%s-sources.jar" artifact ver)
        javadoc-jar (format "target/%s-%s-javadoc.jar" artifact ver)
        javadoc-dir "target/javadoc-empty"]
    (b/copy-dir {:src-dirs ["clojure"] :target-dir class-dir})
    (b/jar {:class-dir class-dir :jar-file target-jar})
    (b/jar {:class-dir "clojure" :jar-file sources-jar})
    ;; Maven Central requires a javadoc jar; the API documentation is published elsewhere
    (b/delete {:path javadoc-dir})
    (.mkdirs (java.io.File. javadoc-dir))
    (spit (str javadoc-dir "/README.txt")
          "API documentation: https://github.com/masesgroup/ClojureNet\n")
    (b/jar {:class-dir javadoc-dir :jar-file javadoc-jar})))

(defn- pom-property
  "Value of a property of the pom (e.g. :jcoreflector.version)."
  [pom-file prop]
  (->> (:content (xml/parse pom-file))
       (filter #(= :properties (:tag %)))
       first
       :content
       (filter #(= prop (:tag %)))
       first
       :content
       first))

(defn classpath
  "Prints the classpath of the project for a framework, like clojure -Spath -M:<framework>, with the
   JCOReflector version taken from the environment variable JCOREFLECTOR_VERSION if it is not empty,
   otherwise from the property jcoreflector.version of the reference pom/pom.xml: it is the place
   where the version is changed (Dependabot). The version of Clojure is the property clojure.version of
   the same pom, so deps.edn does not need to follow it. The snapshot repository is always available.
   Usage: clojure -T:build classpath :framework '\"net10.0\"'"
  [{:keys [framework]}]
  (let [from-env (System/getenv "JCOREFLECTOR_VERSION")
        version  (if (seq from-env)
                   from-env
                   (pom-property base-pom :jcoreflector.version))
        clj-ver  (pom-property base-pom :clojure.version)
        lib      (symbol "com.masesgroup" (str "jcoreflector_" framework))]
    (when-not version
      (throw (ex-info "JCOReflector version not found" {:framework framework})))
    (let [basis (b/create-basis
                 {:project "deps.edn"
                  :aliases [(keyword framework) :jcoreflector-version]
                  :extra   {:mvn/repos {"central-snapshots" {:url "https://central.sonatype.com/repository/maven-snapshots/"}}
                            :aliases   {:jcoreflector-version
                                        {:override-deps (cond-> {lib {:mvn/version version}}
                                                          clj-ver (assoc 'org.clojure/clojure {:mvn/version clj-ver}))}}}})]
      (binding [*out* *err*] (println "JCOReflector version:" version "- Clojure version:" clj-ver))
      (println (str/join java.io.File/pathSeparator (:classpath-roots basis))))))

(defn- aligned-deps
  "Text of deps.edn with the versions of Clojure and of JCOReflector equal to the ones of the reference pom.
   deps.edn is data and cannot use the properties: the aliases are only for the REPL."
  [text]
  (let [clj (pom-property base-pom :clojure.version)
        jco (pom-property base-pom :jcoreflector.version)
        q   #(java.util.regex.Matcher/quoteReplacement %)]
    (when-not (and clj jco)
      (throw (ex-info "Versions not found in the reference pom" {:clojure clj :jcoreflector jco})))
    (-> text
        (str/replace #"(org\.clojure/clojure \{:mvn/version \")[^\"]*(\")" (str "$1" (q clj) "$2"))
        (str/replace #"(com\.masesgroup/jcoreflector_[\w.]+ \{:mvn/version \")[^\"]*(\")" (str "$1" (q jco) "$2")))))

(defn sync-deps
  "Aligns the versions of Clojure and of JCOReflector in deps.edn with the properties clojure.version and
   jcoreflector.version of the reference pom/pom.xml. Usage: clojure -T:build sync-deps"
  [_]
  (let [text    (slurp "deps.edn" :encoding "UTF-8")
        aligned (aligned-deps text)]
    (if (= text aligned)
      (println "deps.edn is already aligned with pom/pom.xml")
      (do (spit "deps.edn" aligned :encoding "UTF-8")
          (println "deps.edn aligned with pom/pom.xml")))))

(defn check-deps
  "Fails if deps.edn is not aligned with the reference pom/pom.xml. Usage: clojure -T:build check-deps"
  [_]
  (when (not= (slurp "deps.edn" :encoding "UTF-8") (aligned-deps (slurp "deps.edn" :encoding "UTF-8")))
    (throw (ex-info "deps.edn is not aligned with pom/pom.xml: run clojure -T:build sync-deps" {})))
  (println "deps.edn is aligned with pom/pom.xml"))
