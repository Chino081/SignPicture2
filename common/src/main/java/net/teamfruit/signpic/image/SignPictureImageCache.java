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

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.stream.ImageInputStream;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;

public final class SignPictureImageCache {
    private final Map<ContentId, SignPictureImage> images = new ConcurrentHashMap<>();
    private ExecutorService executor;

    public SignPictureImage get(ContentId id) {
        return images.computeIfAbsent(id, this::startLoad);
    }

    public void tick() {
        images.values().forEach(SignPictureImage::tickAnimation);
    }

    public void clearRuntimeTextures() {
        Minecraft minecraft = Minecraft.getInstance();
        images.forEach((id, image) -> {
            Identifier textureId = image.textureId();
            if (!id.isResource() && textureId != null) {
                minecraft.getTextureManager().release(textureId);
            }
            image.closeAnimationFrames();
        });
        images.clear();
    }

    public void clearAll() {
        clearRuntimeTextures();
    }

    public void clear(ContentId id) {
        SignPictureImage image = images.remove(id);
        if (image != null) {
            if (!id.isResource() && image.textureId() != null) {
                Minecraft.getInstance().getTextureManager().release(image.textureId());
            }
            image.closeAnimationFrames();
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
            DecodedImage decodedImage = resizeIfNeeded(readImage(bytes));
            NativeImage texturePixels = copyNativeImage(decodedImage.frames[0]);
            int width = texturePixels.getWidth();
            int height = texturePixels.getHeight();
            Identifier textureId = Identifier.fromNamespaceAndPath(SignPictureClient.MOD_ID, "remote/" + Hashing.md5(id.uri()));
            boolean animated = decodedImage.isAnimated();
            if (!animated) {
                decodedImage.closeFrames();
            }
            Minecraft.getInstance().execute(() -> {
                if (images.get(id) != image) {
                    texturePixels.close();
                    decodedImage.closeFrames();
                    return;
                }
                try {
                    DynamicTexture texture = new DynamicTexture(textureId::getPath, texturePixels);
                    Minecraft.getInstance().getTextureManager().register(textureId, texture);
                    image.size(width, height);
                    image.textureId(textureId);
                    image.dynamicTexture(texture);
                    if (animated) {
                        image.animationFrames(decodedImage.frames, decodedImage.delaysMs);
                    }
                    image.status(SignPictureImage.Status.AVAILABLE);
                    image.message("Available");
                } catch (Exception e) {
                    image.status(SignPictureImage.Status.ERROR);
                    image.message(e.getMessage());
                    texturePixels.close();
                    decodedImage.closeFrames();
                }
            });
        } catch (Exception e) {
            image.status(SignPictureImage.Status.ERROR);
            image.message(e.getMessage());
            SignPictureClient.LOGGER.warn("Failed to load SignPicture image {}", id.uri(), e);
        }
    }

    private static DecodedImage readImage(byte[] bytes) throws IOException {
        ImageIO.setUseCache(false);
        ImageIO.scanForPlugins();
        IOException imageIoError = null;
        try (ImageInputStream stream = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (stream != null) {
                List<ImageReader> readers = new ArrayList<>();
                ImageIO.getImageReaders(stream).forEachRemaining(readers::add);
                readers.sort((left, right) -> Boolean.compare(isPreferredImageReader(right), isPreferredImageReader(left)));
                for (ImageReader reader : readers) {
                    try {
                        stream.seek(0L);
                        DecodedImage decoded = readWithReader(reader, stream);
                        if (decoded != null) {
                            return decoded;
                        }
                    } catch (IOException e) {
                        if (imageIoError == null) {
                            imageIoError = e;
                        }
                    } finally {
                        reader.dispose();
                    }
                }
            }
        }
        try {
            return new DecodedImage(new NativeImage[]{NativeImage.read(bytes)}, new int[]{0});
        } catch (IOException nativeError) {
            if (imageIoError != null) {
                nativeError.addSuppressed(imageIoError);
            }
            throw nativeError;
        }
    }

    private static DecodedImage readWithReader(ImageReader reader, ImageInputStream stream) throws IOException {
        reader.setInput(stream, false, false);
        String format = reader.getFormatName();
        boolean gif = "gif".equalsIgnoreCase(format);
        if (gif && SignPictureConfig.imageAnimationGif()) {
            return readGif(reader);
        }
        int frameCount = 1;
        List<NativeImage> frames = new ArrayList<>(frameCount);
        int[] delays = new int[frameCount];
        try {
            for (int i = 0; i < frameCount; i++) {
                BufferedImage buffered = reader.read(i);
                frames.add(toNativeImage(buffered));
                delays[i] = gif ? getFrameDelayMs(reader, i) : 0;
            }
        } catch (IndexOutOfBoundsException ignored) {
            if (frames.isEmpty()) {
                return null;
            }
        }
        return new DecodedImage(frames.toArray(NativeImage[]::new), delays);
    }

