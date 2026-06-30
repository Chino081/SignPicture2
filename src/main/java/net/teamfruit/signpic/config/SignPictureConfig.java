package net.teamfruit.signpic.config;

import fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.teamfruit.signpic.SignPictureClient;

public final class SignPictureConfig {
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.ConfigValue<String> SIGNPIC_DIR;
    private static final ModConfigSpec.BooleanValue SIGN_TOOLTIP;
    private static final ModConfigSpec.IntValue IMAGE_WIDTH_LIMIT;
    private static final ModConfigSpec.IntValue IMAGE_HEIGHT_LIMIT;
    private static final ModConfigSpec.BooleanValue IMAGE_RESIZE_FAST;
    private static final ModConfigSpec.BooleanValue IMAGE_ANIMATION_GIF;
    private static final ModConfigSpec.IntValue ENTRY_GC_TICK;
    private static final ModConfigSpec.IntValue HTTP_THREADS;
    private static final ModConfigSpec.IntValue HTTP_DOWNLOAD_TIMEOUT;
    private static final ModConfigSpec.IntValue CONTENT_LOAD_THREADS;
    private static final ModConfigSpec.IntValue CONTENT_MAX_BYTE;
    private static final ModConfigSpec.IntValue CONTENT_GC_TICK;
    private static final ModConfigSpec.IntValue CONTENT_LOAD_TICK;
    private static final ModConfigSpec.IntValue CONTENT_SYNC_TICK;
    private static final ModConfigSpec.IntValue CONTENT_MAX_RETRY;
    private static final ModConfigSpec.BooleanValue VERSION_NOTICE;
    private static final ModConfigSpec.BooleanValue VERSION_JOIN_BETA;
    private static final ModConfigSpec.BooleanValue VERSION_UPDATE_GUI;
    private static final ModConfigSpec.BooleanValue VERSION_TRY_NEW;
    private static final ModConfigSpec.BooleanValue PAAS_ENABLE;
    private static final ModConfigSpec.IntValue PAAS_MIN_EDIT_TIME;
    private static final ModConfigSpec.IntValue PAAS_MIN_LINE_TIME;
    private static final ModConfigSpec.IntValue PAAS_MIN_CHAR_TIME;
    private static final ModConfigSpec.BooleanValue RENDER_OVERLAY_PANEL;
    private static final ModConfigSpec.BooleanValue RENDER_GUI_OVERLAY;
    private static final ModConfigSpec.BooleanValue RENDER_USE_MIPMAP;
    private static final ModConfigSpec.BooleanValue RENDER_MIPMAP_TYPE_NEAREST;
    private static final ModConfigSpec.DoubleValue RENDER_SEE_OPACITY;
    private static final ModConfigSpec.DoubleValue RENDER_PREVIEW_FIXED_OPACITY;
    private static final ModConfigSpec.DoubleValue RENDER_PREVIEW_FLOATED_OPACITY;
    private static final ModConfigSpec.BooleanValue CHATPIC_ENABLE;
    private static final ModConfigSpec.IntValue CHATPIC_LINE;
    private static final ModConfigSpec.IntValue CHATPIC_STACK_TICK;
    private static final ModConfigSpec.ConfigValue<String> API_UPLOADER_TYPE;
    private static final ModConfigSpec.ConfigValue<String> API_UPLOADER_KEY;
    private static final ModConfigSpec.ConfigValue<String> API_SHORTENER_TYPE;
    private static final ModConfigSpec.ConfigValue<String> API_SHORTENER_KEY;
    private static final ModConfigSpec.BooleanValue DEBUG_LOG;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("General");
        SIGNPIC_DIR = builder.comment("Directory for SignPicture cache/meta files. Empty uses .minecraft/signpic.")
                .gameRestart()
                .define("SignpicDir", "");
        SIGN_TOOLTIP = builder.comment("Add tooltip line to vanilla sign items.")
                .define("SignToolTip", false);
        builder.pop();

        builder.push("Image");
        IMAGE_WIDTH_LIMIT = builder.defineInRange("WidthLimit", 512, 0, Integer.MAX_VALUE);
        IMAGE_HEIGHT_LIMIT = builder.defineInRange("HeightLimit", 512, 0, Integer.MAX_VALUE);
        IMAGE_RESIZE_FAST = builder.define("FastResize", false);
        IMAGE_ANIMATION_GIF = builder.gameRestart().define("AnimateGif", true);
        builder.pop();

