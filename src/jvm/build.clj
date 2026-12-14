(ns build
  "Packaging of the ClojureNet jars. One jar per supported .NET runtime:
   the Clojure sources are identical, only the JCOReflector dependency declared in
   pom_<framework>.xml changes. Usage: clj -T:build package-jars :framework '\"net10.0\"'"
  (:require [clojure.tools.build.api :as b]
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
