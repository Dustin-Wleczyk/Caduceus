package gay.object.caduceus;

import at.petrak.hexcasting.api.casting.castables.Action;
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.eval.OperationResult;
import at.petrak.hexcasting.api.casting.eval.sideeffects.EvalSound;
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage;
import at.petrak.hexcasting.api.casting.eval.vm.SpellContinuation;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.IotaType;
import at.petrak.hexcasting.api.utils.TreeList;
import com.mojang.datafixers.util.Either;
import java.util.function.Supplier;

/** Casting operations and resolved registry values used by the common Java and AOT code. */
public final class CastingSupport {
    private static Bindings bindings;

    private CastingSupport() {}

    interface EvalExec {
        OperationResult exec(CastingEnvironment env, CastingImage image, SpellContinuation continuation,
                             TreeList<Iota> stack, Either<Iota, TreeList<Iota>> body);
    }

    record Bindings(Action eval, EvalExec exec, Supplier<EvalSound> normal, Supplier<EvalSound> hermes,
                    Supplier<EvalSound> nothing, Supplier<? extends IotaType<?>> continuationType) {}

    static void bind(Bindings values) {
        bindings = values;
    }

    public static CastingImage withStack(CastingImage image, TreeList<Iota> stack) {
        return image.copy(stack, image.getParenCount(), image.getParenthesized(), image.getEscapeNext(),
                image.getSimulateNext(), image.getOpsConsumed(), image.getComponents());
    }

    public static OperationResult operateEval(CastingEnvironment env, CastingImage image, SpellContinuation continuation) {
        return bindings.eval().operate(env, image, continuation);
    }

    public static OperationResult execEval(CastingEnvironment env, CastingImage image, SpellContinuation continuation,
                                          TreeList<Iota> stack, Either<Iota, TreeList<Iota>> body) {
        return bindings.exec().exec(env, image, continuation, stack, body);
    }

    public static EvalSound normalSound() {
        return bindings.normal().get();
    }

    public static EvalSound hermesSound() {
        return bindings.hermes().get();
    }

    static EvalSound nothingSound() {
        return bindings.nothing().get();
    }

    public static IotaType<?> continuationType() {
        return bindings.continuationType().get();
    }
}
