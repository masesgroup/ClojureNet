---
title: APIs of ClojureNet
_description: API reference of the Clojure namespaces of ClojureNet.
---

# ClojureNet API

# Table of contents
-  [`clojurenet.ClojureNet`](#clojurenet.clojurenet)  - Entry point of ClojureNet: initialization of JCOReflector, and so of JCOBridge.
    -  [`init`](#clojurenet.clojurenet/init) - Forwards the command line arguments to JCOReflector/init, which hands them to JCOBridge.
-  [`clojurenet.GenericSupport`](#clojurenet.genericsupport)  - Clojure cannot declare <code>new List_1&lt;T&gt;() {}</code>: proxy and gen-class do not write the generic Signature attribute of the superclass, which is what JCOReflector reads to learn the type arguments.
    -  [`new-generic`](#clojurenet.genericsupport/new-generic) - Creates an instance of an anonymous-like subclass of super parameterized with type-args (a vector of classes).

-----
# <a name="clojurenet.clojurenet">clojurenet.ClojureNet</a>


Entry point of ClojureNet: initialization of JCOReflector, and so of JCOBridge.

  [`init`](#clojurenet.clojurenet/init) is called by the main function of the application before the first use of a reflected
  class. The runtime must have been extracted and JCOBridge.jar must be in the classpath (see the
  documentation). The namespace works with every JCOReflector runtime (net462, net10.0, net11.0):
  the JCOReflector class has the same name in all of them.




## <a name="clojurenet.clojurenet/init">`init`</a>
``` clojure
(init)
(init args)
```
Function.

Forwards the command line arguments to JCOReflector/init, which hands them to JCOBridge.
  `args` is a sequence of strings (the `& args` of -main, possibly nil).
<p><sub><a href="https://github.com/masesgroup/ClojureNet/blob/b17562233bec764879b5b909d2d886d4ff1f687cd0e8b1cf21c8a6fa750c2495/src/jvm/clojure/clojurenet/ClojureNet.clj#L32-L38">Source</a></sub></p>

-----
# <a name="clojurenet.genericsupport">clojurenet.GenericSupport</a>


Clojure cannot declare `new List_1<T>() {}`: proxy and gen-class do not write the generic
  Signature attribute of the superclass, which is what JCOReflector reads to learn the type
  arguments. This namespace generates, at runtime, the same kind of class javac produces for
  an anonymous generic subclass: a public no-arg subclass whose Signature is
  Super<TypeArg1, ...>. Methods named in `impls` are overridden and forwarded to Clojure fns.

  Entry point: [`new-generic`](#clojurenet.genericsupport/new-generic). The namespace does not depend on any JCOReflector runtime
  (net462, net10.0, net11.0): it only needs the JVM and the ASM bundled with Clojure.




## <a name="clojurenet.genericsupport/new-generic">`new-generic`</a>
``` clojure
(new-generic super type-args)
(new-generic super type-args impls)
```
Function.

Creates an instance of an anonymous-like subclass of super parameterized with type-args
  (a vector of classes). impls maps a method name to the fn that implements it, e.g.
  {"Invoke" (fn [x y] 0)}; the fn receives the (boxed) arguments of the method.
<p><sub><a href="https://github.com/masesgroup/ClojureNet/blob/b17562233bec764879b5b909d2d886d4ff1f687cd0e8b1cf21c8a6fa750c2495/src/jvm/clojure/clojurenet/GenericSupport.clj#L182-L192">Source</a></sub></p>