        builder.push("Entry");
        ENTRY_GC_TICK = builder.comment("Entry(sign text parse cache) garbage collection delay ticks.")
                .defineInRange("GCDelayTick", 15 * 20, 0, Integer.MAX_VALUE);
        builder.pop();

        builder.push("Http");
        HTTP_THREADS = builder.comment("Parallel processing number such as downloading.")
                .gameRestart()
                .defineInRange("HttpThreads", 3, 1, Integer.MAX_VALUE);
        HTTP_DOWNLOAD_TIMEOUT = builder.comment("Milliseconds of max waiting response time. 0 is infinity.")
                .gameRestart()
                .defineInRange("DownloadTimedout", 15000, 0, Integer.MAX_VALUE);
        builder.pop();

        builder.push("Content");
        CONTENT_LOAD_THREADS = builder.comment("Parallel processing number such as image loading.")
                .gameRestart()
                .defineInRange("LoadThreads", 3, 1, Integer.MAX_VALUE);
        CONTENT_MAX_BYTE = builder.comment("Limit of size before downloading. 0 is infinity.")
                .defineInRange("MaxByte", 32 * 1024 * 1024, 0, Integer.MAX_VALUE);
        CONTENT_GC_TICK = builder.comment("Delay ticks of garbage collection.")
                .defineInRange("GCDelayTick", 15 * 20, 0, Integer.MAX_VALUE);
        CONTENT_LOAD_TICK = builder.comment("Ticks of load process starting delay.")
                .defineInRange("LoadStartIntervalTick", 0, 0, Integer.MAX_VALUE);
        CONTENT_SYNC_TICK = builder.comment("Ticks of sync load process interval.")
                .defineInRange("SyncLoadIntervalTick", 0, 0, Integer.MAX_VALUE);
        CONTENT_MAX_RETRY = builder.comment("Limit of retry count. 0 is infinity.")
                .defineInRange("MaxRetry", 3, 0, Integer.MAX_VALUE);
        builder.pop();

        builder.push("Version");
        VERSION_NOTICE = builder.define("Notice", true);
        VERSION_JOIN_BETA = builder.define("JoinBeta", false);
        VERSION_UPDATE_GUI = builder.define("UpdateGui", true);
        VERSION_TRY_NEW = builder.define("TryNew", false);
        builder.pop();

        builder.push("Multiplay");
        builder.push("PreventAntiAutoSign");
        PAAS_ENABLE = builder.comment("Prevent from Anti-AutoSign plugin such as NoCheatPlus.")
                .define("Enable", true);
        builder.push("Time");
        PAAS_MIN_EDIT_TIME = builder.defineInRange("minEditTime", 150, 0, Integer.MAX_VALUE);
        PAAS_MIN_LINE_TIME = builder.defineInRange("minLineTime", 50, 0, Integer.MAX_VALUE);
        PAAS_MIN_CHAR_TIME = builder.defineInRange("minCharTime", 50, 0, Integer.MAX_VALUE);
        builder.pop(3);

        builder.push("Render");
        RENDER_OVERLAY_PANEL = builder.comment("Overlay signpic!online panel.")
                .define("OverlayPanel", true);
        RENDER_GUI_OVERLAY = builder.comment("Overlay on GUI.")
                .define("GuiOverlay", true);
        RENDER_USE_MIPMAP = builder.comment("Use mipmaps when possible.")
                .define("Mipmap", true);
        RENDER_MIPMAP_TYPE_NEAREST = builder.comment("true = nearest, false = linear.")
                .define("MipmapTypeNearest", false);
        builder.push("Opacity");
        RENDER_SEE_OPACITY = builder.defineInRange("ViewSign", 0.5, 0.0, 1.0);
        RENDER_PREVIEW_FIXED_OPACITY = builder.defineInRange("PreviewFixedSign", 0.7, 0.0, 1.0);
        RENDER_PREVIEW_FLOATED_OPACITY = builder.defineInRange("PreviewFloatedSign", 0.49, 0.0, 1.0);
        builder.pop(2);

        builder.push("ChatPicture");
        CHATPIC_ENABLE = builder.comment("Enable ChatPicture extension.")
                .define("Enable", true);
        CHATPIC_LINE = builder.comment("How many lines does image use.")
                .defineInRange("ImageLines", 4, 1, 32);
        CHATPIC_STACK_TICK = builder.comment("Stack chat lines within interval ticks.")
                .defineInRange("StackTicks", 50, 0, Integer.MAX_VALUE);
        builder.pop();

