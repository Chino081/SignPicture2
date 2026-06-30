package net.teamfruit.signpic.entry;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.SignText;
import net.teamfruit.signpic.attr.SignPictureMeta;

public final class EntryId {
    public static final EntryId BLANK = new EntryId("");

    private final String raw;
    private ContentId contentId;
    private SignPictureMeta meta;
    private Boolean valid;
    private Boolean outdated;

    private EntryId(String raw) {
        this.raw = raw == null ? "" : raw;
    }

    public static EntryId from(String raw) {
        if (raw == null || raw.isEmpty()) {
            return BLANK;
        }
        return new EntryId(raw);
    }

    public static EntryId fromSignText(SignText text) {
        StringBuilder builder = new StringBuilder();
        for (Component line : text.getMessages(false)) {
            builder.append(line == null ? "" : line.getString());
        }
        return from(builder.toString());
    }

    public String raw() {
        return raw;
    }

    public boolean isValid() {
        if (valid == null) {
            String content = contentSource();
            valid = content != null && !content.isBlank() && !all(content, '!') && !all(content, '$') && metaSource() != null;
        }
        return valid;
    }

    public boolean isOutdated() {
        if (outdated == null) {
            outdated = raw.endsWith("]") && raw.contains("[");
        }
        return outdated;
    }

    public ContentId contentId() {
        if (contentId == null) {
            String id = contentSource();
            contentId = id == null ? null : ContentId.from(id);
        }
        return contentId;
    }

    public SignPictureMeta meta() {
        if (meta == null) {
            meta = SignPictureMeta.parse(metaSource());
        }
        return meta;
    }

    public boolean isPlaceable() {
        return raw.length() <= 60;
    }

    public boolean isNameable() {
        return raw.length() <= 40;
    }

    public String metaSourceOrEmpty() {
        String source = metaSource();
        return source == null ? "" : source;
    }

    private boolean hasContentId() {
        return !raw.isBlank() && !all(raw, '!') && !all(raw, '$');
    }

    private static boolean all(String value, char ch) {
        if (value.isEmpty()) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) != ch) {
                return false;
            }
        }
        return true;
    }

    private boolean hasPrefix() {
        int index = raw.indexOf('#');
        return index >= 0 && index < 2;
    }

    private String contentSource() {
        if (!hasContentId()) {
            return null;
        }
        if (raw.contains("[") && raw.endsWith("]")) {
            return raw.substring(0, raw.lastIndexOf('['));
        }
        if (hasPrefix() && raw.contains("{")) {
            int start = raw.indexOf('#') + 1;
            int end = raw.lastIndexOf('{');
            return end > start ? raw.substring(start, end).trim() : null;
        }
        return raw.trim();
    }

    private String metaSource() {
        if (raw.endsWith("}") && raw.contains("{") && hasPrefix()) {
            int start = raw.lastIndexOf('{') + 1;
            int end = raw.length() - 1;
            return end >= start ? raw.substring(start, end) : null;
        }
        if (raw.endsWith("]") && raw.contains("[")) {
            String id = raw.substring(0, raw.lastIndexOf('['));
            if (id.contains(".") && id.contains("/")) {
                return raw.substring(raw.lastIndexOf('[') + 1, raw.length() - 1);
            }
        }
        return null;
    }
}
