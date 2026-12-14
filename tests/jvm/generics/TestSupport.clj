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

(ns generics.TestSupport
  "Assertions shared by the generics tests. They inspect, through the JVM reflection API,
  the generic Signature of the classes produced by clojurenet.GenericSupport/new-generic."
  (:import [java.lang.reflect ParameterizedType TypeVariable]))

(defn assert-closed [tp raw argument]
  (when-not (instance? ParameterizedType tp)
    (throw (AssertionError. (str "Expected " (.getSimpleName ^Class raw) "<" (.getSimpleName ^Class argument) ">, got " tp))))
  (when-not (identical? (.getRawType ^ParameterizedType tp) raw)
    (throw (AssertionError. (str "Expected raw type " (.getSimpleName ^Class raw) ", got " (.getRawType ^ParameterizedType tp)))))
  (when-not (identical? (aget (.getActualTypeArguments ^ParameterizedType tp) 0) argument)
    (throw (AssertionError. (str "Expected type argument " (.getSimpleName ^Class argument) ", got " (aget (.getActualTypeArguments ^ParameterizedType tp) 0))))))

(defn assert-parameterized [tp raw declaring variable-name]
  (when-not (instance? ParameterizedType tp)
    (throw (AssertionError. (str "Expected " (.getSimpleName ^Class raw) "<" variable-name ">, got " tp))))
  (when-not (identical? (.getRawType ^ParameterizedType tp) raw)
    (throw (AssertionError. (str "Expected raw type " (.getSimpleName ^Class raw) ", got " (.getRawType ^ParameterizedType tp)))))
  (let [argument (aget (.getActualTypeArguments ^ParameterizedType tp) 0)]
    (when-not (and (instance? TypeVariable argument)
                   (identical? (.getGenericDeclaration ^TypeVariable argument) declaring)
                   (= (.getName ^TypeVariable argument) variable-name))
      (throw (AssertionError. (str "Expected type variable " variable-name " of " (.getSimpleName ^Class declaring) ", got " argument))))))
