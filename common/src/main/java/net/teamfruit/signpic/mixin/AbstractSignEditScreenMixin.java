package net.teamfruit.signpic.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.teamfruit.signpic.entry.EntryId;
import net.teamfruit.signpic.mode.CurrentMode;
import net.teamfruit.signpic.render.SignPictureSignModelHider;
import net.teamfruit.signpic.render.SignPictureSignRefresher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSignEditScreen.class)
public abstract class AbstractSignEditScreenMixin {
    @Shadow
    @Final
    private String[] messages;

    @Shadow
    @Final
    protected SignBlockEntity sign;

    @Shadow
    private SignText text;

    @Shadow
    @Final
    private boolean isFrontText;

    @Inject(method = "init", at = @At("TAIL"))
    private void signpic$applyPlaceModeText(CallbackInfo ci) {
        CurrentMode mode = CurrentMode.INSTANCE;
        if (!mode.isMode(CurrentMode.Mode.PLACE)) {
            return;
        }
        EntryId entry = mode.handSign().isValid() ? mode.handSign() : mode.entryId();
        if (!entry.isValid() || !entry.isPlaceable()) {
            mode.clearMode();
            mode.setState(CurrentMode.State.PREVIEW, false);
            mode.setState(CurrentMode.State.SEE, false);
            return;
        }
        String raw = entry.raw();
        for (int i = 0; i < 4; i++) {
            int from = 15 * i;
            int to = Math.min(from + 15, raw.length());
            this.messages[i] = from < raw.length() ? raw.substring(from, to) : "";
            this.text = this.text.setMessage(i, Component.literal(this.messages[i]));
        }
        this.sign.setText(this.text, this.isFrontText);
        BlockPos pos = this.sign.getBlockPos();
        SignPictureSignModelHider.markPending(pos);
        SignPictureSignRefresher.refresh(pos);
        if (!mode.isState(CurrentMode.State.CONTINUE)) {
            mode.clearMode();
            mode.setState(CurrentMode.State.PREVIEW, false);
            mode.setState(CurrentMode.State.SEE, false);
        }
    }
}
