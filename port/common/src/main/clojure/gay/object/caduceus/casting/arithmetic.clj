(ns gay.object.caduceus.casting.arithmetic
  (:import (at.petrak.hexcasting.api.casting.arithmetic Arithmetic)
           (at.petrak.hexcasting.api.casting.arithmetic.operator OperatorBasic)
           (at.petrak.hexcasting.api.casting.arithmetic.predicates IotaMultiPredicate IotaPredicate)
           (at.petrak.hexcasting.api.casting.eval.vm SpellContinuation SpellContinuation$Done SpellContinuation$NotDone)
           (at.petrak.hexcasting.api.casting.iota ContinuationIota DoubleIota)
           (gay.object.caduceus CastingSupport)))

(defn- bottom-first [continuation]
  (loop [current continuation frames '()]
    (if (instance? SpellContinuation$NotDone current)
      (recur (.getNext ^SpellContinuation$NotDone current)
             (conj frames (.getFrame ^SpellContinuation$NotDone current)))
      frames)))

(defn- add [left right]
  (reduce #(.pushFrame ^SpellContinuation %1 %2) right (bottom-first left)))

(defn- make-op [arity op]
  (proxy [OperatorBasic]
    [arity (IotaMultiPredicate/all (IotaPredicate/ofType (CastingSupport/continuationType)))]
    (apply [iotas _env]
      (apply op (map #(.getContinuation ^ContinuationIota %) iotas)))))

(deftype ContinuationArithmetic []
  Arithmetic
  (arithName [_this] "continuation_ops")
  (opTypes [_this] [Arithmetic/ABS Arithmetic/ADD Arithmetic/CONS Arithmetic/UNCONS])
  (getOperator [_this pattern]
    (condp = pattern
      Arithmetic/ABS
      (make-op 1 #(vector (DoubleIota/new (double (count (bottom-first %))))))

      Arithmetic/ADD
      (make-op 2 #(vector (ContinuationIota/new (add %1 %2))))

      Arithmetic/CONS
      (make-op 2 (fn [left right]
                   [(ContinuationIota/new
                      (if (instance? SpellContinuation$NotDone right)
                        (.pushFrame ^SpellContinuation left (.getFrame ^SpellContinuation$NotDone right))
                        left))]))

      Arithmetic/UNCONS
      (make-op 1 (fn [cont]
                   (if (instance? SpellContinuation$NotDone cont)
                     [(ContinuationIota/new (.getNext ^SpellContinuation$NotDone cont))
                      (ContinuationIota/new (.pushFrame SpellContinuation$Done/INSTANCE
                                                        (.getFrame ^SpellContinuation$NotDone cont)))]
                     [(ContinuationIota/new cont) (ContinuationIota/new cont)]))))))
