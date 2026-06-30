package net.teamfruit.signpic.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.teamfruit.signpic.entry.ContentId;
import net.teamfruit.signpic.entry.EntryId;
import net.teamfruit.signpic.mode.CurrentMode;

import java.awt.Desktop;
import java.net.URI;

public final class SignPictureScreen extends Screen {
    private EditBox urlBox;
    private EditBox widthBox;
    private EditBox heightBox;
    private EditBox offsetXBox;
    private EditBox offsetYBox;
    private EditBox offsetZBox;
    private EditBox rotationBox;
    private EditBox metaBox;
    private EditBox outputBox;
    private Button placeButton;
    private Component notice = Component.empty();
    private int noticeColor = 0xffffff;
    private final String initialUrl;

    public SignPictureScreen(String initialUrl) {
        super(Component.translatable("signpic.gui.title"));
        this.initialUrl = initialUrl == null ? "" : initialUrl;
    }

    public static void openWith(String url) {
        Minecraft.getInstance().setScreenAndShow(new SignPictureScreen(url));
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(520, this.width - 40);
        int x = (this.width - panelWidth) / 2;
        int y = 38;
        int fieldWidth = panelWidth - 122;
        this.urlBox = inputBox(x, y, fieldWidth, "signpic.gui.url");
        this.urlBox.setValue(initialUrl);
        this.widthBox = inputBox(x, y + 32, (fieldWidth - 8) / 2, "signpic.gui.width");
        this.heightBox = inputBox(x + (fieldWidth + 8) / 2, y + 32, (fieldWidth - 8) / 2, "signpic.gui.height");
        int thirds = (fieldWidth - 16) / 3;
        this.offsetXBox = inputBox(x, y + 64, thirds, "signpic.gui.offset_x");
        this.offsetYBox = inputBox(x + thirds + 8, y + 64, thirds, "signpic.gui.offset_y");
        this.offsetZBox = inputBox(x + (thirds + 8) * 2, y + 64, thirds, "signpic.gui.offset_z");
        this.rotationBox = inputBox(x, y + 96, fieldWidth, "signpic.gui.rotation");
        this.metaBox = inputBox(x, y + 128, fieldWidth, "signpic.gui.meta");
        this.outputBox = box(x, y + 160, fieldWidth, "signpic.gui.output");
        this.outputBox.setEditable(false);
        this.addRenderableWidget(urlBox);
        this.addRenderableWidget(widthBox);
        this.addRenderableWidget(heightBox);
        this.addRenderableWidget(offsetXBox);
        this.addRenderableWidget(offsetYBox);
        this.addRenderableWidget(offsetZBox);
        this.addRenderableWidget(rotationBox);
        this.addRenderableWidget(metaBox);
        this.addRenderableWidget(outputBox);
        int buttonX = x + fieldWidth + 10;
        this.addRenderableWidget(Button.builder(Component.translatable("signpic.gui.editor.see"), button -> CurrentMode.INSTANCE.toggleState(CurrentMode.State.SEE))
                .bounds(buttonX, y, 112, 20)
                .build());
        this.addRenderableWidget(Button.builder(Component.translatable("signpic.gui.editor.preview"), button -> {
                    CurrentMode.INSTANCE.toggleState(CurrentMode.State.PREVIEW);
                    if (CurrentMode.INSTANCE.isState(CurrentMode.State.PREVIEW)) {
                        CurrentMode.INSTANCE.setMode(CurrentMode.Mode.SETPREVIEW);
                        onClose();
                    } else if (CurrentMode.INSTANCE.isMode(CurrentMode.Mode.SETPREVIEW)) {
                        CurrentMode.INSTANCE.clearMode();
                    }
                }).bounds(buttonX, y + 24, 112, 20)
                .build());
        this.addRenderableWidget(Button.builder(Component.translatable("signpic.gui.editor.continue"), button -> CurrentMode.INSTANCE.toggleState(CurrentMode.State.CONTINUE))
                .bounds(buttonX, y + 48, 112, 20)
                .build());
        this.addRenderableWidget(Button.builder(Component.translatable("signpic.gui.editor.option"), button -> {
                    CurrentMode.INSTANCE.setMode(CurrentMode.Mode.OPTION);
                    CurrentMode.INSTANCE.setState(CurrentMode.State.SEE, true);
                    onClose();
                }).bounds(buttonX, y + 72, 112, 20)
                .build());
        this.placeButton = Button.builder(Component.translatable("signpic.gui.editor.place"), button -> {
                    updateOutput();
                    EntryId entry = EntryId.from(outputBox.getValue());
                    if (!entry.isValid() || !entry.isPlaceable()) {
                        CurrentMode.INSTANCE.clearMode();
                        CurrentMode.INSTANCE.setEntryId(EntryId.BLANK);
                        CurrentMode.INSTANCE.setState(CurrentMode.State.PREVIEW, false);
                        updateNotice(entry);
                        return;
                    }
                    CurrentMode.INSTANCE.setEntryId(entry);
                    CurrentMode.INSTANCE.setMode(CurrentMode.Mode.PLACE);
                    CurrentMode.INSTANCE.setState(CurrentMode.State.PREVIEW, true);
                    onClose();
                }).bounds(buttonX, y + 96, 112, 20).build();
        this.addRenderableWidget(this.placeButton);
        this.addRenderableWidget(Button.builder(Component.translatable("signpic.gui.copy"), button -> copyOutput())
                .bounds(buttonX, y + 128, 112, 20)
                .build());
        this.addRenderableWidget(Button.builder(Component.translatable("signpic.gui.editor.openurl"), button -> openUrl())
                .bounds(buttonX, y + 152, 112, 20)
                .build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(buttonX, y + 176, 112, 20)
                .build());
        updateOutput();
    }

