package net.teamfruit.signpic.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.teamfruit.signpic.SignPictureClient;
import net.teamfruit.signpic.attr.SignPictureMeta;
import net.teamfruit.signpic.entry.ContentId;
import net.teamfruit.signpic.entry.EntryId;
import net.teamfruit.signpic.image.SignPictureImage;
import net.teamfruit.signpic.mode.CurrentMode;

import java.awt.Desktop;
import java.net.URI;

public final class SignPictureScreen extends Screen {
    private static final Identifier LOGO = Identifier.fromNamespaceAndPath(SignPictureClient.MOD_ID, "textures/logo.png");
    private static final int MAX_SIGN_TEXT = 60;

    private EditBox urlBox;
    private EditBox widthBox;
    private EditBox heightBox;
    private EditBox offsetXBox;
    private EditBox offsetYBox;
    private EditBox offsetZBox;
    private Button placeButton;
    private Component notice = Component.empty();
    private int noticeColor = 0xffffffff;
    private String rotationMeta = "";
    private final String initialUrl;
    private final EntryId initialEntry;
    private int leftWidth;
    private int rightWidth;
    private EditorLayout layout;
    private boolean loadingInitialValues;

    public SignPictureScreen(String initialUrl) {
        this(initialUrl, EntryId.BLANK);
    }

    public SignPictureScreen(EntryId initialEntry) {
        this("", initialEntry);
    }

    private SignPictureScreen(String initialUrl, EntryId initialEntry) {
        super(Component.translatable("signpic.gui.title"));
        this.initialUrl = initialUrl == null ? "" : initialUrl;
        this.initialEntry = initialEntry == null ? EntryId.BLANK : initialEntry;
    }

    public static void openWith(String url) {
        Minecraft.getInstance().setScreenAndShow(new SignPictureScreen(url));
    }

    @Override
    protected void init() {
        this.layout = createLayout();
        this.leftWidth = this.layout.leftWidth();
        this.rightWidth = this.layout.rightWidth();
        InitialValues initialValues = InitialValues.from(this.initialUrl, this.initialEntry);

        this.loadingInitialValues = true;
        addLeftControls(this.layout);
        this.widthBox.setValue(initialValues.width());
        this.heightBox.setValue(initialValues.height());
        this.offsetXBox.setValue(initialValues.offsetX());
        this.offsetYBox.setValue(initialValues.offsetY());
        this.offsetZBox.setValue(initialValues.offsetZ());
        this.rotationMeta = initialValues.rotationMeta();

        this.urlBox = new EditBox(this.font, this.layout.margin(), this.layout.urlY(), this.layout.urlWidth(), 20, Component.translatable("signpic.gui.url"));
        this.urlBox.setMaxLength(2048);
        this.urlBox.setHint(Component.translatable("signpic.gui.placeholder.url"));
        this.urlBox.setResponder(value -> updateOutput());
        this.urlBox.setValue(initialValues.url());
        this.addRenderableWidget(this.urlBox);
        this.loadingInitialValues = false;

        addRightButton(this.layout.rightX(), this.layout.rightY(0), this.layout.rightButtonWidth(), this.layout.buttonHeight(), Component.translatable("signpic.gui.editor.see"), button -> CurrentMode.INSTANCE.toggleState(CurrentMode.State.SEE));
        addRightButton(this.layout.rightX(), this.layout.rightY(1), this.layout.rightButtonWidth(), this.layout.buttonHeight(), Component.translatable("signpic.gui.editor.preview"), button -> togglePreview());
        addRightButton(this.layout.rightX(), this.layout.rightY(2), this.layout.rightButtonWidth(), this.layout.buttonHeight(), Component.translatable("signpic.gui.editor.upload"), button -> {
            notice = Component.translatable("signpic.gui.notice.upload_unavailable");
            noticeColor = 0xffffaa00;
        });
        addRightButton(this.layout.rightX(), this.layout.rightY(3), this.layout.rightButtonWidth(), this.layout.buttonHeight(), Component.translatable("signpic.gui.editor.openurl"), button -> openUrl());
        addRightButton(this.layout.rightX(), this.layout.rightY(4), this.layout.rightButtonWidth(), this.layout.buttonHeight(), Component.translatable("signpic.gui.editor.paste"), button -> pasteUrl());
        addRightButton(this.layout.rightX(), this.layout.rightY(5), this.layout.rightButtonWidth(), this.layout.buttonHeight(), Component.translatable("signpic.gui.editor.continue"), button -> CurrentMode.INSTANCE.toggleState(CurrentMode.State.CONTINUE));
        addRightButton(this.layout.rightX(), this.layout.rightY(6), this.layout.rightButtonWidth(), this.layout.buttonHeight(), Component.translatable("signpic.gui.editor.option"), button -> {
            CurrentMode.INSTANCE.setMode(CurrentMode.Mode.OPTION);
            CurrentMode.INSTANCE.setState(CurrentMode.State.SEE, true);
            onClose();
        });
        this.placeButton = addRightButton(this.layout.rightX(), this.layout.rightY(7), this.layout.rightButtonWidth(), this.layout.buttonHeight(), Component.translatable("signpic.gui.editor.place"), button -> place());

        updateOutput();
    }

