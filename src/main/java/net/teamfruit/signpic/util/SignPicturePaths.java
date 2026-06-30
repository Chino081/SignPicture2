package net.teamfruit.signpic.util;

import net.fabricmc.loader.api.FabricLoader;
import net.teamfruit.signpic.SignPictureClient;
import net.teamfruit.signpic.config.SignPictureConfig;

import java.nio.file.Files;
import java.nio.file.Path;

public final class SignPicturePaths {
    private SignPicturePaths() {
    }

    public static Path root() {
        String configured = SignPictureConfig.signpicDir() == null ? "" : SignPictureConfig.signpicDir().trim();
        if (!configured.isEmpty()) {
            return Path.of(configured);
        }
        return FabricLoader.getInstance().getGameDir().resolve(SignPictureClient.MOD_ID);
    }

    public static Path cacheDir() {
        return ensure(root().resolve("cache"));
    }

    public static Path metaDir() {
        return ensure(root().resolve("meta"));
    }

    public static Path ensure(Path path) {
        try {
            Files.createDirectories(path);
        } catch (Exception e) {
            SignPictureClient.LOGGER.warn("Failed to create {}", path, e);
        }
        return path;
    }
}
