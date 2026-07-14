package net.teamfruit.signpic.fabric;

import fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.config.ModConfig;
import net.teamfruit.signpic.SignPictureClient;
import net.teamfruit.signpic.client.SignPictureKeys;
import net.teamfruit.signpic.config.SignPictureConfig;
import net.teamfruit.signpic.gui.SignPictureScreen;
import net.teamfruit.signpic.render.SignPictureWorldRenderer;

import static com.mojang.brigadier.arguments.StringArgumentType.getString;
import static com.mojang.brigadier.arguments.StringArgumentType.greedyString;

public final class SignPictureFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SignPictureClient.initialize(FabricLoader.getInstance().getGameDir(), "Fabric");
        ConfigRegistry.INSTANCE.register(SignPictureClient.MOD_ID, ModConfig.Type.CLIENT, SignPictureConfig.SPEC, "signpic.toml");
        KeyMappingHelper.registerKeyMapping(SignPictureKeys.createOpenGuiMapping());
        registerEvents();
        registerCommands();
    }

    private static void registerEvents() {
        ClientTickEvents.END_CLIENT_TICK.register(SignPictureClient::tick);
        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> SignPictureClient.onLevelChanged());
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> SignPictureWorldRenderer.render(context.submitNodeCollector()));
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
                                    SignPictureClient.IMAGE_CACHE.clearAll();
                                    context.getSource().sendFeedback(Component.translatable("signpic.chat.reload"));
                                    return 1;
                                }))
        ));
    }
}