    private void addLeftControls(EditorLayout layout) {
        int fieldX = layout.controlX() + layout.step() + 4;

        this.widthBox = inputBox(fieldX, layout.sizeWidthY(), layout.fieldWidth(), "signpic.gui.size.aspect");
        this.heightBox = inputBox(fieldX, layout.sizeHeightY(), layout.fieldWidth(), "signpic.gui.size.aspect");
        this.offsetXBox = inputBox(fieldX, layout.offsetXRowY(), layout.fieldWidth(), "signpic.gui.offset_x");
        this.offsetYBox = inputBox(fieldX, layout.offsetYRowY(), layout.fieldWidth(), "signpic.gui.offset_y");
        this.offsetZBox = inputBox(fieldX, layout.offsetZRowY(), layout.fieldWidth(), "signpic.gui.offset_z");

        setDefaultOffset(this.offsetXBox);
        setDefaultOffset(this.offsetYBox);
        setDefaultOffset(this.offsetZBox);

        this.addRenderableWidget(this.widthBox);
        this.addRenderableWidget(this.heightBox);
        this.addRenderableWidget(this.offsetXBox);
        this.addRenderableWidget(this.offsetYBox);
        this.addRenderableWidget(this.offsetZBox);

        int rightStepX = fieldX + layout.fieldWidth() + 4;
        smallButton("-", layout.controlX(), layout.sizeWidthY(), layout.step(), layout.rowHeight(), () -> stepPositiveSize(this.widthBox, -0.5f));
        smallButton("+", rightStepX, layout.sizeWidthY(), layout.step(), layout.rowHeight(), () -> stepPositiveSize(this.widthBox, 0.5f));
        smallButton("-", layout.controlX(), layout.sizeHeightY(), layout.step(), layout.rowHeight(), () -> stepPositiveSize(this.heightBox, -0.5f));
        smallButton("+", rightStepX, layout.sizeHeightY(), layout.step(), layout.rowHeight(), () -> stepPositiveSize(this.heightBox, 0.5f));

        smallButton("<-", layout.controlX(), layout.offsetXRowY(), layout.step(), layout.rowHeight(), () -> stepNumber(this.offsetXBox, -0.5f));
        smallButton("->", rightStepX, layout.offsetXRowY(), layout.step(), layout.rowHeight(), () -> stepNumber(this.offsetXBox, 0.5f));
        smallButton("v", layout.controlX(), layout.offsetYRowY(), layout.step(), layout.rowHeight(), () -> stepNumber(this.offsetYBox, -0.5f));
        smallButton("^", rightStepX, layout.offsetYRowY(), layout.step(), layout.rowHeight(), () -> stepNumber(this.offsetYBox, 0.5f));
        smallButton("/", layout.controlX(), layout.offsetZRowY(), layout.step(), layout.rowHeight(), () -> stepNumber(this.offsetZBox, -0.5f));
        smallButton("\\", rightStepX, layout.offsetZRowY(), layout.step(), layout.rowHeight(), () -> stepNumber(this.offsetZBox, 0.5f));

        smallButton("+", layout.rotationX(), layout.rotationY(), layout.rotationButtonWidth(), layout.rowHeight(), () -> setRotation("Z1"));
        smallButton("-", layout.rotationX() + layout.rotationButtonWidth() + 8, layout.rotationY(), layout.rotationButtonWidth(), layout.rowHeight(), () -> setRotation(""));
    }