    private static DecodedImage readGif(ImageReader reader) throws IOException {
        int frameCount = getImageCount(reader);
        List<NativeImage> frames = new ArrayList<>(frameCount);
        int[] delays = new int[frameCount];
        int[] canvasSize = getGifCanvasSize(reader);
        BufferedImage canvas = null;
        BufferedImage restore = null;
        GifFrameMeta previous = null;
        for (int i = 0; i < frameCount; i++) {
            BufferedImage frameImage = toArgbImage(reader.read(i));
            GifFrameMeta meta = getGifFrameMeta(reader, i, frameImage.getWidth(), frameImage.getHeight());
            if (canvas == null) {
                int width = canvasSize[0] > 0 ? canvasSize[0] : meta.left + frameImage.getWidth();
                int height = canvasSize[1] > 0 ? canvasSize[1] : meta.top + frameImage.getHeight();
                canvas = new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_ARGB);
            }
            if (previous != null) {
                applyGifDisposal(canvas, previous, restore);
            }
            BufferedImage nextRestore = "restoreToPrevious".equals(meta.disposalMethod) ? copyArgbImage(canvas) : null;
            Graphics2D graphics = canvas.createGraphics();
            graphics.setComposite(AlphaComposite.SrcOver);
            graphics.drawImage(frameImage, meta.left, meta.top, null);
            graphics.dispose();
            frames.add(toNativeImage(canvas));
            delays[i] = meta.delayMs;
            restore = nextRestore;
            previous = meta;
        }
        if (frames.isEmpty()) {
            return null;
        }
        return new DecodedImage(frames.toArray(NativeImage[]::new), delays);
    }

    private static void applyGifDisposal(BufferedImage canvas, GifFrameMeta previous, BufferedImage restore) {
        if ("restoreToBackgroundColor".equals(previous.disposalMethod)) {
            Graphics2D graphics = canvas.createGraphics();
            graphics.setComposite(AlphaComposite.Clear);
            graphics.fillRect(previous.left, previous.top, previous.width, previous.height);
            graphics.dispose();
        } else if ("restoreToPrevious".equals(previous.disposalMethod) && restore != null) {
            Graphics2D graphics = canvas.createGraphics();
            graphics.setComposite(AlphaComposite.Src);
            graphics.drawImage(restore, 0, 0, null);
            graphics.dispose();
        }
    }

    private static int[] getGifCanvasSize(ImageReader reader) {
        try {
            IIOMetadata metadata = reader.getStreamMetadata();
            Node root = metadata.getAsTree("javax_imageio_gif_stream_1.0");
            Node screen = findNode(root, "LogicalScreenDescriptor");
            return new int[]{
                    getIntAttribute(screen, "logicalScreenWidth", -1),
                    getIntAttribute(screen, "logicalScreenHeight", -1)
            };
        } catch (Exception e) {
            return new int[]{-1, -1};
        }
    }

    private static GifFrameMeta getGifFrameMeta(ImageReader reader, int frame, int fallbackWidth, int fallbackHeight) {
        try {
            IIOMetadata metadata = reader.getImageMetadata(frame);
            Node root = metadata.getAsTree("javax_imageio_gif_image_1.0");
            Node descriptor = findNode(root, "ImageDescriptor");
            Node control = findNode(root, "GraphicControlExtension");
            int left = getIntAttribute(descriptor, "imageLeftPosition", 0);
            int top = getIntAttribute(descriptor, "imageTopPosition", 0);
            int width = getIntAttribute(descriptor, "imageWidth", fallbackWidth);
            int height = getIntAttribute(descriptor, "imageHeight", fallbackHeight);
            int delayMs = getIntAttribute(control, "delayTime", 5) * 10;
            String disposalMethod = getStringAttribute(control, "disposalMethod", "none");
            return new GifFrameMeta(left, top, Math.max(1, width), Math.max(1, height), Math.max(20, delayMs), disposalMethod);
        } catch (Exception e) {
            return new GifFrameMeta(0, 0, fallbackWidth, fallbackHeight, 50, "none");
        }
    }

    private static boolean isPreferredImageReader(ImageReader reader) {
        return reader.getClass().getName().startsWith("com.twelvemonkeys.");
    }

    private static int getImageCount(ImageReader reader) {
        try {
            int count = reader.getNumImages(true);
            return Math.max(1, count);
        } catch (IOException | UnsupportedOperationException e) {
            return 1;
        }
    }

    private static int getFrameDelayMs(ImageReader reader, int frame) {
        try {
            IIOMetadata metadata = reader.getImageMetadata(frame);
            Node root = metadata.getAsTree("javax_imageio_gif_image_1.0");
            Node control = findNode(root, "GraphicControlExtension");
            if (control == null) {
                return 50;
            }
            NamedNodeMap attributes = control.getAttributes();
            Node delay = attributes == null ? null : attributes.getNamedItem("delayTime");
            if (delay == null) {
                return 50;
            }
            return Integer.parseInt(delay.getNodeValue()) * 10;
        } catch (Exception e) {
            return 50;
        }
    }

    private static int getIntAttribute(Node node, String name, int fallback) {
        String value = getStringAttribute(node, name, null);
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String getStringAttribute(Node node, String name, String fallback) {
        if (node == null) {
            return fallback;
        }
        NamedNodeMap attributes = node.getAttributes();
        Node attribute = attributes == null ? null : attributes.getNamedItem(name);
        return attribute == null ? fallback : attribute.getNodeValue();
    }

    private static Node findNode(Node node, String name) {
        if (node == null) {
            return null;
        }
        if (name.equals(node.getNodeName())) {
            return node;
        }
        for (Node child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            Node match = findNode(child, name);
            if (match != null) {
                return match;
            }
        }
        return null;
    }

    private static NativeImage toNativeImage(BufferedImage source) {
        BufferedImage converted = toArgbImage(source);
        NativeImage image = new NativeImage(converted.getWidth(), converted.getHeight(), false);
        for (int y = 0; y < converted.getHeight(); y++) {
            for (int x = 0; x < converted.getWidth(); x++) {
                image.setPixel(x, y, converted.getRGB(x, y));
            }
        }
        return image;
    }

    private static BufferedImage toArgbImage(BufferedImage source) {
        if (source.getType() == BufferedImage.TYPE_INT_ARGB) {
            return source;
        }
        BufferedImage converted = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = converted.createGraphics();
        graphics.setComposite(AlphaComposite.Src);
        graphics.drawImage(source, 0, 0, null);
        graphics.dispose();
        return converted;
    }

    private static BufferedImage copyArgbImage(BufferedImage source) {
        BufferedImage copy = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = copy.createGraphics();
        graphics.setComposite(AlphaComposite.Src);
        graphics.drawImage(source, 0, 0, null);
        graphics.dispose();
        return copy;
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

    private static DecodedImage resizeIfNeeded(DecodedImage source) {
        NativeImage first = source.frames[0];
        int maxWidth = SignPictureConfig.imageWidthLimit() <= 0 ? first.getWidth() : SignPictureConfig.imageWidthLimit();
        int maxHeight = SignPictureConfig.imageHeightLimit() <= 0 ? first.getHeight() : SignPictureConfig.imageHeightLimit();
        if (first.getWidth() <= maxWidth && first.getHeight() <= maxHeight) {
            return source;
        }
        float scale = Math.min(maxWidth / (float) first.getWidth(), maxHeight / (float) first.getHeight());
        int width = Math.max(1, Math.round(first.getWidth() * scale));
        int height = Math.max(1, Math.round(first.getHeight() * scale));
        NativeImage[] resizedFrames = new NativeImage[source.frames.length];
        for (int i = 0; i < source.frames.length; i++) {
            resizedFrames[i] = resizeTo(source.frames[i], width, height);
        }
        source.closeFrames();
        return new DecodedImage(resizedFrames, source.delaysMs);
    }

    private static NativeImage resizeTo(NativeImage source, int width, int height) {
        NativeImage resized = new NativeImage(width, height, false);
        source.resizeSubRectTo(0, 0, source.getWidth(), source.getHeight(), resized);
        return resized;
    }

    private static NativeImage copyNativeImage(NativeImage source) {
        NativeImage copy = new NativeImage(source.getWidth(), source.getHeight(), false);
        copy.copyFrom(source);
        return copy;
    }

    private record DecodedImage(NativeImage[] frames, int[] delaysMs) {
        private boolean isAnimated() {
            return this.frames.length > 1;
        }

        private void closeFrames() {
            for (NativeImage frame : this.frames) {
                if (frame != null && !frame.isClosed()) {
                    frame.close();
                }
            }
        }
    }

    private record GifFrameMeta(int left, int top, int width, int height, int delayMs, String disposalMethod) {
    }
}
