# ClojureNet

Clojure support for [JCOReflector](https://github.com/masesgroup/JCOReflector): use .NET types from Clojure on the JVM with the usual `deps.edn` / Leiningen workflow.

> Early draft: the API and the project structure are still evolving.

## Artifacts

One artifact per supported .NET runtime, like JCOReflector. Each one brings the matching `jcoreflector_*` artifact as a transitive dependency.

> Note: the JCOReflector jar embeds the JCOBridge runtime as nested files, which the JVM cannot load from the classpath: the runtime must be prepared once and `JCOBridge.jar` added to the classpath. See [Using the runtime](#using-the-runtime).

| Runtime | Artifact |
|---|---|
| .NET Framework 4.6.2 | `com.masesgroup/clojurenet_net462` |
| .NET 10 | `com.masesgroup/clojurenet_net10.0` |
| .NET 11 | `com.masesgroup/clojurenet_net11.0` |

```clojure
;; deps.edn
{:deps {com.masesgroup/clojurenet_net10.0 {:mvn/version "0.1.0.0"}}}
```

```clojure
;; Leiningen
[com.masesgroup/clojurenet_net10.0 "0.1.0.0"]
```

To use a different JCOReflector version, declare `com.masesgroup/jcoreflector_net10.0` explicitly in your project: your declaration wins over the transitive one.

## Using the runtime

The runtime is extracted from the JCOReflector jar into the `runtime` folder of the working directory, in two steps.

```bash
# 1. once: extract the runtime (JCOBridge.jar and the native libraries) into ./runtime
mkdir -p runtime
java -cp "$(clojure -Spath)" clojure.main -e "(try (org.mases.jcobridge.netreflection.JCOReflector/initRT (str 'runtime)) (catch Throwable _ nil))"

# 2. start the application with JCOBridge.jar in the classpath
clojure -M:runtime -m my.main
```

`initRT` extracts the runtime and then initializes JCOBridge, which is not in the classpath yet: the call ends with an error, which the code above ignores, but the files are already extracted. Check that `runtime/JCOBridge.jar` exists. The native libraries are found next to it.

The `runtime` alias adds `runtime/JCOBridge.jar` to the classpath; it must be defined in the `deps.edn` of the application, and used only after step 1:

```clojure
{:aliases {:runtime {:extra-paths ["runtime/JCOBridge.jar"]}}}
```

The main function passes its arguments to JCOReflector, which hands them to JCOBridge (`init` starts with `setCommandLineArgs`), through `clojurenet.ClojureNet`:

```clojure
(ns my.main
  (:require [clojurenet.ClojureNet :as net]))

(defn -main [& args]
  (net/init args))
```

Add `runtime/` and `JCOReflector.log` to the files ignored by the version control.

## Generics

Clojure cannot create the anonymous generic subclass that JCOReflector needs to know the type arguments (`new List_1<T>() {}` in Java), because `proxy` and `gen-class` do not emit the generic `Signature` attribute. `clojurenet.GenericSupport` generates such a class at runtime:

```clojure
(require '[clojurenet.GenericSupport :as gen])

;; `super` is a JCOReflector class with a public no-arg constructor,
;; `type-args` the vector of classes used as generic arguments,
;; `impls` (optional) maps method names to the Clojure fns implementing them.
(gen/new-generic super [type-arg] {"Invoke" (fn [x] ...)})
```

## Building

The sources live in `src/jvm`. The reference POM `src/jvm/pom/pom.xml` is the source of truth for versions and dependencies; `deps.edn` has one alias per runtime for development.

The POMs of the frameworks (`pom_<framework>.xml`) are temporary: `generate-poms` creates them from the reference POM (they are ignored by git), and `package-jars` and the deploy use them.

```
cd src/jvm
clj -T:build generate-poms :framework '"net10.0"'  # pom_net10.0.xml (without :framework, all of them)
clj -T:build package-jars :framework '"net10.0"'   # jar, sources and javadoc under target/
clj -M:net10.0:runtime                             # REPL with the net10.0 runtime, after extracting the runtime
```

The version of ClojureNet is the `<version>` of the reference POM: the workflow `update_version.yaml` changes it.

## Tests

The tests (`tests/jvm`) come from JCOReflector. Each one is a class with a `-main` (`generics.*`, `hierarchy.*`, `mscorlib.*`, `nettest.*`, `refout.*`), AOT-compiled and launched one by one by `.github/workflows/run_jvm_tests.py` following `.github/workflows/jvm_tests.list`. They need a .NET runtime and a JCOBridge license, so they run in CI. `generics.TestSupport` holds the assertions shared by the generics tests.

## Version of JCOReflector

The version of JCOReflector used by the build and by the tests is the property `jcoreflector.version` of `src/jvm/pom/pom.xml`, the reference POM: it is the only place to change (Dependabot updates it). The dependency of the reference POM is the net462 one, because the versions are always published together: `generate-poms` uses the same version for the artifact of every framework. The version can be overridden without touching any file:

```bash
# tests: the build.clj task reads JCOREFLECTOR_VERSION, if not empty, instead of the property
JCOREFLECTOR_VERSION=<version> clojure -T:build classpath :framework '"net10.0"'

# Maven, on the generated POM
mvn -f pom_net10.0.xml -Djcoreflector.version=<version> verify
```

The workflow `build_and_test.yaml`, when started manually, has the input `JCOReflectorVersion` for the same purpose. The aliases of `deps.edn` (`:net462`, `:net10.0`, `:net11.0`) are only for the REPL: `deps.edn` is data and cannot use properties, so their versions are kept equal to the reference POM by hand.

## Trademarks & Legal Notice

ClojureNet is an independent open-source project and is not affiliated with, sponsored by, or endorsed by Cognitect, Inc., Nubank, or Microsoft Corporation.

Clojure is a registered trademark of Cognitect, Inc. .NET is a registered trademark of Microsoft Corporation. All other trademarks are the property of their respective owners.
