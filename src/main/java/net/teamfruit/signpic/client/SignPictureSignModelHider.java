package net.teamfruit.signpic.client;

import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class SignPictureSignModelHider {
    private SignPictureSignModelHider() {
    }

    public static boolean shouldHide(BlockState state) {
        return state != null && state.getBlock() instanceof SignBlock;
    }
}
