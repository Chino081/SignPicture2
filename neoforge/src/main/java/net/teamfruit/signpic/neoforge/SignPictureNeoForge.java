package net.teamfruit.signpic.neoforge;

import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.teamfruit.signpic.SignPictureClient;
import net.teamfruit.signpic.client.SignPictureKeys;
import net.teamfruit.signpic.config.SignPictureConfig;
import net.teamfruit.signpic.gui.SignPictureScreen;
import net.teamfruit.signpic.render.SignPictureWorldRenderer;

import static com.mojang.brigadier.arguments.StringArgumentType.getString;
import static com.mojang.brigadier.arguments.StringArgumentType.greedyString;

@Mod(value = SignPictureClient.MOD_ID, dist = Dist.CLIENT)
public final class SignPictureNeoForge {
    public SignPictureNeoForge(IEventBus modBus, ModContainer container) {
        SignPictureClient.initialize(FMLPaths.GAMEDIR.get(), "NeoForge");
        container.registerConfig(ModConfig.Type.CLIENT, SignPictureConfig.SPEC, "signpic.toml");
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (mod, parent) -> new ConfigurationScreen(mod, parent));
        modBus.addListener(SignPictureNeoForge::registerKeyMappings);
        NeoForge.EVENT_BUS.addListener(SignPictureNeoForge::onClientTick);
        NeoForge.EVENT_BUS.addListener(SignPictureNeoForge::onLogout);
        NeoForge.EVENT_BUS.addListener(SignPictureNeoForge::submitGeometry);
        NeoForge.EVENT_BUS.addListener(SignPictureNeoForge::registerCommands);
    }

    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(SignPictureKeys.createOpenGuiMapping());
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        SignPictureClient.tick(Minecraft.getInstance());
    }

    private static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SignPictureClient.onLevelChanged();
    }

    private static void submitGeometry(SubmitCustomGeometryEvent event) {
        SignPictureWorldRenderer.render(event.getSubmitNodeCollector());
    }

    private static void registerCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("signpic")
                .then(Commands.literal("image")
                        .then(Commands.literal("open")
                                .then(Commands.argument("url", greedyString())
                                        .executes(context -> {
                                            String url = getString(context, "url");
                                            Minecraft.getInstance().execute(() -> SignPictureScreen.openWith(url));
                                            context.getSource().sendSuccess(() -> Component.translatable("signpic.chat.image.open", url), false);
                                            return 1;
                                        }))))
                .then(Commands.literal("reload")
                        .executes(context -> {
                            SignPictureClient.IMAGE_CACHE.clearAll();
                            context.getSource().sendSuccess(() -> Component.translatable("signpic.chat.reload"), false);
                            return 1;
                        })));
    }
}
