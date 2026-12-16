(ns build
  "Packaging of the ClojureNet jars. One jar per supported .NET runtime:
   the Clojure sources are identical, only the JCOReflector dependency declared in
   pom_<framework>.xml changes. Usage: clj -T:build package-jars :framework '\"net10.0\"'"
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

(defn clean [_]
  (b/delete {:path "target"}))

(defn package-jars
  [{:keys [framework]}]
  (clean nil)
  (let [pom-file    (str "pom_" framework ".xml")
        ;; artifactId comes from the child pom, the version from the parent pom.xml (the children inherit it), as for Maven
        artifact    (pom-field pom-file :artifactId)
        ver         (pom-field "pom.xml" :version)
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
   otherwise from the property jcoreflector.version of the parent pom.xml: it is the place
   where the version is changed. The snapshot repository is always available, to test a SNAPSHOT.
   Usage: clojure -T:build classpath :framework '\"net10.0\"'"
  [{:keys [framework]}]
  (let [from-env (System/getenv "JCOREFLECTOR_VERSION")
        version  (if (seq from-env)
                   from-env
                   (pom-property "pom.xml" :jcoreflector.version))
        lib      (symbol "com.masesgroup" (str "jcoreflector_" framework))]
    (when-not version
      (throw (ex-info "JCOReflector version not found" {:framework framework})))
    (let [basis (b/create-basis
                 {:project "deps.edn"
                  :aliases [(keyword framework) :jcoreflector-version]
                  :extra   {:mvn/repos {"central-snapshots" {:url "https://central.sonatype.com/repository/maven-snapshots/"}}
                            :aliases   {:jcoreflector-version {:override-deps {lib {:mvn/version version}}}}}})]
      (binding [*out* *err*] (println "JCOReflector version:" version))
      (println (str/join java.io.File/pathSeparator (:classpath-roots basis))))))
