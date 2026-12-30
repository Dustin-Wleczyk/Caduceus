package gay.object.caduceus;

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.mishaps.Mishap;
import at.petrak.hexcasting.api.pigment.FrozenPigment;
import at.petrak.hexcasting.api.utils.TreeList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;

public final class MishapNoGoto extends Mishap {
    @Override public FrozenPigment accentColor(CastingEnvironment env, Context context) { return dyeColor(DyeColor.RED); }

    @Override
    public Component errorMessage(CastingEnvironment env, Context context) {
        return Component.translatable("hexcasting.mishap.no_goto");
    }

    @Override
    public TreeList<Iota> execute(CastingEnvironment env, Context context, TreeList<Iota> stack) {
        env.getMishapEnvironment().drown();
        return stack;
    }
}
