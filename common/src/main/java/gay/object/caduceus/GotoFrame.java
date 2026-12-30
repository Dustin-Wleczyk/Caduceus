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

public record GotoFrame(TreeList<Iota> code) implements ContinuationFrame {
    static final Type<GotoFrame> TYPE = new Type<>() {
        @Override
        public MapCodec<GotoFrame> codec() {
            return TreeList.codecOf(IotaType.TYPED_CODEC).fieldOf("code").xmap(GotoFrame::new, GotoFrame::code);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, GotoFrame> streamCodec() {
            return IotaType.TYPED_STREAM_CODEC.apply(TreeList.streamCodecOp())
                    .map(code -> new GotoFrame(TreeList.from(code)), GotoFrame::code);
        }
    };

    @Override
    public CastResult evaluate(SpellContinuation continuation, ServerLevel level, CastingVM vm) {
        return new CastResult(new NullIota(), continuation, null, List.of(), ResolvedPatternType.EVALUATED,
                CastingSupport.nothingSound());
    }

    @Override
    public Pair<Boolean, TreeList<Iota>> breakDownwards(TreeList<Iota> stack) {
        return new Pair<>(true, stack);
    }

    @Override public int size() { return 1 + code.size(); }
    @Override public Type<?> getType() { return TYPE; }
}
