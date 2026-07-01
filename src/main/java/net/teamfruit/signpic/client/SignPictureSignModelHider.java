package net.teamfruit.signpic.client;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.teamfruit.signpic.entry.EntryId;

public final class SignPictureSignModelHider {
    private SignPictureSignModelHider() {
    }

    public static boolean shouldHide(BlockAndTintGetter level, BlockPos pos) {
        if (!(level instanceof BlockGetter blockGetter)) {
            return false;
        }
        return shouldHide(blockGetter.getBlockEntity(pos));
    }

    public static boolean shouldHide(BlockEntity blockEntity) {
        if (!(blockEntity instanceof SignBlockEntity sign)) {
            return false;
        }
        return EntryId.fromSignText(sign.getFrontText()).isValid() || EntryId.fromSignText(sign.getBackText()).isValid();
    }
}
