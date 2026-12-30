(ns gay.object.caduceus.casting.actions.delimcc
  (:import (at.petrak.hexcasting.api.casting OperatorUtils)
           (at.petrak.hexcasting.api.casting.castables Action)
           (at.petrak.hexcasting.api.casting.eval.vm SpellContinuation$Done SpellContinuation$NotDone)
           (at.petrak.hexcasting.api.casting.iota Iota NullIota)
           (at.petrak.hexcasting.api.casting.mishaps MishapInvalidIota MishapNotEnoughArgs MishapOthersName)
           (gay.object.caduceus CastingSupport DelimitedContinuation MishapNoPrompt PromptFrame)))

(defn assert-valid-mark [mark env]
  (when (> (.size ^Iota mark) 1)
    (throw (MishapInvalidIota/ofType mark 0 "continuation_mark")))
  (when-let [true-name (MishapOthersName/getTrueNameMishapFromDatum (.getWorld env) mark nil)]
    (throw true-name)))

(deftype OpPrompt []
  Action
  (operate [_this env image cont]
    (CastingSupport/operateEval env image (.pushFrame cont (PromptFrame/new (NullIota/new))))))

(deftype OpPromptAt []
  Action
  (operate [_this env image cont]
    (let [stack (.getStack image)]
      (when (< (.size stack) 2)
        (throw (MishapNotEnoughArgs/new 2 (.size stack))))
      (let [mark (.last stack)]
        (assert-valid-mark mark env)
        (CastingSupport/operateEval env (CastingSupport/withStack image (.init stack))
                  (.pushFrame cont (PromptFrame/new mark)))))))

(defn split-at-prompt [cont mark]
  (loop [slice '() current cont]
    (if (instance? SpellContinuation$NotDone current)
      (let [frame (.getFrame ^SpellContinuation$NotDone current)]
        (if (and (instance? PromptFrame frame) (Iota/tolerates mark (.mark ^PromptFrame frame)))
          [(reduce #(.pushFrame %1 %2) SpellContinuation$Done/INSTANCE slice) current]
          (recur (conj slice frame) (.getNext ^SpellContinuation$NotDone current))))
      (throw (MishapNoPrompt/new)))))

(defn- control [env image cont marked?]
  (let [stack (.getStack image)
        size (.size stack)
        argc (if marked? 2 1)]
    (when (< size argc)
      (throw (MishapNotEnoughArgs/new argc size)))
    (let [mark (if marked? (.last stack) (NullIota/new))
          [slice next] (split-at-prompt cont mark)
          body (OperatorUtils/getEvaluatable stack (- size argc) size)]
      (CastingSupport/execEval env image next
             (.appended (.dropRight stack argc) (DelimitedContinuation/new slice))
             body))))

(deftype OpControl []
  Action
  (operate [_this env image cont]
    (control env image cont false)))

(deftype OpControlAt []
  Action
  (operate [_this env image cont]
    (control env image cont true)))
