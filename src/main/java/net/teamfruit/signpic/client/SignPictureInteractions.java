package net.teamfruit.signpic.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.teamfruit.signpic.entry.EntryId;
import net.teamfruit.signpic.gui.SignPictureOptionScreen;
import net.teamfruit.signpic.gui.SignPictureScreen;
import net.teamfruit.signpic.mode.CurrentMode;

public final class SignPictureInteractions {
    private SignPictureInteractions() {
    }

    public static void tick(Minecraft client) {
        CurrentMode mode = CurrentMode.INSTANCE;
        if (!mode.isMode()) {
            return;
        }
        while (client.options.keyUse.consumeClick()) {
            if (mode.isMode(CurrentMode.Mode.OPTION)) {
                EntryId target = lookingAtSignPicture(client);
                if (target.isValid()) {
                    client.setScreenAndShow(new SignPictureOptionScreen(target));
                    if (!mode.isState(CurrentMode.State.CONTINUE)) {
                        mode.clearMode();
                    }
                }
            } else if (mode.isMode(CurrentMode.Mode.SETPREVIEW)) {
                mode.setState(CurrentMode.State.PREVIEW, true);
                mode.clearMode();
                client.setScreenAndShow(new SignPictureScreen(mode.entryId().contentId() == null ? "" : mode.entryId().contentId().uri()));
            }
        }
    }

    private static EntryId lookingAtSignPicture(Minecraft client) {
        if (client.level == null || client.hitResult == null || client.hitResult.getType() != HitResult.Type.BLOCK) {
            return EntryId.BLANK;
        }
        BlockEntity blockEntity = client.level.getBlockEntity(((BlockHitResult) client.hitResult).getBlockPos());
        if (!(blockEntity instanceof SignBlockEntity sign)) {
            return EntryId.BLANK;
        }
        EntryId front = EntryId.fromSignText(sign.getFrontText());
        if (front.isValid()) {
            return front;
        }
        EntryId back = EntryId.fromSignText(sign.getBackText());
        return back.isValid() ? back : EntryId.BLANK;
    }
}
