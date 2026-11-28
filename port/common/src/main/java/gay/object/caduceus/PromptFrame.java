package gay.object.caduceus;

import at.petrak.hexcasting.api.casting.eval.CastResult;
import at.petrak.hexcasting.api.casting.eval.ResolvedPatternType;
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM;
import at.petrak.hexcasting.api.casting.eval.vm.ContinuationFrame;
import at.petrak.hexcasting.api.casting.eval.vm.SpellContinuation;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.IotaType;
import at.petrak.hexcasting.api.casting.iota.NullIota;
import at.petrak.hexcasting.api.utils.TreeList;
import com.mojang.serialization.MapCodec;
import kotlin.Pair;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;

import java.util.List;

public record PromptFrame(Iota mark) implements ContinuationFrame {
    static final Type<PromptFrame> TYPE = new Type<>() {
        @Override
        public MapCodec<PromptFrame> codec() {
            return IotaType.TYPED_CODEC.fieldOf("mark").xmap(PromptFrame::new, PromptFrame::mark);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, PromptFrame> streamCodec() {
            return IotaType.TYPED_STREAM_CODEC.map(PromptFrame::new, PromptFrame::mark);
        }
    };

    @Override
    public CastResult evaluate(SpellContinuation continuation, ServerLevel level, CastingVM vm) {
        return new CastResult(new NullIota(), continuation, null, List.of(), ResolvedPatternType.EVALUATED,
                CastingSupport.nothingSound());
    }

    @Override
    public Pair<Boolean, TreeList<Iota>> breakDownwards(TreeList<Iota> stack) {
        return new Pair<>(false, stack);
    }

    @Override public int size() { return mark.size(); }
    @Override public Type<?> getType() { return TYPE; }
}
