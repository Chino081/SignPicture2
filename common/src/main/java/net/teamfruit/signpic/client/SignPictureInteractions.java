package net.teamfruit.signpic.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.teamfruit.signpic.entry.EntryId;
import net.teamfruit.signpic.entry.SignPictureItemEntry;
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
                if (!target.isValid()) {
                    target = heldSignPicture(client);
                }
                if (target.isValid()) {
                    client.setScreenAndShow(new SignPictureOptionScreen(target));
                    if (!mode.isState(CurrentMode.State.CONTINUE)) {
                        mode.clearMode();
                        mode.setState(CurrentMode.State.SEE, false);
                    }
                } else if (client.player != null) {
                    client.player.sendOverlayMessage(Component.translatable("signpic.over.mode.option.miss"));
                }
            } else if (mode.isMode(CurrentMode.Mode.SETPREVIEW)) {
                if (capturePreviewPlacement(client, mode)) {
                    mode.setState(CurrentMode.State.PREVIEW, true);
                    mode.clearMode();
                }
            }
        }
    }

    public static boolean capturePreviewPlacement(Minecraft client, CurrentMode mode) {
        if (client.level == null || client.player == null || client.hitResult == null || client.hitResult.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        BlockHitResult hit = (BlockHitResult) client.hitResult;
        Direction side = hit.getDirection();
        if (side == Direction.DOWN) {
            return false;
        }
        BlockPos target = hit.getBlockPos().relative(side);
        if (side.getAxis().isHorizontal()) {
            mode.setPreview(target, side, true);
        } else {
            int rotation = Mth.floor((client.player.getYRot() + 180.0f) * 16.0f / 360.0f + 0.5f) & 15;
            mode.setPreview(target, client.player.getDirection().getOpposite(), false, rotation);
        }
        return true;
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

    public static EntryId currentSignPictureTarget(Minecraft client) {
        EntryId target = lookingAtSignPicture(client);
        return target.isValid() ? target : heldSignPicture(client);
    }

    private static EntryId heldSignPicture(Minecraft client) {
        if (client.player == null) {
            return EntryId.BLANK;
        }
        SignPictureItemEntry mainHand = SignPictureItemEntry.from(client.player.getMainHandItem());
        if (mainHand.isValid()) {
            return mainHand.entryId();
        }
        SignPictureItemEntry offHand = SignPictureItemEntry.from(client.player.getOffhandItem());
        return offHand.isValid() ? offHand.entryId() : EntryId.BLANK;
    }
}
