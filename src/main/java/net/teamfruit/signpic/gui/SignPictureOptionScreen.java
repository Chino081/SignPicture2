package net.teamfruit.signpic.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.teamfruit.signpic.SignPictureClient;
import net.teamfruit.signpic.entry.ContentId;
import net.teamfruit.signpic.entry.EntryId;
import net.teamfruit.signpic.mode.CurrentMode;

import java.awt.Desktop;
import java.net.URI;

public final class SignPictureOptionScreen extends Screen {
    private final EntryId entry;

    public SignPictureOptionScreen(EntryId entry) {
        super(Component.translatable("signpic.gui.settings.sign"));
        this.entry = entry == null ? EntryId.BLANK : entry;
    }

    @Override
    protected void init() {
        int width = 220;
        int x = (this.width - width) / 2;
        int y = Math.max(36, (this.height - 170) / 2);
        addRenderableWidget(Button.builder(Component.translatable("signpic.gui.settings.sign.load"), button -> {
            CurrentMode.INSTANCE.setEntryId(entry);
            Minecraft.getInstance().setScreenAndShow(new SignPictureScreen(entry.contentId() == null ? "" : entry.contentId().uri()));
        }).bounds(x, y, width, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("signpic.gui.settings.sign.load.content"), button -> {
            EntryId old = CurrentMode.INSTANCE.entryId();
            String meta = old.metaSourceOrEmpty();
            ContentId id = entry.contentId();
            if (id != null) {
                CurrentMode.INSTANCE.setEntryId(EntryId.from("#" + id.id() + "{" + meta + "}"));
            }
            onClose();
        }).bounds(x, y + 24, width, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("signpic.gui.settings.sign.load.meta"), button -> {
            EntryId old = CurrentMode.INSTANCE.entryId();
            ContentId id = old.contentId();
            if (id != null) {
                CurrentMode.INSTANCE.setEntryId(EntryId.from("#" + id.id() + "{" + entry.metaSourceOrEmpty() + "}"));
            }
            onClose();
        }).bounds(x, y + 48, width, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("signpic.gui.settings.sign.openurl"), button -> openUrl())
                .bounds(x, y + 72, width, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("signpic.gui.settings.sign.reload"), button -> {
            ContentId id = entry.contentId();
            if (id != null) {
                SignPictureClient.IMAGE_CACHE.clear(id);
            }
            onClose();
        }).bounds(x, y + 96, width, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("signpic.gui.settings.sign.redownload"), button -> {
            ContentId id = entry.contentId();
            if (id != null) {
                SignPictureClient.IMAGE_CACHE.redownload(id);
            }
            onClose();
        }).bounds(x, y + 120, width, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(x, y + 144, width, 20).build());
    }

    private void openUrl() {
        ContentId contentId = entry.contentId();
        if (contentId == null) {
            return;
        }
        try {
            Desktop.getDesktop().browse(new URI(contentId.uri()));
        } catch (Exception ignored) {
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(this.font, this.title, this.width / 2, 18, 0xffffff);
        graphics.centeredText(this.font, entry.raw(), this.width / 2, 30, 0xa0a0a0);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