    private EditBox inputBox(int x, int y, int width, String hint) {
        EditBox box = new EditBox(this.font, x, y, width, 24, Component.translatable(hint));
        box.setMaxLength(2048);
        box.setHint(Component.translatable(hint));
        box.setResponder(value -> updateOutput());
        return box;
    }

    private Button addRightButton(int x, int y, int width, int height, Component text, Button.OnPress press) {
        Button button = Button.builder(text, press).bounds(x, y, width, height).build();
        this.addRenderableWidget(button);
        return button;
    }

    private void smallButton(String text, int x, int y, int width, int height, Runnable runnable) {
        this.addRenderableWidget(Button.builder(Component.literal(text), button -> runnable.run()).bounds(x, y, width, height).build());
    }

    private void setDefaultOffset(EditBox box) {
        box.setValue("0");
    }

    private void stepPositiveSize(EditBox box, float delta) {
        float value = box.getValue().isBlank() ? 1.0f : parseFloat(box.getValue(), 1.0f);
        value = Math.max(0.5f, value + delta);
        box.setValue(trim(value));
    }

    private void stepNumber(EditBox box, float delta) {
        float value = parseFloat(box.getValue(), 0.0f) + delta;
        box.setValue(trim(value));
    }

    private void setRotation(String meta) {
        this.rotationMeta = meta;
        updateOutput();
    }

    private void togglePreview() {
        CurrentMode.INSTANCE.toggleState(CurrentMode.State.PREVIEW);
        if (CurrentMode.INSTANCE.isState(CurrentMode.State.PREVIEW)) {
            CurrentMode.INSTANCE.setMode(CurrentMode.Mode.SETPREVIEW);
            onClose();
        } else {
            if (CurrentMode.INSTANCE.isMode(CurrentMode.Mode.SETPREVIEW)) {
                CurrentMode.INSTANCE.clearMode();
            }
            CurrentMode.INSTANCE.clearPreview();
        }
    }

    private void pasteUrl() {
        this.urlBox.setValue(Minecraft.getInstance().keyboardHandler.getClipboard());
        updateOutput();
    }

    private void place() {
        updateOutput();
        EntryId entry = currentEntry();
        if (!entry.isValid() || !entry.isPlaceable()) {
            CurrentMode.INSTANCE.clearMode();
            CurrentMode.INSTANCE.setEntryId(EntryId.BLANK);
            CurrentMode.INSTANCE.setState(CurrentMode.State.PREVIEW, false);
            CurrentMode.INSTANCE.clearPreview();
            updateNotice(entry);
            return;
        }
        CurrentMode.INSTANCE.setEntryId(entry);
        CurrentMode.INSTANCE.setMode(CurrentMode.Mode.PLACE);
        CurrentMode.INSTANCE.setState(CurrentMode.State.PREVIEW, true);
        onClose();
    }

    private EntryId currentEntry() {
        String output = composeOutput();
        return output.isEmpty() ? EntryId.BLANK : EntryId.from(output);
    }

    private void updateOutput() {
        if (this.loadingInitialValues) {
            return;
        }
        EntryId entry = currentEntry();
        CurrentMode.INSTANCE.setEntryId(entry);
        updateNotice(entry);
    }

    private String composeOutput() {
        if (this.urlBox == null) {
            return "";
        }
        String url = this.urlBox.getValue().trim();
        if (url.isEmpty()) {
            return "";
        }
        StringBuilder metaBuilder = new StringBuilder();
        String width = this.widthBox == null ? "" : this.widthBox.getValue().trim();
        String height = this.heightBox == null ? "" : this.heightBox.getValue().trim();
        if (!width.isEmpty()) {
            metaBuilder.append(width);
        }
        if (!height.isEmpty()) {
            metaBuilder.append('x').append(height);
        }
        appendOffset(metaBuilder, "R", "L", this.offsetXBox);
        appendOffset(metaBuilder, "U", "D", this.offsetYBox);
        appendOffset(metaBuilder, "F", "B", this.offsetZBox);
        metaBuilder.append(this.rotationMeta);
        return "#" + ContentId.from(url).id() + "{" + metaBuilder + "}";
    }

