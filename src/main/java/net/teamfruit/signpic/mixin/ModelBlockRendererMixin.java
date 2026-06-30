package net.teamfruit.signpic.mixin;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.teamfruit.signpic.entry.EntryId;
import net.teamfruit.signpic.mode.CurrentMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelBlockRenderer.class)
public abstract class ModelBlockRendererMixin {
    @Inject(method = "tesselateBlock", at = @At("HEAD"), cancellable = true)
    private void signpic$hidePictureSignModel(BlockQuadOutput output, float x, float y, float z, BlockAndTintGetter level, BlockPos pos, BlockState state, BlockStateModel model, long seed, CallbackInfo ci) {
        if (!(state.getBlock() instanceof SignBlock) || CurrentMode.INSTANCE.isState(CurrentMode.State.SEE)) {
            return;
        }
        if (!(level instanceof BlockGetter blockGetter)) {
            return;
        }
        BlockEntity blockEntity = blockGetter.getBlockEntity(pos);
        if (!(blockEntity instanceof SignBlockEntity sign)) {
            return;
        }
        if (EntryId.fromSignText(sign.getFrontText()).isValid() || EntryId.fromSignText(sign.getBackText()).isValid()) {
            ci.cancel();
        }
    }
}
