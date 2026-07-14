package net.teamfruit.signpic.entry;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.Optional;

public final class SignPictureItemEntry {
    public static final SignPictureItemEntry BLANK = new SignPictureItemEntry(EntryId.BLANK, null, null);

    private final EntryId entryId;
    private final String customName;
    private final String rawName;

    private SignPictureItemEntry(EntryId entryId, String customName, String rawName) {
        this.entryId = entryId;
        this.customName = customName;
        this.rawName = rawName;
    }

    public static SignPictureItemEntry from(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return BLANK;
        }
        Component name = stack.get(DataComponents.CUSTOM_NAME);
        String rawName = name == null ? null : name.getString();
        EntryId fromBlockEntity = fromBlockEntityData(stack);
        if (fromBlockEntity.isValid()) {
            return new SignPictureItemEntry(fromBlockEntity, rawName, rawName);
        }
        EntryId fromName = fromCustomName(rawName);
        if (fromName.isValid()) {
            return new SignPictureItemEntry(fromName, visibleNameAfterEntry(rawName), rawName);
        }
        return BLANK;
    }

    public EntryId entryId() {
        return entryId;
    }

    public boolean isValid() {
        return entryId.isValid();
    }

    public boolean hasCustomName() {
        return customName != null && !customName.isEmpty();
    }

    public String customName() {
        return customName;
    }

    public String rawName() {
        return rawName == null ? "" : rawName;
    }

    private static EntryId fromBlockEntityData(ItemStack stack) {
        TypedEntityData<BlockEntityType<?>> blockEntityData = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (blockEntityData != null) {
            EntryId entry = fromSignBlockEntityTag(blockEntityData.copyTagWithoutId());
            if (entry.isValid()) {
                return entry;
            }
        }
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            CompoundTag tag = customData.copyTag();
            Optional<CompoundTag> blockEntityTag = tag.getCompound("BlockEntityTag");
            if (blockEntityTag.isPresent()) {
                EntryId entry = fromSignBlockEntityTag(blockEntityTag.get());
                if (entry.isValid()) {
                    return entry;
                }
            }
        }
        return EntryId.BLANK;
    }

    private static EntryId fromSignBlockEntityTag(CompoundTag tag) {
        EntryId modernFront = fromModernSignText(tag.getCompound("front_text"));
        if (modernFront.isValid()) {
            return modernFront;
        }
        EntryId modernBack = fromModernSignText(tag.getCompound("back_text"));
        if (modernBack.isValid()) {
            return modernBack;
        }
        StringBuilder legacy = new StringBuilder();
        for (int i = 1; i <= 4; i++) {
            legacy.append(componentLikeString(tag.getString("Text" + i).orElse("")));
        }
        EntryId legacyEntry = EntryId.from(legacy.toString());
        return legacyEntry.isValid() ? legacyEntry : EntryId.BLANK;
    }

    private static EntryId fromModernSignText(Optional<CompoundTag> optionalText) {
        if (optionalText.isEmpty()) {
            return EntryId.BLANK;
        }
        ListTag messages = optionalText.get().getListOrEmpty("messages");
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < Math.min(4, messages.size()); i++) {
            builder.append(componentLikeString(messages.getStringOr(i, "")));
        }
        EntryId entry = EntryId.from(builder.toString());
        return entry.isValid() ? entry : EntryId.BLANK;
    }

    private static EntryId fromCustomName(String name) {
        if (name == null || name.isEmpty()) {
            return EntryId.BLANK;
        }
        int index = name.lastIndexOf('}');
        String entrySource = index >= 0 ? name.substring(0, index + 1) : name;
        return EntryId.from(entrySource);
    }

    private static String visibleNameAfterEntry(String name) {
        if (name == null) {
            return null;
        }
        int index = name.lastIndexOf('}');
        if (index < 0 || index + 1 >= name.length()) {
            return null;
        }
        return name.substring(index + 1);
    }

    private static String componentLikeString(String source) {
        if (source == null || source.isEmpty()) {
            return "";
        }
        String value = source.trim();
        if (value.startsWith("{") && value.endsWith("}")) {
            int textIndex = value.indexOf("\"text\"");
            if (textIndex >= 0) {
                int colon = value.indexOf(':', textIndex);
                if (colon >= 0) {
                    return unquoteJsonString(value.substring(colon + 1).trim());
                }
            }
        }
        return unquoteJsonString(value);
    }

    private static String unquoteJsonString(String source) {
        String value = source;
        int end = findJsonStringEnd(value);
        if (end >= 0) {
            value = value.substring(0, end + 1);
        }
        if (value.length() >= 2 && value.charAt(0) == '"' && value.charAt(value.length() - 1) == '"') {
            value = value.substring(1, value.length() - 1)
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\")
                    .replace("\\n", "\n")
                    .replace("\\r", "\r")
                    .replace("\\t", "\t");
        }
        return value;
    }

    private static int findJsonStringEnd(String source) {
        if (source.isEmpty() || source.charAt(0) != '"') {
            return -1;
        }
        boolean escaped = false;
        for (int i = 1; i < source.length(); i++) {
            char ch = source.charAt(i);
            if (escaped) {
                escaped = false;
            } else if (ch == '\\') {
                escaped = true;
            } else if (ch == '"') {
                return i;
            }
        }
        return -1;
    }
}
