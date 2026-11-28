package gay.object.caduceus;

import at.petrak.hexcasting.api.casting.eval.CastResult;
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM;
import at.petrak.hexcasting.api.casting.eval.vm.ContinuationFrame;
import at.petrak.hexcasting.api.casting.eval.vm.SpellContinuation;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.IotaType;
import at.petrak.hexcasting.api.casting.iota.NullIota;
import at.petrak.hexcasting.api.utils.TreeList;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import kotlin.Pair;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;

public record MarkedFrame(ContinuationFrame frame, Iota mark) implements ContinuationFrame {
    private record Evaluation(MarkedFrame marked, SpellContinuation tail) {}

    private static final ThreadLocal<Evaluation> EVALUATING = new ThreadLocal<>();

    static final Type<MarkedFrame> TYPE = new Type<>() {
        @Override
        public MapCodec<MarkedFrame> codec() {
            return RecordCodecBuilder.mapCodec(instance -> instance.group(
                    ContinuationFrame.Type.getTYPED_CODEC().fieldOf("frame").forGetter(MarkedFrame::frame),
                    IotaType.TYPED_CODEC.fieldOf("mark").forGetter(MarkedFrame::mark)
            ).apply(instance, MarkedFrame::new));
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MarkedFrame> streamCodec() {
            return StreamCodec.composite(ContinuationFrame.Type.getTYPED_STREAM_CODEC(), MarkedFrame::frame,
                    IotaType.TYPED_STREAM_CODEC, MarkedFrame::mark, MarkedFrame::new);
        }
    };

    public MarkedFrame {
        if (frame instanceof MarkedFrame || frame instanceof PromptFrame) {
            throw new IllegalArgumentException("This continuation frame already has a mark slot");
        }
    }

    public static Iota read(SpellContinuation continuation) {
        if (continuation instanceof SpellContinuation.NotDone next) {
            if (next.getFrame() instanceof PromptFrame prompt) return prompt.mark();
            if (next.getFrame() instanceof MarkedFrame marked) return marked.mark();
        }
        return new NullIota();
    }

    public static SpellContinuation write(SpellContinuation continuation, Iota mark) {
        if (!(continuation instanceof SpellContinuation.NotDone next)) return continuation;
        var frame = next.getFrame();
        if (frame instanceof PromptFrame) return new SpellContinuation.NotDone(new PromptFrame(mark), next.getNext());
        if (frame instanceof MarkedFrame marked) frame = marked.frame();
        var replacement = mark instanceof NullIota ? frame : new MarkedFrame(frame, mark);
        return new SpellContinuation.NotDone(replacement, next.getNext());
    }

    public static ContinuationFrame inherit(SpellContinuation tail, ContinuationFrame pushed) {
        var active = EVALUATING.get();
        if (active == null || active.tail() != tail) return pushed;
        var marked = active.marked();
        if (pushed != marked.frame() && marked.frame().getClass().isInstance(pushed)) {
            return new MarkedFrame(pushed, marked.mark());
        }
        return pushed;
    }

    @Override
    public CastResult evaluate(SpellContinuation continuation, ServerLevel level, CastingVM vm) {
        var prior = EVALUATING.get();
        EVALUATING.set(new Evaluation(this, continuation));
        try {
            return frame.evaluate(continuation, level, vm);
        } finally {
            if (prior == null) EVALUATING.remove();
            else EVALUATING.set(prior);
        }
    }

    @Override
    public Pair<Boolean, TreeList<Iota>> breakDownwards(TreeList<Iota> stack) {
        return frame.breakDownwards(stack);
    }

    @Override public int size() { return frame.size() + mark.size(); }
    @Override public Type<?> getType() { return TYPE; }
}
