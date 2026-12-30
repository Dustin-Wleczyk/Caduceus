package gay.object.caduceus;

import at.petrak.hexcasting.api.casting.eval.CastResult;
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.eval.ResolvedPatternType;
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM;
import at.petrak.hexcasting.api.casting.eval.vm.ContinuationFrame;
import at.petrak.hexcasting.api.casting.eval.vm.SpellContinuation;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.IotaType;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;

public final class DelimitedContinuation extends Iota {
    static final IotaType<DelimitedContinuation> TYPE = new IotaType<>() {
        @Override
        public MapCodec<DelimitedContinuation> codec() {
            return SpellContinuation.getCODEC().fieldOf("value")
                    .xmap(DelimitedContinuation::new, DelimitedContinuation::continuation);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, DelimitedContinuation> streamCodec() {
            return SpellContinuation.getSTREAM_CODEC()
                    .map(DelimitedContinuation::new, DelimitedContinuation::continuation);
        }

        @Override public int color() { return 0xaa0000; }
    };
    private final SpellContinuation continuation;

    public DelimitedContinuation(SpellContinuation continuation) {
        super(() -> TYPE);
        this.continuation = continuation;
    }

    public SpellContinuation continuation() { return continuation; }

    @Override
    public CastResult execute(CastingVM vm, ServerLevel world, SpellContinuation tail) {
        var frames = new ArrayList<ContinuationFrame>();
        for (var next = continuation; next instanceof SpellContinuation.NotDone remaining; next = remaining.getNext()) {
            frames.add(remaining.getFrame());
        }
        for (var frame : frames.reversed()) tail = tail.pushFrame(frame);
        return new CastResult(this, tail, vm.getImage(), List.of(), ResolvedPatternType.EVALUATED,
                CastingSupport.hermesSound());
    }

    @Override
    public int size() {
        int size = 0;
        for (var next = continuation; next instanceof SpellContinuation.NotDone remaining; next = remaining.getNext()) {
            size += 1 + remaining.getFrame().size();
        }
        return size;
    }

    @Override public boolean executable() { return true; }
    @Override public boolean isTruthy(CastingEnvironment environment) { return true; }
    @Override public int hashCode() { return continuation.hashCode(); }

    @Override
    public boolean toleratesOther(Iota that) {
        return that instanceof DelimitedContinuation value && continuation.equals(value.continuation);
    }

    @Override
    public Component display() {
        return Component.translatable("caduceus.tooltip.continuation.delimited");
    }
}
