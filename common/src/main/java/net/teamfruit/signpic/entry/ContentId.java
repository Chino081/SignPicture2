package net.teamfruit.signpic.entry;

import net.minecraft.resources.Identifier;

public final class ContentId {
    public static final Identifier HIDE_TEXTURE = Identifier.fromNamespaceAndPath("signpic", "textures/state/hide.png");
    public static final Identifier ERROR_TEXTURE = Identifier.fromNamespaceAndPath("signpic", "textures/state/error.png");

    private final String id;

    private ContentId(String uri) {
        String normalized = uri == null ? "" : uri.trim();
        if (normalized.startsWith("http://")) {
            normalized = normalized.substring("http://".length());
        } else if (normalized.startsWith("https://")) {
            normalized = "$" + normalized.substring("https://".length());
        }
        this.id = normalized;
    }

    public static ContentId from(String uri) {
        return new ContentId(uri);
    }

    public String id() {
        return id;
    }

    public String uri() {
        if (id.startsWith("!")) {
            return id;
        }
        if (id.startsWith("$")) {
            return "https://" + id.substring(1);
        }
        if (id.startsWith("http://") || id.startsWith("https://")) {
            return id;
        }
        return "http://" + id;
    }

    public boolean isResource() {
        return id.startsWith("!");
    }

    public Identifier resourceId() {
        String raw = id.startsWith("!") ? id.substring(1) : id;
        Identifier parsed = Identifier.tryParse(raw);
        return parsed == null ? ERROR_TEXTURE : parsed;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof ContentId other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return id;
    }
}
