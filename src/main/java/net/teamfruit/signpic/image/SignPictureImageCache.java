package net.teamfruit.signpic.image;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.teamfruit.signpic.SignPictureClient;
import net.teamfruit.signpic.config.SignPictureConfig;
import net.teamfruit.signpic.entry.ContentId;
import net.teamfruit.signpic.util.Hashing;
import net.teamfruit.signpic.util.SignPicturePaths;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

public final class SignPictureImageCache {
    private final Map<ContentId, SignPictureImage> images = new ConcurrentHashMap<>();
    private ExecutorService executor;

    public SignPictureImage get(ContentId id) {
        return images.computeIfAbsent(id, this::startLoad);
    }

    public void tick() {
    }

    public void clearRuntimeTextures() {
        Minecraft minecraft = Minecraft.getInstance();
        images.values().forEach(image -> {
            Identifier textureId = image.textureId();
            if (textureId != null) {
                minecraft.getTextureManager().release(textureId);
            }
        });
        images.clear();
    }

    public void clearAll() {
        clearRuntimeTextures();
    }

    public void clear(ContentId id) {
        SignPictureImage image = images.remove(id);
        if (image != null && image.textureId() != null) {
            Minecraft.getInstance().getTextureManager().release(image.textureId());
        }
    }

    public void redownload(ContentId id) {
        clear(id);
        if (!id.isResource()) {
            try {
                Files.deleteIfExists(cachePath(id.uri()));
            } catch (IOException e) {
                SignPictureClient.LOGGER.warn("Failed to delete SignPicture cache {}", id.uri(), e);
            }
        }
        get(id);
    }

    private SignPictureImage startLoad(ContentId id) {
        SignPictureImage image = new SignPictureImage();
        if (id.isResource()) {
            image.status(SignPictureImage.Status.AVAILABLE);
            image.textureId(id.resourceId());
            image.message("Resource");
            return image;
        }
        CompletableFuture.runAsync(() -> loadRemote(id, image), executor());
        return image;
    }

    private synchronized ExecutorService executor() {
        if (executor == null) {
            executor = Executors.newFixedThreadPool(Math.max(1, SignPictureConfig.contentLoadThreads()), runnable -> {
                Thread thread = new Thread(runnable, "signpic-content");
                thread.setDaemon(true);
                return thread;
            });
        }
        return executor;
    }

    private void loadRemote(ContentId id, SignPictureImage image) {
        try {
            image.status(SignPictureImage.Status.DOWNLOADING);
            Path cachePath = cachePath(id.uri());
            if (!Files.isRegularFile(cachePath)) {
                download(id.uri(), cachePath);
            }
            image.status(SignPictureImage.Status.LOADING);
            byte[] bytes = Files.readAllBytes(cachePath);
            NativeImage nativeImage = readImage(bytes);
            nativeImage = resizeIfNeeded(nativeImage);
            int width = nativeImage.getWidth();
            int height = nativeImage.getHeight();
            Identifier textureId = Identifier.fromNamespaceAndPath(SignPictureClient.MOD_ID, "remote/" + Hashing.md5(id.uri()));
            NativeImage uploadImage = nativeImage;
            Minecraft.getInstance().execute(() -> {
                try {
                    DynamicTexture texture = new DynamicTexture(textureId::getPath, uploadImage);
                    Minecraft.getInstance().getTextureManager().register(textureId, texture);
                    image.size(width, height);
                    image.textureId(textureId);
                    image.status(SignPictureImage.Status.AVAILABLE);
                    image.message("Available");
                } catch (Exception e) {
                    image.status(SignPictureImage.Status.ERROR);
                    image.message(e.getMessage());
                    uploadImage.close();
                }
            });
        } catch (Exception e) {
            image.status(SignPictureImage.Status.ERROR);
            image.message(e.getMessage());
            SignPictureClient.LOGGER.warn("Failed to load SignPicture image {}", id.uri(), e);
        }
    }

    private static NativeImage readImage(byte[] bytes) throws IOException {
        try {
            return NativeImage.read(bytes);
        } catch (IOException nativeError) {
            try (InputStream input = new java.io.ByteArrayInputStream(bytes)) {
                BufferedImage buffered = ImageIO.read(input);
                if (buffered == null) {
                    throw nativeError;
                }
                return toNativeImage(buffered);
            }
        }
    }

    private static NativeImage toNativeImage(BufferedImage source) {
        NativeImage image = new NativeImage(source.getWidth(), source.getHeight(), false);
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int argb = source.getRGB(x, y);
                int abgr = (argb & 0xff00ff00) | ((argb & 0x00ff0000) >> 16) | ((argb & 0x000000ff) << 16);
                image.setPixelABGR(x, y, abgr);
            }
        }
        return image;
    }

    private static Path cachePath(String uri) {
        return SignPicturePaths.cacheDir().resolve(Hashing.md5(uri));
    }

    private static void download(String uri, Path cachePath) throws IOException {
        URI parsed = URI.create(uri);
        String scheme = parsed.getScheme();
        if (!Objects.equals("http", scheme) && !Objects.equals("https", scheme)) {
            throw new IOException("Unsupported protocol: " + scheme);
        }
        HttpURLConnection connection = (HttpURLConnection) parsed.toURL().openConnection();
        connection.setConnectTimeout(SignPictureConfig.httpDownloadTimeout());
        connection.setReadTimeout(SignPictureConfig.httpDownloadTimeout());
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent", "SignPicture/2 Fabric");
        long length = connection.getContentLengthLong();
        if (SignPictureConfig.contentMaxByte() > 0 && length > SignPictureConfig.contentMaxByte()) {
            throw new IOException("Content too large: " + length);
        }
        Path part = cachePath.resolveSibling(cachePath.getFileName() + ".part");
        long total = 0;
        try (InputStream input = connection.getInputStream()) {
            Files.createDirectories(cachePath.getParent());
            try (var output = Files.newOutputStream(part)) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = input.read(buffer)) >= 0) {
                    total += read;
                    if (SignPictureConfig.contentMaxByte() > 0 && total > SignPictureConfig.contentMaxByte()) {
                        throw new IOException("Content too large: " + total);
                    }
                    output.write(buffer, 0, read);
                }
            }
        } finally {
            connection.disconnect();
        }
        Files.move(part, cachePath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private static NativeImage resizeIfNeeded(NativeImage source) {
        int maxWidth = SignPictureConfig.imageWidthLimit() <= 0 ? source.getWidth() : SignPictureConfig.imageWidthLimit();
        int maxHeight = SignPictureConfig.imageHeightLimit() <= 0 ? source.getHeight() : SignPictureConfig.imageHeightLimit();
        if (source.getWidth() <= maxWidth && source.getHeight() <= maxHeight) {
            return source;
        }
        float scale = Math.min(maxWidth / (float) source.getWidth(), maxHeight / (float) source.getHeight());
        int width = Math.max(1, Math.round(source.getWidth() * scale));
        int height = Math.max(1, Math.round(source.getHeight() * scale));
        NativeImage resized = new NativeImage(width, height, false);
        source.resizeSubRectTo(0, 0, source.getWidth(), source.getHeight(), resized);
        source.close();
        return resized;
    }
}
