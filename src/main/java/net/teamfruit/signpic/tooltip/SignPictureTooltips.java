package net.teamfruit.signpic.tooltip;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SignItem;
import net.teamfruit.signpic.attr.SignPictureMeta;
import net.teamfruit.signpic.config.SignPictureConfig;
import net.teamfruit.signpic.entry.ContentId;
import net.teamfruit.signpic.entry.EntryId;
import net.teamfruit.signpic.entry.SignPictureItemEntry;

import java.util.List;

public final class SignPictureTooltips {
    private SignPictureTooltips() {
    }

    public static void apply(ItemStack stack, List<Component> tooltip) {
        if (!(stack.getItem() instanceof SignItem)) {
            return;
        }
        SignPictureItemEntry itemEntry = SignPictureItemEntry.from(stack);
        if (itemEntry.isValid()) {
            applySignPictureTooltip(itemEntry, tooltip);
        } else if (SignPictureConfig.signTooltip()) {
            tooltip.add(Component.translatable("signpic.item.sign.desc", "\\").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    private static void applySignPictureTooltip(SignPictureItemEntry itemEntry, List<Component> tooltip) {
        EntryId entry = itemEntry.entryId();
        ContentId contentId = entry.contentId();
        Component title = null;
        if (itemEntry.hasCustomName()) {
            title = Component.literal(itemEntry.customName());
        } else if (contentId != null) {
            title = Component.translatable("signpic.item.sign.desc.named", contentId.uri());
        }
        if (title != null) {
            if (tooltip.isEmpty()) {
                tooltip.add(title);
            } else {
                tooltip.set(0, title);
            }
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !minecraft.options.keyShift.isDown()) {
            tooltip.add(Component.translatable("signpic.item.hold", minecraft.options.keyShift.getTranslatedKeyMessage()).withStyle(ChatFormatting.GRAY));
            return;
        }
        SignPictureMeta meta = entry.meta();
        tooltip.add(Component.translatable("signpic.item.sign.desc.named.prop.size", format(meta.width), format(meta.height)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("signpic.item.sign.desc.named.prop.offset", format(meta.offsetX), format(meta.offsetY), format(meta.offsetZ)).withStyle(ChatFormatting.GRAY));
        if (itemEntry.hasCustomName() && contentId != null) {
            tooltip.add(Component.translatable("signpic.item.sign.desc.named.url", contentId.uri()).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("signpic.item.sign.desc.named.raw", itemEntry.rawName()).withStyle(ChatFormatting.GRAY));
    }

    private static String format(float value) {
        if (Float.isNaN(value)) {
            return "?";
        }
        if (value == (long) value) {
            return Long.toString((long) value);
        }
        return Float.toString(value);
    }
}
