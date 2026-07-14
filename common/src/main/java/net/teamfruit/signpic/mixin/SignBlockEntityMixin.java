package net.teamfruit.signpic.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.teamfruit.signpic.entry.EntryId;
import net.teamfruit.signpic.render.SignPictureSignModelHider;
import net.teamfruit.signpic.render.SignPictureSignRefresher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SignBlockEntity.class)
public abstract class SignBlockEntityMixin extends BlockEntity {
    private SignBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Shadow
    public abstract SignText getFrontText();

    @Shadow
    public abstract SignText getBackText();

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
        SignPictureSignModelHider.markPending(pos);
        SignPictureSignRefresher.refresh(pos);
    }
}
