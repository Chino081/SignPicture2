package net.teamfruit.signpic.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.teamfruit.signpic.gui.SignPictureScreen;
import org.lwjgl.glfw.GLFW;

public final class SignPictureKeys {
    private static KeyMapping openGui;

    private SignPictureKeys() {
    }

    public static void register() {
        openGui = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "signpic.key.gui",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_BACKSLASH,
                Category.MISC
        ));
    }

    public static void tick(Minecraft client) {
        while (openGui != null && openGui.consumeClick()) {
            client.setScreenAndShow(new SignPictureScreen(""));
        }
    }
}
