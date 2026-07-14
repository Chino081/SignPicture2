package net.teamfruit.signpic.image;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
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
    private volatile DynamicTexture dynamicTexture;
    private volatile Animation animation = Animation.EMPTY;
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

    public void dynamicTexture(DynamicTexture dynamicTexture) {
        this.dynamicTexture = dynamicTexture;
    }

    public void animationFrames(NativeImage[] frames, int[] delaysMs) {
        this.animation = Animation.create(frames, delaysMs);
    }

    public void tickAnimation() {
        DynamicTexture texture = this.dynamicTexture;
        Animation animation = this.animation;
        if (texture == null || !animation.isAnimated()) {
            return;
        }
        NativeImage frame = animation.nextFrame(System.currentTimeMillis());
        if (frame == null) {
            return;
        }
        NativeImage pixels = texture.getPixels();
        if (pixels == null || pixels.isClosed()) {
            return;
        }
        if (pixels.getWidth() != frame.getWidth() || pixels.getHeight() != frame.getHeight()) {
            return;
        }
        pixels.copyFrom(frame);
        texture.upload();
    }

    public void closeAnimationFrames() {
        Animation old = this.animation;
        this.animation = Animation.EMPTY;
        this.dynamicTexture = null;
        old.closeFrames();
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

    private static final class Animation {
        private static final Animation EMPTY = new Animation(new NativeImage[0], new int[0]);
        private static final int MIN_DELAY_MS = 20;

        private final NativeImage[] frames;
        private final int[] delaysMs;
        private int currentFrame;
        private long nextFrameAtMs;

        private Animation(NativeImage[] frames, int[] delaysMs) {
            this.frames = frames;
            this.delaysMs = delaysMs;
        }

        private static Animation create(NativeImage[] frames, int[] delaysMs) {
            if (frames == null || frames.length <= 1) {
                return EMPTY;
            }
            Animation animation = new Animation(frames, delaysMs == null ? new int[0] : delaysMs);
            animation.nextFrameAtMs = System.currentTimeMillis() + animation.delayMs(0);
            return animation;
        }

        private boolean isAnimated() {
            return this.frames.length > 1;
        }

        private NativeImage nextFrame(long nowMs) {
            if (nowMs < this.nextFrameAtMs || this.frames.length <= 1) {
                return null;
            }
            this.currentFrame = (this.currentFrame + 1) % this.frames.length;
            this.nextFrameAtMs = nowMs + delayMs(this.currentFrame);
            return this.frames[this.currentFrame];
        }

        private int delayMs(int frame) {
            if (frame >= 0 && frame < this.delaysMs.length) {
                return Math.max(MIN_DELAY_MS, this.delaysMs[frame]);
            }
            return 50;
        }

        private void closeFrames() {
            for (NativeImage frame : this.frames) {
                if (frame != null && !frame.isClosed()) {
                    frame.close();
                }
            }
        }
    }
}
