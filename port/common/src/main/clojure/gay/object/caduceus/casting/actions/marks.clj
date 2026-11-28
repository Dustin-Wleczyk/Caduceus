(ns gay.object.caduceus.casting.actions.marks
  (:require [gay.object.caduceus.casting.actions.delimcc :as delimcc])
  (:import (at.petrak.hexcasting.api.casting.castables Action)
           (at.petrak.hexcasting.api.casting.eval OperationResult)
           (at.petrak.hexcasting.api.casting.iota ContinuationIota)
           (at.petrak.hexcasting.api.casting.mishaps MishapInvalidIota MishapNotEnoughArgs)
           (gay.object.caduceus CastingSupport MarkedFrame)))

(defn- result [image stack cont]
  (OperationResult/new
    (CastingSupport/withStack (.withUsedOp image) stack)
    [] cont (CastingSupport/normalSound)))

(defn- top [stack]
  (when (.isEmpty stack)
    (throw (MishapNotEnoughArgs/new 1 0)))
  (.last stack))

(deftype OpReadLocalMark []
  Action
  (operate [_this _env image cont]
    (result image (.appended (.getStack image) (MarkedFrame/read cont)) cont)))

(deftype OpReadIotaMark []
  Action
  (operate [_this _env image cont]
    (let [stack (.getStack image)
          iota (top stack)]
      (when-not (instance? ContinuationIota iota)
        (throw (MishapInvalidIota/ofType iota 0 "continuation")))
      (result image (.appended (.init stack) (MarkedFrame/read (.getContinuation ^ContinuationIota iota))) cont))))

(deftype OpWriteLocalMark []
  Action
  (operate [_this env image cont]
    (let [stack (.getStack image)
          mark (top stack)]
      (delimcc/assert-valid-mark mark env)
      (result image (.init stack) (MarkedFrame/write cont mark)))))
