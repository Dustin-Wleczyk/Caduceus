package org.hexcasting.addons.acceptance;

import at.petrak.hexcasting.api.HexAPI;
import at.petrak.hexcasting.api.HexRegistries;
import at.petrak.hexcasting.api.casting.ActionRegistryEntry;
import at.petrak.hexcasting.api.casting.eval.CastResult;
import at.petrak.hexcasting.api.casting.eval.vm.ContinuationFrame;
import at.petrak.hexcasting.api.casting.eval.env.StaffCastEnv;
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage;
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM;
import at.petrak.hexcasting.api.casting.eval.vm.SpellContinuation;
import at.petrak.hexcasting.api.casting.iota.DoubleIota;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.PatternIota;
import at.petrak.hexcasting.api.misc.MediaConstants;
import at.petrak.hexcasting.api.utils.TreeList;
import at.petrak.hexcasting.common.items.magic.ItemMediaHolder;
import at.petrak.hexcasting.common.lib.HexItems;
import gay.object.caduceus.Caduceus;
import gay.object.caduceus.DelimitedContinuation;
import gay.object.caduceus.GotoFrame;
import gay.object.caduceus.MarkedFrame;
import gay.object.caduceus.PromptFrame;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import at.petrak.hexcasting.api.casting.iota.ContinuationIota;
import at.petrak.hexcasting.api.casting.iota.NullIota;
import clojure.java.api.Clojure;
import at.petrak.hexcasting.api.casting.iota.ListIota;
import at.petrak.hexcasting.api.casting.iota.Vec3Iota;
import at.petrak.hexcasting.common.lib.HexBlocks;
import at.petrak.hexcasting.common.lib.hex.HexActions;
import net.minecraft.world.phys.Vec3;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import kotlin.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipFile;

@Mod("caduceus_acceptance")
public final class CaduceusAcceptance {
    private static final Logger LOG = LoggerFactory.getLogger(CaduceusAcceptance.class);
    private static final BlockPos STORAGE = new BlockPos(6, 82, 6);
    private static final long FUND = 30_000_000;
    private ServerPlayer player;
    private CastingVM lastCast;

