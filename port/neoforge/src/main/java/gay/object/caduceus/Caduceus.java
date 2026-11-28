package gay.object.caduceus;

import at.petrak.hexcasting.api.HexRegistries;
import at.petrak.hexcasting.api.casting.ActionRegistryEntry;
import at.petrak.hexcasting.api.casting.castables.Action;
import at.petrak.hexcasting.api.casting.arithmetic.Arithmetic;
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage;
import at.petrak.hexcasting.api.casting.eval.vm.ContinuationFrame;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.IotaType;
import at.petrak.hexcasting.api.casting.math.HexDir;
import at.petrak.hexcasting.api.casting.math.HexPattern;
import at.petrak.hexcasting.api.utils.TreeList;
import at.petrak.hexcasting.common.casting.actions.eval.OpEval;
import at.petrak.hexcasting.common.lib.hex.HexEvalSounds;
import at.petrak.hexcasting.common.lib.hex.HexIotaTypes;
import clojure.java.api.Clojure;
import clojure.lang.Compiler;
import clojure.lang.RT;
import clojure.lang.Var;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Caduceus.ID)
public final class Caduceus {
    public static final String ID = "caduceus";
    private static final String CASTING_NAMESPACE = "gay.object.caduceus.casting.";
    private static final DeferredRegister<ActionRegistryEntry> ACTIONS = DeferredRegister.create(HexRegistries.ACTION, ID);

    private static final DeferredRegister<ContinuationFrame.Type<?>> FRAMES =
            DeferredRegister.create(HexRegistries.CONTINUATION_TYPE, ID);
    private static final DeferredRegister<Arithmetic> ARITHMETICS = DeferredRegister.create(HexRegistries.ARITHMETIC, ID);
    private static final DeferredRegister<IotaType<?>> IOTAS =
            DeferredRegister.create(HexRegistries.IOTA_TYPE, ID);

    static {
        ARITHMETICS.register("continuation", () -> (Arithmetic) clojureFactory("arithmetic", "->ContinuationArithmetic"));
        FRAMES.register("prompt", () -> PromptFrame.TYPE);
        FRAMES.register("goto", () -> GotoFrame.TYPE);
        FRAMES.register("marked", () -> MarkedFrame.TYPE);
        IOTAS.register("continuation/delimited", () -> DelimitedContinuation.TYPE);
        register("eval/prompt", HexDir.EAST, "wdeaqe", "->OpPrompt");
        register("eval/prompt_at", HexDir.NORTH_WEST, "qedqaw", "->OpPromptAt");
        register("eval/control", HexDir.WEST, "waqdeq", "->OpControl");
        register("eval/control_at", HexDir.NORTH_EAST, "eqaedw", "->OpControlAt");
        register("eval/setup_goto", HexDir.EAST, "qqdqdqdqq", "go-to", "->OpSetupGoto");
        register("eval/goto", HexDir.NORTH_WEST, "wdaawdaw", "go-to", "->OpGoto");
        register("read/mark/iota", HexDir.EAST, "adaaddad", "marks", "->OpReadIotaMark");
        register("read/mark/local", HexDir.EAST, "aeaaqawd", "marks", "->OpReadLocalMark");
        register("write/mark/local", HexDir.WEST, "dqddedwa", "marks", "->OpWriteLocalMark");
    }

    public Caduceus(IEventBus bus) {
        CastingSupport.bind(new CastingSupport.Bindings(OpEval.INSTANCE, OpEval.INSTANCE::exec,
                HexEvalSounds.NORMAL_EXECUTE, HexEvalSounds.HERMES, HexEvalSounds.NOTHING, HexIotaTypes.CONTINUATION));
        ACTIONS.register(bus);
        ARITHMETICS.register(bus);
        FRAMES.register(bus);
        IOTAS.register(bus);
    }

    private static void register(String id, HexDir dir, String signature, String factory) {
        register(id, dir, signature, "delimcc", factory);
    }

    private static void register(String id, HexDir dir, String signature, String namespace, String factory) {
        ACTIONS.register(id, () -> new ActionRegistryEntry(HexPattern.fromAngleString(signature, dir), (Action) clojureFactory("actions." + namespace, factory)));
    }

    public static CastingImage withStack(CastingImage image, TreeList<Iota> stack) {
        return CastingSupport.withStack(image, stack);
    }

    private static Object clojureFactory(String namespace, String factory) {
        String actionNamespace = CASTING_NAMESPACE + namespace;
        var require = Clojure.var("clojure.core", "require");
        Var.pushThreadBindings(RT.map(Compiler.LOADER, Caduceus.class.getClassLoader()));
        try {
            require.invoke(Clojure.read(actionNamespace));
            return Clojure.var(actionNamespace, factory).invoke();
        } finally {
            Var.popThreadBindings();
        }
    }
}