    private EditBox inputBox(int x, int y, int width, String hint) {
        EditBox box = box(x, y, width, hint);
        box.setResponder(value -> updateOutput());
        return box;
    }

    private EditBox box(int x, int y, int width, String hint) {
        EditBox box = new EditBox(this.font, x, y, width, 20, Component.translatable(hint));
        box.setMaxLength(2048);
        box.setHint(Component.translatable(hint));
        return box;
    }

    private void updateOutput() {
        if (outputBox == null || urlBox == null) {
            return;
        }
        String url = urlBox.getValue().trim();
        if (url.isEmpty()) {
            outputBox.setValue("");
            CurrentMode.INSTANCE.setEntryId(EntryId.BLANK);
            updateNotice(EntryId.BLANK);
            return;
        }
        String meta = metaBox == null ? "" : metaBox.getValue().trim();
        String width = widthBox == null ? "" : widthBox.getValue().trim();
        String height = heightBox == null ? "" : heightBox.getValue().trim();
        StringBuilder metaBuilder = new StringBuilder();
        if (!width.isEmpty()) {
            metaBuilder.append(width);
        }
        if (!height.isEmpty()) {
            metaBuilder.append('x').append(height);
        }
        appendOffset(metaBuilder, "R", "L", offsetXBox);
        appendOffset(metaBuilder, "U", "D", offsetYBox);
        appendOffset(metaBuilder, "F", "B", offsetZBox);
        if (rotationBox != null) {
            metaBuilder.append(rotationBox.getValue().trim());
        }
        metaBuilder.append(meta);
        String encodedUrl = ContentId.from(url).id();
        String output = "#" + encodedUrl + "{" + metaBuilder + "}";
        outputBox.setValue(output);
        EntryId entry = EntryId.from(output);
        CurrentMode.INSTANCE.setEntryId(entry);
        updateNotice(entry);
    }

    private void updateNotice(EntryId entry) {
        if (!entry.isValid()) {
            notice = Component.translatable("signpic.gui.notice.empty_url");
            noticeColor = 0xff5555;
        } else if (!entry.isPlaceable()) {
            notice = Component.translatable("signpic.gui.notice.too_long", entry.raw().length());
            noticeColor = 0xffaa00;
        } else {
            notice = Component.empty();
            noticeColor = 0xffffff;
        }
        if (placeButton != null) {
            placeButton.active = entry.isValid() && entry.isPlaceable();
        }
    }

    private void copyOutput() {
        updateOutput();
        Minecraft.getInstance().keyboardHandler.setClipboard(outputBox.getValue());
    }

    private void openUrl() {
        String url = urlBox == null ? "" : urlBox.getValue().trim();
        if (url.isEmpty()) {
            return;
        }
        try {
            Desktop.getDesktop().browse(new URI(ContentId.from(url).uri()));
        } catch (Exception ignored) {
        }
    }

    private static void appendOffset(StringBuilder builder, String positiveKey, String negativeKey, EditBox box) {
        if (box == null) {
            return;
        }
        String value = box.getValue().trim();
        if (value.isEmpty()) {
            return;
        }
        try {
            float number = Float.parseFloat(value);
            if (number > 0.0f) {
                builder.append(positiveKey).append(trim(number));
            } else if (number < 0.0f) {
                builder.append(negativeKey).append(trim(-number));
            }
        } catch (NumberFormatException ignored) {
            builder.append(value);
        }
    }

    private static String trim(float value) {
        if (value == (long) value) {
            return Long.toString((long) value);
        }
        return Float.toString(value);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(this.font, this.title, this.width / 2, 18, 0xffffff);
        if (CurrentMode.INSTANCE.isMode()) {
            graphics.text(this.font, Component.translatable(CurrentMode.INSTANCE.mode().messageKey), 8, 8, 0xffffff, true);
        }
        if (!notice.getString().isEmpty()) {
            graphics.centeredText(this.font, notice, this.width / 2, this.height - 32, noticeColor);
        }
    }
}
