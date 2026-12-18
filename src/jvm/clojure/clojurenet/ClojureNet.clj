;;  MIT License
;;
;;  Copyright (c) 2026-2027 MASES s.r.l.
;;
;;  Permission is hereby granted, free of charge, to any person obtaining a copy
;;  of this software and associated documentation files (the "Software"), to deal
;;  in the Software without restriction, including without limitation the rights
;;  to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
;;  copies of the Software, and to permit persons to whom the Software is
;;  furnished to do so, subject to the following conditions:
;;
;;  The above copyright notice and this permission notice shall be included in all
;;  copies or substantial portions of the Software.
;;
;;  THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
;;  IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
;;  FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
;;  AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
;;  LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
;;  OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
;;  SOFTWARE.

(ns clojurenet.ClojureNet
  "Entry point of ClojureNet: initialization of JCOReflector, and so of JCOBridge.

  `init` is called by the main function of the application before the first use of a reflected
  class. The runtime must have been prepared (JCOReflector -preparedefaultrt) and JCOBridge.jar must
  be in the classpath (see the documentation); the options of JCOReflector, such as
  -preparedefaultrtandrun, are part of the arguments and are interpreted by JCOReflector. The namespace works with every JCOReflector runtime (net462, net10.0, net11.0):
  the JCOReflector class has the same name in all of them."
  (:import [org.mases.jcobridge.netreflection JCOReflector]))

(defn init
  "Forwards the command line arguments to JCOReflector/init, which hands them to JCOBridge.
  `args` is a sequence of strings (the `& args` of -main, possibly nil)."
  ([] (init nil))
  ([args]
   (let [^"[Ljava.lang.String;" arr (into-array String args)]
     (JCOReflector/init arr))))
