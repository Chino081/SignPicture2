package net.teamfruit.signpic.render;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.teamfruit.signpic.entry.EntryId;
import net.teamfruit.signpic.mode.CurrentMode;

public final class SignPictureSignModelHider {
    private SignPictureSignModelHider() {
    }

    public static boolean shouldHide(BlockAndTintGetter level, BlockPos pos) {
        if (CurrentMode.INSTANCE.isState(CurrentMode.State.SEE)) {
            return false;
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
