package net.teamfruit.signpic.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.teamfruit.signpic.entry.EntryId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SignBlockEntity.class)
public abstract class SignBlockEntityMixin {
    @Shadow
    public abstract SignText getFrontText();

    @Shadow
    public abstract SignText getBackText();

    @Shadow
    public abstract BlockPos getBlockPos();

    @Shadow
    public abstract Level getLevel();

    @Inject(method = "setText", at = @At("RETURN"))
    private void signpic$refreshPictureSignModel(SignText text, boolean front, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) {
            return;
        }
        if (!EntryId.fromSignText(getFrontText()).isValid() && !EntryId.fromSignText(getBackText()).isValid()) {
            return;
        }
        Level level = getLevel();
        Minecraft minecraft = Minecraft.getInstance();
        if (level == null || level != minecraft.level) {
            return;
        }
        BlockPos pos = getBlockPos();
        minecraft.level.setSectionDirtyWithNeighbors(pos.getX() >> 4, pos.getY() >> 4, pos.getZ() >> 4);
    }
}
