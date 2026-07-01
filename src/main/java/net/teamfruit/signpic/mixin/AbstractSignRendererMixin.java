package net.teamfruit.signpic.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractSignRenderer;
import net.minecraft.client.renderer.blockentity.state.SignRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.teamfruit.signpic.entry.EntryId;
import net.teamfruit.signpic.mode.CurrentMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSignRenderer.class)
public abstract class AbstractSignRendererMixin {
    @Inject(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/SignRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("HEAD"), cancellable = true)
    private void signpic$hideRawSignPictureText(SignRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState cameraRenderState, CallbackInfo ci) {
        boolean frontPicture = state.frontText != null && EntryId.fromSignText(state.frontText).isValid();
        boolean backPicture = state.backText != null && EntryId.fromSignText(state.backText).isValid();
        if (!frontPicture && !backPicture) {
            return;
        }
        if (!CurrentMode.INSTANCE.isState(CurrentMode.State.SEE)) {
            ci.cancel();
            return;
        }
        if (frontPicture) {
            state.frontText = null;
        }
        if (backPicture) {
            state.backText = null;
        }
    }
}
