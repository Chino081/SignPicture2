package net.teamfruit.signpic;

import net.minecraft.client.Minecraft;
import net.teamfruit.signpic.client.SignPictureInteractions;
import net.teamfruit.signpic.client.SignPictureKeys;
import net.teamfruit.signpic.image.SignPictureImageCache;
import net.teamfruit.signpic.render.SignPictureSignModelHider;
import net.teamfruit.signpic.render.SignPictureSignRefresher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public final class SignPictureClient {
    public static final String MOD_ID = "signpic";
    public static final String MOD_NAME = "SignPicture";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final SignPictureImageCache IMAGE_CACHE = new SignPictureImageCache();

    private static Path gameDirectory;

    private SignPictureClient() {
    }

    public static void initialize(Path gameDirectory, String platform) {
        SignPictureClient.gameDirectory = gameDirectory;
        LOGGER.info("SignPicture initialized for {}.", platform);
    }

    public static Path gameDirectory() {
        if (gameDirectory == null) {
            throw new IllegalStateException("SignPicture platform has not been initialized");
        }
        return gameDirectory;
    }

    public static void tick(Minecraft client) {
        SignPictureKeys.tick(client);
        SignPictureInteractions.tick(client);
        SignPictureSignModelHider.tick();
        SignPictureSignRefresher.tick();
        IMAGE_CACHE.tick();
    }

    public static void onLevelChanged() {
        IMAGE_CACHE.clearRuntimeTextures();
    }
}
