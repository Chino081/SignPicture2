package net.teamfruit.signpic;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.teamfruit.signpic.client.SignPictureInteractions;
import net.teamfruit.signpic.client.SignPictureKeys;
import net.teamfruit.signpic.config.SignPictureConfig;
import net.teamfruit.signpic.gui.SignPictureScreen;
import net.teamfruit.signpic.image.SignPictureImageCache;
import net.teamfruit.signpic.render.SignPictureSignModelHider;
import net.teamfruit.signpic.render.SignPictureSignRefresher;
import net.teamfruit.signpic.render.SignPictureWorldRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.mojang.brigadier.arguments.StringArgumentType.greedyString;
import static com.mojang.brigadier.arguments.StringArgumentType.getString;

public final class SignPictureClient implements ClientModInitializer {
    public static final String MOD_ID = "signpic";
    public static final String MOD_NAME = "SignPicture";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final SignPictureImageCache IMAGE_CACHE = new SignPictureImageCache();

    @Override
    public void onInitializeClient() {
        SignPictureConfig.register();
        SignPictureKeys.register();
        registerEvents();
        registerCommands();
        LOGGER.info("SignPicture initialized for Fabric.");
    }

    private static void registerEvents() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            SignPictureKeys.tick(client);
            SignPictureInteractions.tick(client);
            SignPictureSignModelHider.tick();
            SignPictureSignRefresher.tick();
            IMAGE_CACHE.tick();
        });
        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> IMAGE_CACHE.clearRuntimeTextures());
        LevelRenderEvents.COLLECT_SUBMITS.register(SignPictureWorldRenderer::render);
    }

    private static void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
                ClientCommands.literal("signpic")
                        .then(ClientCommands.literal("image")
                                .then(ClientCommands.literal("open")
                                        .then(ClientCommands.argument("url", greedyString())
                                                .executes(context -> {
                                                    String url = getString(context, "url");
                                                    Minecraft.getInstance().execute(() -> SignPictureScreen.openWith(url));
                                                    context.getSource().sendFeedback(Component.translatable("signpic.chat.image.open", url));
                                                    return 1;
                                                }))))
                        .then(ClientCommands.literal("reload")
                                .executes(context -> {
                                    IMAGE_CACHE.clearAll();
                                    context.getSource().sendFeedback(Component.translatable("signpic.chat.reload"));
                                    return 1;
                                }))
        ));
    }
}