    public CaduceusAcceptance(IEventBus bus) {
        var extraFrames = DeferredRegister.create(HexRegistries.CONTINUATION_TYPE, "caduceus_acceptance");
        extraFrames.register("foreign_frame", () -> ForeignFrame.TYPE);
        extraFrames.register(bus);
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> {
            var level = event.getServer().overworld();
            level.setChunkForced(0, 0, true);
            level.getChunk(0, 0);
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            if (event.getServer().getTickCount() != 25) return;
            try {
                run(event.getServer().overworld());
            } catch (Throwable failure) {
                LOG.error("CADUCEUS ACCEPTANCE FAIL", failure);
            } finally {
                event.getServer().halt(false);
            }
        });
    }

    private static void check(boolean success, String reason) {
        if (!success) throw new AssertionError(reason);
    }

    @SuppressWarnings("unchecked")
    private static ActionRegistryEntry action(String action) {
        var registry = (Registry<ActionRegistryEntry>) BuiltInRegistries.REGISTRY.getValue(HexRegistries.ACTION.identifier());
        return registry.getValue(Identifier.parse(action.contains(":") ? action : "caduceus:" + action));
    }

    private boolean cast(ActionRegistryEntry entry, Iota... args) {
        var image = new CastingImage(TreeList.from(List.of(args)), 0, TreeList.empty(), false, false, 0, Map.of());
        lastCast = new CastingVM(image, new StaffCastEnv(player, InteractionHand.MAIN_HAND));
        return lastCast.queueExecuteAndWrapIota(new PatternIota(entry.prototype()), player.level()).getResolutionType().getSuccess();
    }

    private long media() {
        return HexAPI.instance().findMediaHolder(player.getInventory().getItem(10)).withdrawMedia(-1, true);
    }

    private void run(ServerLevel world) throws Exception {
        var dir = FMLPaths.GAMEDIR.get();
        boolean restoring = Files.exists(dir.resolve("captured.txt"));
        player = new ServerPlayer(world.getServer(), world, new GameProfile(new UUID(491, 918), "CaduceusProbe"),
                ClientInformation.createDefault());
        player.connection = FakePlayerFactory.getMinecraft(world).connection;
        player.connection.markClientLoaded();
        player.setPos(5.5, 82, 6.5);
        world.addNewPlayer(player);
        player.getInventory().setItem(10, ItemMediaHolder.withMedia(new ItemStack(HexItems.BATTERY.get()), FUND, FUND));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HexItems.STAFF_OAK.get()));
        verifyRuntime();
        if (restoring) restore(world);
        else {
            capture(world);
            Files.writeString(dir.resolve("captured.txt"), "real captured continuation with paid world spell");
        }
        verifyGoto(world, restoring);
        verifyMarks(world, restoring);
        verifyForeignFrame(world, restoring);
        verifyArithmetic();
        if (action("hexflow:call_stack") != null) hexFlow(world, restoring);
        LOG.info(restoring ? "CADUCEUS RESTART PASS" : "CADUCEUS CAPTURE PASS");
        Files.writeString(dir.resolve("acceptance-result.txt"), "PASS " + Files.readString(dir.resolve("expected-token.txt")));
    }

    private static final BlockPos OUTPUT = STORAGE.north(2);

    private void verifyRuntime() throws java.io.IOException {
        var prompt = action("eval/prompt");
        var type = prompt.action().getClass();
        check(type.getName().equals("gay.object.caduceus.casting.actions.delimcc.OpPrompt")
                && Caduceus.class.getResource("/gay/object/caduceus/casting/actions/delimcc__init.class") != null
                && Caduceus.class.getResource("/gay/object/caduceus/casting/actions/delimcc.clj") == null, "game registry constructs the original namespaced AOT action");
        Clojure.var("clojure.core", "require").invoke(Clojure.read("clojure.spec.alpha"));
        Clojure.var("clojure.core", "require").invoke(Clojure.read("clojure.core.specs.alpha"));
        check(Boolean.TRUE.equals(Clojure.var("clojure.spec.alpha", "valid?").invoke(((clojure.lang.Var) Clojure.var("clojure.core", "string?")).deref(), "spec probe")),
                "nested Clojure runtime and spec libraries load in the real server JVM");
        var artifact = ModList.get().getModFileById(Caduceus.ID).getFile().getFilePath();
        try (var jar = new ZipFile(artifact.toFile())) {
            check(jar.stream().noneMatch(entry -> entry.getName().contains("classgraph")),
                    "native continuation registration requires no scanner in the production archive");
        }
    }

    private static PatternIota pattern(ActionRegistryEntry entry) {
        return new PatternIota(entry.prototype());
    }

    private void capture(ServerLevel world) {
        var escape = pattern(HexActions.ESCAPE.value());
        var noop = new ListIota(List.of());
        check(!cast(action("eval/control"), noop), "control without a prompt produces the native mishap");

        var ordinary = new ListIota(List.of(escape, new DoubleIota(12)));
        check(cast(action("eval/prompt"), ordinary) && lastCast.getImage().getStack().get(0) instanceof DoubleIota datum
                && datum.getDouble() == 12, "ordinary AOT prompt returns the native body output");
        var tag = new DoubleIota(22);
        var body = new ListIota(List.of(escape, noop, escape, tag, pattern(action("eval/control_at")),
                escape, new Vec3Iota(Vec3.atCenterOf(OUTPUT)), pattern(HexActions.CONJURE_BLOCK.value())));
        check(cast(action("eval/prompt_at"), body, tag), "real marked prompt captures a continuation");
        var stack = lastCast.getImage().getStack();
        check(stack.size() == 1 && stack.get(0) instanceof DelimitedContinuation && world.getBlockState(OUTPUT).isAir(),
                "control escapes its marked boundary before the paid trailing block");

        var captured = (DelimitedContinuation) stack.get(0);
        long before = media();
        check(cast(HexActions.EVAL.value(), captured) && before - media() == MediaConstants.DUST_UNIT
                && world.getBlockState(OUTPUT).is(HexBlocks.CONJURED_BLOCK.get()),
                "real base Hermes resumes the captured frame and charges once");

        world.setBlockAndUpdate(STORAGE, Blocks.CHEST.defaultBlockState());
        var chest = (ChestBlockEntity) world.getBlockEntity(STORAGE);
        var focus = new ItemStack(HexItems.FOCUS.get());
        check(HexAPI.instance().findIotaHolder(focus).writeIota(captured, false), "store captured typed iota in real focus");
        chest.setItem(0, focus);
    }

    private void restore(ServerLevel world) {
        var chest = (ChestBlockEntity) world.getBlockEntity(STORAGE);
        var focus = chest.getItem(0);
        var saved = HexAPI.instance().findIotaHolder(focus).readIota();
        check(saved instanceof DelimitedContinuation, "actual captured continuation survives disk and native holder");
        var bytes = new RegistryFriendlyByteBuf(Unpooled.buffer(), world.registryAccess());
        try {
            ItemStack.STREAM_CODEC.encode(bytes, focus);
            var restored = ItemStack.STREAM_CODEC.decode(bytes);
            saved = HexAPI.instance().findIotaHolder(restored).readIota();
            check(saved instanceof DelimitedContinuation, "native stack stream carries recovered continuation");
        } finally {
            bytes.release();
        }
        world.removeBlock(OUTPUT, false);
        long before = media();
        check(cast(HexActions.EVAL.value(), saved) && before - media() == MediaConstants.DUST_UNIT
                && world.getBlockState(OUTPUT).is(HexBlocks.CONJURED_BLOCK.get()),
                "fresh JVM uses the captured marked continuation through real base Hermes");
    }

    private void hexFlow(ServerLevel world, boolean restoring) {
        var chest = (ChestBlockEntity) world.getBlockEntity(STORAGE);
        Iota value;
        if (restoring) {
            value = HexAPI.instance().findIotaHolder(chest.getItem(1)).readIota();
        } else {
            var escape = pattern(HexActions.ESCAPE.value());
            var inner = new ListIota(List.of(escape, new ListIota(List.of()), pattern(action("eval/control")),
                    escape, new DoubleIota(72)));
            var outer = new ListIota(List.of(escape, new DoubleIota(71), escape, inner,
                    pattern(action("hexflow:call_stack")), escape, new DoubleIota(73)));
            check(cast(action("eval/prompt"), outer), "actual HexFlow call_stack runs inside the Caduceus prompt");
            value = lastCast.getImage().getStack().get(0);
        }
        check(value instanceof DelimitedContinuation captured && containsHexFlowFrame(captured.continuation()),
                "capture contains the actual registered HexFlow recover_stack frame");
        check(cast(HexActions.EVAL.value(), new DoubleIota(70), value)
                && lastCast.getImage().getStack().sameElements(TreeList.from(List.of(
                    new DoubleIota(71), new DoubleIota(70), new DoubleIota(72), new DoubleIota(73)))),
                "Hermes executes the foreign frame and combines both native stack continuations in order");
        if (!restoring) {
            var focus = new ItemStack(HexItems.FOCUS.get());
            check(HexAPI.instance().findIotaHolder(focus).writeIota(value, false), "save the captured actual foreign frame");
            chest.setItem(1, focus);
        }
    }

    private static boolean containsHexFlowFrame(SpellContinuation cursor) {
        while (cursor instanceof SpellContinuation.NotDone next) {
            if (next.getFrame().getClass().getName().equals("io.yukkuric.hexflow.vm.FrameRecoverStack")) return true;
            cursor = next.getNext();
        }
        return false;
    }


    private void verifyGoto(ServerLevel world, boolean restoring) {
        var setup = action("eval/setup_goto");
        var jump = action("eval/goto");
        check(!cast(jump, new DoubleIota(0)), "native goto outside an Elbrus frame produces its original mishap");
        var escape = pattern(HexActions.ESCAPE.value());
        for (int index : List.of(5, -2, 7)) {
            var program = new ListIota(List.of(escape, new DoubleIota(index), pattern(jump),
                    escape, new DoubleIota(999), escape, new DoubleIota(18)));
            check(cast(setup, new DoubleIota(90), program), "original goto accepts signed index " + index);
            List<Iota> expected = index == 7 ? List.of(new DoubleIota(90)) : List.of(new DoubleIota(90), new DoubleIota(18));
            check(lastCast.getImage().getStack().sameElements(TreeList.from(expected)),
                    "positive, negative and end jump retain original stack and suffix semantics");
        }

        var chest = (ChestBlockEntity) world.getBlockEntity(STORAGE);
        Iota saved;
        if (restoring) {
            saved = HexAPI.instance().findIotaHolder(chest.getItem(2)).readIota();
        } else {
            var code = new ListIota(List.of(escape, new ListIota(List.of()), pattern(action("eval/control")),
                    escape, new DoubleIota(7), pattern(jump), pattern(jump), escape, new DoubleIota(81)));
            var prompt = new ListIota(List.of(escape, code, pattern(setup)));
            check(cast(action("eval/prompt"), prompt), "actual control captures a live goto frame");
            saved = lastCast.getImage().getStack().get(0);
        }
        check(saved instanceof DelimitedContinuation captured && containsGotoFrame(captured.continuation()),
                "native captured continuation carries the original goto boundary");
        check(cast(HexActions.EVAL.value(), saved)
                && lastCast.getImage().getStack().sameElements(TreeList.from(List.of(new DoubleIota(81)))),
                "resuming the original captured frame can still jump within its saved code");
        if (!restoring) {
            var focus = new ItemStack(HexItems.FOCUS.get());
            check(HexAPI.instance().findIotaHolder(focus).writeIota(saved, false), "save the actual captured goto frame");
            chest.setItem(2, focus);
        }
    }

    private static boolean containsGotoFrame(SpellContinuation cursor) {
        while (cursor instanceof SpellContinuation.NotDone next) {
            if (next.getFrame() instanceof GotoFrame) return true;
            cursor = next.getNext();
        }
        return false;
    }


    private void verifyMarks(ServerLevel world, boolean restoring) {
        var readLocal = action("read/mark/local");
        var readIota = action("read/mark/iota");
        var write = action("write/mark/local");
        var escape = pattern(HexActions.ESCAPE.value());
        check(cast(readLocal) && lastCast.getImage().getStack().get(0) instanceof NullIota,
                "unmarked continuation reads as Null");
        check(!cast(write, new ListIota(List.of(new DoubleIota(1), new DoubleIota(2)))),
                "oversized mark produces the original mishap");

        var chest = (ChestBlockEntity) world.getBlockEntity(STORAGE);
        Iota saved;
        if (restoring) {
            saved = HexAPI.instance().findIotaHolder(chest.getItem(3)).readIota();
        } else {
            var code = new ListIota(List.of(escape, new DoubleIota(91), pattern(write), pattern(readLocal),
                    escape, new ListIota(List.of()), pattern(HexActions.EVAL$CC.value()), escape, new DoubleIota(92)));
            check(cast(HexActions.EVAL.value(), code), "mark survives through multiple real evaluation frames");
            var output = lastCast.getImage().getStack();
            check(output.size() == 3 && Iota.tolerates(output.get(0), new DoubleIota(91))
                    && Iota.tolerates(output.get(2), new DoubleIota(92)), "local mark passed to the real successor frame");
            saved = output.get(1);
            var focus = new ItemStack(HexItems.FOCUS.get());
            check(HexAPI.instance().findIotaHolder(focus).writeIota(saved, false), "save the actual base continuation");
            chest.setItem(3, focus);
        }
        check(saved instanceof ContinuationIota && cast(readIota, saved)
                && Iota.tolerates(lastCast.getImage().getStack().get(0), new DoubleIota(91)),
                "held-iota action reads the exact mark from native base continuation frames");
        var clear = new ListIota(List.of(escape, new DoubleIota(41), pattern(write), escape, new NullIota(),
                pattern(write), pattern(readLocal), escape, new DoubleIota(42)));
        check(cast(HexActions.EVAL.value(), clear) && lastCast.getImage().getStack().get(0) instanceof NullIota,
                "writing Null clears the mark while native evaluation continues");
    }


    private void verifyForeignFrame(ServerLevel world, boolean restoring) {
        var chest = (ChestBlockEntity) world.getBlockEntity(STORAGE);
        var inner = new DoubleIota(46);
        var nestedPrompt = new DoubleIota(27);
        Iota captured;
        if (restoring) {
            var saved = chest.getItem(4);
            var bytes = new RegistryFriendlyByteBuf(Unpooled.buffer(), world.registryAccess());
            try {
                ItemStack.STREAM_CODEC.encode(bytes, saved);
                captured = HexAPI.instance().findIotaHolder(ItemStack.STREAM_CODEC.decode(bytes)).readIota();
            } finally {
                bytes.release();
            }
        } else {
            var tail = SpellContinuation.Done.INSTANCE.pushFrame(new PromptFrame(new DoubleIota(13)))
                    .pushFrame(new PromptFrame(nestedPrompt));
            var continuation = tail.pushFrame(new ForeignFrame(0));
            var image = new CastingImage(TreeList.from(List.of(inner)), 0, TreeList.empty(), false, false, 0, Map.of());
            var vm = new CastingVM(image, new StaffCastEnv(player, InteractionHand.MAIN_HAND));
            var write = vm.executeInner(pattern(action("write/mark/local")), world, continuation);
            check(write.getResolutionType().getSuccess()
                            && write.getContinuation() instanceof SpellContinuation.NotDone marked
                            && marked.getFrame() instanceof MarkedFrame wrapper && wrapper.frame() instanceof ForeignFrame,
                    "the registered write operation marks a previously unseen foreign frame");
            captured = new ContinuationIota(write.getContinuation());
            var saved = new ItemStack(HexItems.FOCUS.get());
            check(HexAPI.instance().findIotaHolder(saved).writeIota(captured, false),
                    "native focus storage accepts the marked foreign frame and nested prompts");
            chest.setItem(4, saved);
        }
        check(captured instanceof ContinuationIota nativeIota
                        && nativeIota.getContinuation() instanceof SpellContinuation.NotDone marked
                        && marked.getFrame() instanceof MarkedFrame wrapper && wrapper.frame() instanceof ForeignFrame
                        && MarkedFrame.read(marked.getNext()).equals(nestedPrompt),
                "the typed foreign frame and its separate enclosing prompt mark remain intact");
        check(cast(HexActions.EVAL.value(), captured)
                        && lastCast.getImage().getStack().sameElements(TreeList.from(List.of(inner, inner, nestedPrompt))),
                "two real successor pushes retain the foreign mark and then expose the separate prompt boundary");

        var plain = new ContinuationIota(SpellContinuation.Done.INSTANCE.pushFrame(new ForeignFrame(0)));
        check(cast(HexActions.EVAL.value(), plain)
                        && lastCast.getImage().getStack().sameElements(TreeList.from(
                            List.of(new NullIota(), new NullIota(), new NullIota()))),
                "ordinary foreign evaluation receives no marking state from a preceding cast");
    }

    private record ForeignFrame(int step) implements ContinuationFrame {
        private static final Type<ForeignFrame> TYPE = new Type<>() {
            @Override
            public MapCodec<ForeignFrame> codec() {
                return Codec.intRange(0, 2).fieldOf("step").xmap(ForeignFrame::new, ForeignFrame::step);
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, ForeignFrame> streamCodec() {
                return ByteBufCodecs.VAR_INT.map(ForeignFrame::new, ForeignFrame::step).cast();
            }
        };

        @Override
        public CastResult evaluate(SpellContinuation tail, ServerLevel level, CastingVM vm) {
            var next = step < 2 ? tail.pushFrame(new ForeignFrame(step + 1)) : tail;
            return vm.executeInner(pattern(action("read/mark/local")), level, next);
        }

        @Override
        public Pair<Boolean, TreeList<Iota>> breakDownwards(TreeList<Iota> stack) {
            return new Pair<>(false, stack);
        }

        @Override public Type<?> getType() { return TYPE; }
        @Override public int size() { return 0; }
    }

    private void verifyArithmetic() {
        var chest = (ChestBlockEntity) player.level().getBlockEntity(STORAGE);
        var marked = HexAPI.instance().findIotaHolder(chest.getItem(3)).readIota();
        check(marked instanceof ContinuationIota, "arithmetic uses the real base Iris continuation");
        var empty = new ContinuationIota(SpellContinuation.Done.INSTANCE);
        check(cast(HexActions.ABS.value(), marked)
                && Iota.tolerates(lastCast.getImage().getStack().get(0), new DoubleIota(2)),
                "registered ABS counts evaluate and finish frames");
        check(cast(HexActions.ADD.value(), marked, marked), "registered ADD accepts two continuations");
        var joined = lastCast.getImage().getStack().get(0);
        check(cast(HexActions.ABS.value(), joined)
                && Iota.tolerates(lastCast.getImage().getStack().get(0), new DoubleIota(4)),
                "concatenation preserves both frame sequences");
        check(cast(HexActions.DECONSTRUCT.value(), marked), "registered UNCONS splits a continuation");
        var split = lastCast.getImage().getStack();
        check(split.size() == 2 && cast(action("read/mark/iota"), split.get(1))
                && Iota.tolerates(lastCast.getImage().getStack().get(0), new DoubleIota(91)),
                "UNCONS head keeps its typed mark");
        check(cast(HexActions.CONSTRUCT.value(), split.get(0), split.get(1))
                && Iota.tolerates(lastCast.getImage().getStack().get(0), marked),
                "registered CONS reconstructs the exact source frame order");
        check(cast(HexActions.DECONSTRUCT.value(), empty)
                && lastCast.getImage().getStack().sameElements(TreeList.from(List.of(empty, empty))),
                "empty continuation UNCONS returns the two original empty values");
        check(cast(HexActions.ADD.value(), new DoubleIota(3), new DoubleIota(5))
                && Iota.tolerates(lastCast.getImage().getStack().get(0), new DoubleIota(8)),
                "ordinary arithmetic still reaches the native numeric handler");
    }

}
