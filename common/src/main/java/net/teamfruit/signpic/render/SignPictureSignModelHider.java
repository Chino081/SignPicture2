package net.teamfruit.signpic.render;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.teamfruit.signpic.entry.EntryId;
import net.teamfruit.signpic.mode.CurrentMode;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SignPictureSignModelHider {
    private static final int PENDING_HIDE_TICKS = 100;
    private static final Map<Long, Integer> PENDING_HIDES = new ConcurrentHashMap<>();

    private SignPictureSignModelHider() {
    }

    public static void markPending(BlockPos pos) {
        if (pos != null) {
            PENDING_HIDES.put(pos.asLong(), PENDING_HIDE_TICKS);
        }
    }

    public static void tick() {
        PENDING_HIDES.replaceAll((pos, ticks) -> ticks - 1);
        PENDING_HIDES.entrySet().removeIf(entry -> entry.getValue() <= 0);
    }

    public static boolean shouldHide(BlockAndTintGetter level, BlockPos pos) {
        if (CurrentMode.INSTANCE.isState(CurrentMode.State.SEE)) {
            return false;
        }
        if (pos != null && PENDING_HIDES.containsKey(pos.asLong())) {
            return true;
        }
        if (level == null) {
            return false;
        }
        if (!(level instanceof BlockGetter blockGetter)) {
            return false;
        }
        BlockEntity blockEntity = blockGetter.getBlockEntity(pos);
        if (!(blockEntity instanceof SignBlockEntity sign)) {
            return false;
        }
        return EntryId.fromSignText(sign.getFrontText()).isValid() || EntryId.fromSignText(sign.getBackText()).isValid();
    }
}
