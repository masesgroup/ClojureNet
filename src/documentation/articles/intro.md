---
title: NetClj (use .NET from Clojure™)
_description: NetClj makes the .NET types reflected by JCOReflector easy to use from Clojure™ on the JVM™.
---

# NetClj (use .NET from Clojure™)

NetClj brings [JCOReflector](https://jcoreflector.masesgroup.com/) into the Clojure™ world in a simpler way.

JCOReflector generates Java™ classes that wrap the .NET types, and JCOBridge runs the .NET runtime in the same process of the JVM™. The generated classes can be used from any JVM™ language, Clojure included: NetClj adds what a Clojure project needs to use them comfortably.

## What NetClj provides

- **One artifact for each .NET flavor**: `netclj_net462`, `netclj_net10.0` and `netclj_net11.0`, published on Maven Central. Each one depends on the JCOReflector artifact of the same flavor, so a project declares a single dependency. See [Using NetClj](usage.md).
- **`netclj.NetClj`**, the entry point of the library: `init` forwards the command-line arguments of the application to JCOReflector, which initializes JCOBridge. See [Using NetClj](usage.md).
- **`netclj.GenericSupport`**, a helper to create the instances of the generic classes and delegates reflected by JCOReflector: Clojure cannot write the anonymous subclass that Java uses to give the type arguments. See [Generics support](generics.md).
- **The tests of JCOReflector for Clojure**, in `tests/jvm`, which are also the examples of the idioms described in the articles.

## Where to go next

- [Using NetClj](usage.md): dependencies, preparation of the runtime and the first program.
- [Generics support (experimental)](generics.md): how to use the generic .NET types from Clojure.
- [Professional support](support.md): support and services offered by MASES Group.

## Trademarks & Legal Notice

NetClj is an independent open-source project and is not affiliated with, sponsored by, or endorsed by Cognitect, Inc., Nubank, or Microsoft Corporation.

Clojure is a registered trademark of Cognitect, Inc. .NET is a registered trademark of Microsoft Corporation. All other trademarks are the property of their respective owners.
