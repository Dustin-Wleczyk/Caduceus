package gay.object.caduceus.mixin;

import at.petrak.hexcasting.api.casting.eval.vm.ContinuationFrame;
import at.petrak.hexcasting.api.casting.eval.vm.SpellContinuation;
import gay.object.caduceus.MarkedFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = {SpellContinuation.Done.class, SpellContinuation.NotDone.class}, remap = false)
abstract class MarkFrameSuccessor {
    @ModifyVariable(method = "pushFrame", at = @At("HEAD"), argsOnly = true)
    private ContinuationFrame caduceus$inheritMark(ContinuationFrame pushed) {
        return MarkedFrame.inherit((SpellContinuation) (Object) this, pushed);
    }
}
