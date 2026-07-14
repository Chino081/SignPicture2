package net.teamfruit.signpic.mixin;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.teamfruit.signpic.render.SignPictureSignModelHider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false)
public abstract class SodiumBlockRendererMixin {
    @Inject(method = "renderModel", at = @At("HEAD"), cancellable = true, require = 0)
    private void signpic$hideSodiumPictureSignModel(BlockStateModel model, BlockState state, BlockPos pos, BlockPos offset, CallbackInfo ci) {
        BlockAndTintGetter level = ((SodiumBlockRenderContextAccessor) this).signpic$getLevel();
        if (SignPictureSignModelHider.shouldHide(level, pos)) {
            ci.cancel();
        }
    }
}