        builder.push("Api");
        builder.push("Upload");
        API_UPLOADER_TYPE = builder.define("Type", "");
        API_UPLOADER_KEY = builder.define("Key", "");
        builder.pop();
        builder.push("Shortener");
        API_SHORTENER_TYPE = builder.define("Type", "");
        API_SHORTENER_KEY = builder.define("Key", "");
        builder.pop(2);

        builder.push("Debug");
        DEBUG_LOG = builder.comment("Output debug log.")
                .define("DebugLog", false);
        builder.pop();

        SPEC = builder.build();
    }

    private SignPictureConfig() {
    }

    public static void register() {
        ConfigRegistry.INSTANCE.register(SignPictureClient.MOD_ID, ModConfig.Type.CLIENT, SPEC, "signpic.toml");
    }

    public static String signpicDir() {
        return SIGNPIC_DIR.get();
    }

    public static boolean signTooltip() {
        return SIGN_TOOLTIP.get();
    }

    public static int imageWidthLimit() {
        return IMAGE_WIDTH_LIMIT.get();
    }

    public static int imageHeightLimit() {
        return IMAGE_HEIGHT_LIMIT.get();
    }

    public static boolean imageResizeFast() {
        return IMAGE_RESIZE_FAST.get();
    }

    public static boolean imageAnimationGif() {
        return IMAGE_ANIMATION_GIF.get();
    }

    public static int contentMaxByte() {
        return CONTENT_MAX_BYTE.get();
    }

    public static int entryGcTick() {
        return ENTRY_GC_TICK.get();
    }

    public static int httpThreads() {
        return HTTP_THREADS.get();
    }

    public static int httpDownloadTimeout() {
        return HTTP_DOWNLOAD_TIMEOUT.get();
    }

    public static int contentLoadThreads() {
        return CONTENT_LOAD_THREADS.get();
    }

    public static int contentGcTick() {
        return CONTENT_GC_TICK.get();
    }

    public static int contentLoadTick() {
        return CONTENT_LOAD_TICK.get();
    }

    public static int contentSyncTick() {
        return CONTENT_SYNC_TICK.get();
    }

    public static int contentMaxRetry() {
        return CONTENT_MAX_RETRY.get();
    }

    public static boolean renderOverlayPanel() {
        return RENDER_OVERLAY_PANEL.get();
    }

    public static boolean renderGuiOverlay() {
        return RENDER_GUI_OVERLAY.get();
    }

    public static boolean renderUseMipmap() {
        return RENDER_USE_MIPMAP.get();
    }

    public static boolean renderMipmapTypeNearest() {
        return RENDER_MIPMAP_TYPE_NEAREST.get();
    }

    public static double renderSeeOpacity() {
        return RENDER_SEE_OPACITY.get();
    }

    public static double renderPreviewFixedOpacity() {
        return RENDER_PREVIEW_FIXED_OPACITY.get();
    }

    public static double renderPreviewFloatedOpacity() {
        return RENDER_PREVIEW_FLOATED_OPACITY.get();
    }

    public static boolean chatpicEnable() {
        return CHATPIC_ENABLE.get();
    }

    public static int chatpicLine() {
        return CHATPIC_LINE.get();
    }

    public static int chatpicStackTick() {
        return CHATPIC_STACK_TICK.get();
    }

    public static boolean versionNotice() {
        return VERSION_NOTICE.get();
    }

    public static boolean versionJoinBeta() {
        return VERSION_JOIN_BETA.get();
    }

    public static boolean versionUpdateGui() {
        return VERSION_UPDATE_GUI.get();
    }

    public static boolean versionTryNew() {
        return VERSION_TRY_NEW.get();
    }

    public static boolean paasEnable() {
        return PAAS_ENABLE.get();
    }

    public static int paasMinEditTime() {
        return PAAS_MIN_EDIT_TIME.get();
    }

    public static int paasMinLineTime() {
        return PAAS_MIN_LINE_TIME.get();
    }

    public static int paasMinCharTime() {
        return PAAS_MIN_CHAR_TIME.get();
    }

    public static String apiUploaderType() {
        return API_UPLOADER_TYPE.get();
    }

    public static String apiUploaderKey() {
        return API_UPLOADER_KEY.get();
    }

    public static String apiShortenerType() {
        return API_SHORTENER_TYPE.get();
    }

    public static String apiShortenerKey() {
        return API_SHORTENER_KEY.get();
    }

    public static boolean debugLog() {
        return DEBUG_LOG.get();
    }
}
