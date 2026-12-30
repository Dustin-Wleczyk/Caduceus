(ns gay.object.caduceus.casting.actions.go-to
  (:import (at.petrak.hexcasting.api.casting OperatorUtils)
           (at.petrak.hexcasting.api.casting.castables Action)
           (at.petrak.hexcasting.api.casting.eval OperationResult)
           (at.petrak.hexcasting.api.casting.eval.vm FrameEvaluate SpellContinuation$NotDone)
           (at.petrak.hexcasting.api.casting.mishaps MishapNotEnoughArgs)
           (gay.object.caduceus CastingSupport GotoFrame MishapNoGoto)))

(deftype OpSetupGoto []
  Action
  (operate [_this _env image cont]
    (let [stack (.getStack image)
          size (.size stack)]
      (when (zero? size)
        (throw (MishapNotEnoughArgs/new 1 0)))
      (let [code (OperatorUtils/getList stack (dec size) size)]
        (OperationResult/new
          (CastingSupport/withStack (.withUsedOp image) (.init stack))
          []
          (-> cont
              (.pushFrame (GotoFrame/new code))
              (.pushFrame (FrameEvaluate/new code true)))
          (CastingSupport/hermesSound))))))

(defn get-goto [cont]
  (loop [current cont]
    (if (instance? SpellContinuation$NotDone current)
      (if (instance? GotoFrame (.getFrame ^SpellContinuation$NotDone current))
        current
        (recur (.getNext ^SpellContinuation$NotDone current)))
      (throw (MishapNoGoto/new)))))

(deftype OpGoto []
  Action
  (operate [_this _env image cont]
    (let [stack (.getStack image)
          size (.size stack)]
      (when (zero? size)
        (throw (MishapNotEnoughArgs/new 1 0)))
      (let [^SpellContinuation$NotDone boundary (get-goto cont)
            code (.code ^GotoFrame (.getFrame boundary))
            code-size (.size code)
            index (OperatorUtils/getIntBetween stack (dec size) (- code-size) code-size size)
            new-cont (if (= index code-size)
                       (.getNext boundary)
                       (.pushFrame boundary (FrameEvaluate/new
                         (.drop code (if (neg? index) (+ code-size index) index))
                         true)))]
        (OperationResult/new
          (CastingSupport/withStack (.withUsedOp image) (.init stack))
          []
          new-cont
          (CastingSupport/normalSound))))))