    private void updateNotice(EntryId entry) {
        if (!entry.isValid()) {
            notice = Component.translatable("signpic.gui.notice.empty_url");
            noticeColor = 0xffff5555;
        } else if (!entry.isPlaceable()) {
            notice = Component.translatable("signpic.gui.notice.too_long", entry.raw().length());
            noticeColor = 0xffffaa00;
        } else {
            notice = Component.literal(composeOutput());
            noticeColor = 0xffa0a0a0;
        }
        if (placeButton != null) {
            placeButton.active = entry.isValid() && entry.isPlaceable();
        }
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

    private static float parseFloat(String raw, float fallback) {
        try {
            return Float.parseFloat(raw);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static String trim(float value) {
        if (value == (long) value) {
            return Long.toString((long) value);
        }
        return Float.toString(value);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        drawOldMainLayout(graphics);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        drawLabels(graphics);
    }

    private void drawOldMainLayout(GuiGraphicsExtractor graphics) {
        EditorLayout layout = currentLayout();
        int previewX = layout.previewX();
        int previewY = layout.previewY();
        int previewW = layout.previewW();
        int previewH = layout.previewH();

        graphics.fill(previewX, previewY, previewX + previewW, previewY + previewH, 0xffcfcfcf);
        graphics.outline(previewX, previewY, previewW, previewH, 0xff000000);
        graphics.outline(previewX + 1, previewY + 1, previewW - 2, previewH - 2, 0xff000000);

        drawPreviewContent(graphics, previewX, previewY, previewW, previewH);

        if (!notice.getString().isEmpty()) {
            int noticeY = Math.max(previewY + previewH - 22, this.height - 53);
            graphics.centeredText(this.font, notice, previewX + previewW / 2, noticeY, noticeColor);
        }
    }

    private void drawLabels(GuiGraphicsExtractor graphics) {
        EditorLayout layout = currentLayout();
        int labelColor = 0xffffffff;
        graphics.centeredText(this.font, Component.literal("Size"), layout.leftWidth() / 2, layout.sizeTitleY(), labelColor);
        graphics.text(this.font, "W", layout.labelX(), layout.sizeWidthY() + 6, labelColor, true);
        graphics.text(this.font, "H", layout.labelX(), layout.sizeHeightY() + 6, labelColor, true);
        graphics.centeredText(this.font, Component.literal("Offset"), layout.leftWidth() / 2, layout.offsetTitleY(), labelColor);
        graphics.text(this.font, "X", layout.labelX(), layout.offsetXRowY() + 6, labelColor, true);
        graphics.text(this.font, "Y", layout.labelX(), layout.offsetYRowY() + 6, labelColor, true);
        graphics.text(this.font, "Z", layout.labelX(), layout.offsetZRowY() + 6, labelColor, true);
        graphics.centeredText(this.font, Component.literal("Rotation"), layout.leftWidth() / 2, layout.rotationTitleY(), labelColor);
    }

    private void drawPreviewContent(GuiGraphicsExtractor graphics, int previewX, int previewY, int previewW, int previewH) {
        int innerX = previewX + 42;
        int innerY = previewY + 42;
        int innerW = Math.max(16, previewW - 84);
        int innerH = Math.max(16, previewH - 84);
        EntryId entry = currentEntry();
        ContentId contentId = entry.contentId();
        if (entry.isValid() && contentId != null) {
            SignPictureImage image = SignPictureClient.IMAGE_CACHE.get(contentId);
            Identifier texture = image.textureId();
            if (image.status() == SignPictureImage.Status.AVAILABLE && texture != null) {
                SignPictureMeta.Size size = entry.meta().resolveSize(image.width(), image.height());
                float aspect = Math.abs(size.width() / Math.max(0.0001f, size.height()));
                if (!Float.isFinite(aspect) || aspect <= 0.0f) {
                    aspect = image.width() / (float) Math.max(1, image.height());
                }
                int drawW = innerW;
                int drawH = Math.max(1, Math.round(drawW / aspect));
                if (drawH > innerH) {
                    drawH = innerH;
                    drawW = Math.max(1, Math.round(drawH * aspect));
                }
                int drawX = innerX + (innerW - drawW) / 2;
                int drawY = innerY + (innerH - drawH) / 2;
                graphics.blit(RenderPipelines.GUI_TEXTURED, texture, drawX, drawY, 0.0f, 0.0f, drawW, drawH, image.width(), image.height());
                if (CurrentMode.INSTANCE.isState(CurrentMode.State.SEE)) {
                    drawSeeOverlay(graphics, drawX, drawY, drawW, drawH);
                }
                return;
            }
            drawDefaultLogo(graphics, previewX, previewY, previewW, previewH);
            Component status = Component.literal(image.status().name() + (image.message().isEmpty() ? "" : ": " + image.message()));
            graphics.centeredText(this.font, status, previewX + previewW / 2, Math.min(previewY + previewH - 18, previewY + previewH / 2 + 98), 0xffff5555);
            if (CurrentMode.INSTANCE.isState(CurrentMode.State.SEE)) {
                drawSeeOverlay(graphics, innerX, innerY, innerW, innerH);
            }
            return;
        }
        drawDefaultLogo(graphics, previewX, previewY, previewW, previewH);
        if (CurrentMode.INSTANCE.isState(CurrentMode.State.SEE)) {
            drawSeeOverlay(graphics, innerX, innerY, innerW, innerH);
        }
    }

    private void drawDefaultLogo(GuiGraphicsExtractor graphics, int previewX, int previewY, int previewW, int previewH) {
        int logoSize = Math.min(Math.min(previewW - 42, previewH - 42), 400);
        int logoX = previewX + (previewW - logoSize) / 2;
        int logoY = previewY + (previewH - logoSize) / 2;
        if (logoSize > 16) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, LOGO, logoX, logoY, 0.0f, 0.0f, logoSize, logoSize, 400, 400);
        }
    }

    private void drawSeeOverlay(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        int color = 0x99555555;
        graphics.outline(x, y, width, height, color);
        graphics.fill(x + width / 2 - 1, y, x + width / 2 + 1, y + height, color);
        graphics.fill(x, y + height / 2 - 1, x + width, y + height / 2 + 1, color);
    }

    private EditorLayout currentLayout() {
        return this.layout == null ? createLayout() : this.layout;
    }

    private EditorLayout createLayout() {
        boolean compact = this.width < 700 || this.height < 360;
        int margin = compact ? 8 : 20;
        int gap = compact ? 8 : 20;
        int buttonHeight = 20;
        int rowHeight = compact ? 20 : 26;
        int step = compact ? 24 : 26;
        int rightWidth = compact
                ? Math.max(104, Math.min(142, this.width * 28 / 100))
                : Math.max(142, Math.min(300, this.width * 16 / 100));
        int previewMin = compact ? 72 : 120;
        int desiredLeftWidth = compact
                ? Math.max(154, Math.min(220, this.width * 40 / 100))
                : Math.max(245, Math.min(500, this.width * 27 / 100));
        int maxLeftWidth = Math.max(132, this.width - margin - rightWidth - previewMin - gap * 2);
        int leftWidth = Math.min(desiredLeftWidth, maxLeftWidth);
        int previewX = leftWidth + gap;
        int previewY = compact ? 8 : 20;
        int urlY = Math.max(previewY + 96, compact ? this.height - 24 : this.height - 31);
        int previewW = Math.max(previewMin, this.width - previewX - rightWidth - margin - gap);
        int previewH = Math.max(80, urlY - previewY - 8);
        int rightX = this.width - rightWidth - margin;
        int rightButtonWidth = rightWidth;
        int controlX = margin + (compact ? 34 : 60);
        int labelX = margin + (compact ? 5 : 16);
        int fieldWidth = Math.max(48, leftWidth - controlX - step * 2 - 8);
        int sizeTitleY = compact ? 6 : 18;
        int sizeWidthY = compact ? 28 : 47;
        int sizeHeightY = compact ? 56 : 82;
        int offsetTitleY = compact ? 85 : 126;
        int offsetXRowY = compact ? 106 : 153;
        int offsetYRowY = compact ? 134 : 188;
        int offsetZRowY = compact ? 162 : 223;
        int rotationTitleY = compact ? 194 : 264;
        int rotationY = compact ? 212 : 273;
        int rotationButtonWidth = compact ? 42 : 54;
        int rotationX = Math.max(controlX + step + 4 + fieldWidth + 4 + step - rotationButtonWidth * 2 - 8, margin + (compact ? 84 : 190));
        int rightTop = compact ? 10 : 22;
        int rightGap = compact ? Math.max(4, Math.min(20, (urlY - rightTop - buttonHeight * 8) / 7)) : 20;
        return new EditorLayout(margin, gap, leftWidth, rightWidth, rightX, rightButtonWidth, buttonHeight,
                controlX, labelX, fieldWidth, step, rowHeight, previewX, previewY, previewW, previewH,
                urlY, this.width - margin * 2, rightTop, rightGap, sizeTitleY, sizeWidthY, sizeHeightY,
                offsetTitleY, offsetXRowY, offsetYRowY, offsetZRowY, rotationTitleY, rotationX, rotationY,
                rotationButtonWidth);
    }

    private record EditorLayout(
            int margin,
            int gap,
            int leftWidth,
            int rightWidth,
            int rightX,
            int rightButtonWidth,
            int buttonHeight,
            int controlX,
            int labelX,
            int fieldWidth,
            int step,
            int rowHeight,
            int previewX,
            int previewY,
            int previewW,
            int previewH,
            int urlY,
            int urlWidth,
            int rightTop,
            int rightGap,
            int sizeTitleY,
            int sizeWidthY,
            int sizeHeightY,
            int offsetTitleY,
            int offsetXRowY,
            int offsetYRowY,
            int offsetZRowY,
            int rotationTitleY,
            int rotationX,
            int rotationY,
            int rotationButtonWidth
    ) {
        private int rightY(int index) {
            return this.rightTop + index * (this.buttonHeight + this.rightGap);
        }
    }

    private record InitialValues(String url, String width, String height, String offsetX, String offsetY, String offsetZ, String rotationMeta) {
        static InitialValues from(String explicitUrl, EntryId explicitEntry) {
            EntryId remembered = explicitEntry != null && explicitEntry.isValid() ? explicitEntry : CurrentMode.INSTANCE.entryId();
            ContentId rememberedContent = remembered.contentId();
            String url = explicitUrl == null || explicitUrl.isBlank()
                    ? rememberedContent == null ? "" : rememberedContent.uri()
                    : explicitUrl.trim();
            SignPictureMeta meta = remembered.meta();
            String width = meta.widthDefined ? trim(meta.width) : "";
            String height = meta.heightDefined ? trim(meta.height) : "";
            String offsetX = trim(meta.offsetX);
            String offsetY = trim(meta.offsetY);
            String offsetZ = trim(meta.offsetZ);
            return new InitialValues(url, width, height, offsetX, offsetY, offsetZ, extractRotationMeta(remembered.metaSourceOrEmpty()));
        }

        private static String extractRotationMeta(String source) {
            if (source == null || source.isBlank()) {
                return "";
            }
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < source.length(); i++) {
                char key = source.charAt(i);
                if (!isRotationKey(key)) {
                    continue;
                }
                int valueStart = i + 1;
                int valueEnd = valueStart;
                while (valueEnd < source.length() && isNumberChar(source.charAt(valueEnd))) {
                    valueEnd++;
                }
                builder.append(key).append(source, valueStart, valueEnd);
            }
            return builder.toString();
        }

        private static boolean isRotationKey(char key) {
            return key == 'X' || key == 'Y' || key == 'Z' || key == 'A' || key == 'I' || key == 'J' || key == 'K';
        }

        private static boolean isNumberChar(char ch) {
            return ch == '-' || ch == '+' || ch == '.' || ch == 'E' || ch == 'e' || Character.isDigit(ch);
        }
    }
}
