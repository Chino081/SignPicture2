package net.teamfruit.signpic.image;

import net.minecraft.resources.Identifier;

public final class SignPictureImage {
    public enum Status {
        QUEUED,
        DOWNLOADING,
        LOADING,
        AVAILABLE,
        ERROR
    }

    private volatile Status status = Status.QUEUED;
    private volatile String message = "";
    private volatile Identifier textureId;
    private volatile int width = 1;
    private volatile int height = 1;

    public Status status() {
        return status;
    }

    public void status(Status status) {
        this.status = status;
    }

    public String message() {
        return message;
    }

    public void message(String message) {
        this.message = message == null ? "" : message;
    }

    public Identifier textureId() {
        return textureId;
    }

    public void textureId(Identifier textureId) {
        this.textureId = textureId;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public void size(int width, int height) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
    }
}
