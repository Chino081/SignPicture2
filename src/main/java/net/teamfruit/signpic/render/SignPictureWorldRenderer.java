package net.teamfruit.signpic.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.teamfruit.signpic.SignPictureClient;
import net.teamfruit.signpic.attr.SignPictureMeta;
import net.teamfruit.signpic.client.SignPictureInteractions;
import net.teamfruit.signpic.config.SignPictureConfig;
import net.teamfruit.signpic.entry.ContentId;
import net.teamfruit.signpic.entry.EntryId;
import net.teamfruit.signpic.image.SignPictureImage;
import net.teamfruit.signpic.mode.CurrentMode;
import org.joml.Quaternionf;

public final class SignPictureWorldRenderer {
    private static final int RENDER_RADIUS_CHUNKS = 4;

    private SignPictureWorldRenderer() {
    }

    public static void render(LevelRenderContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            return;
        }
        BlockPos center = minecraft.player.blockPosition();
        int centerChunkX = center.getX() >> 4;
        int centerChunkZ = center.getZ() >> 4;
        for (int chunkX = centerChunkX - RENDER_RADIUS_CHUNKS; chunkX <= centerChunkX + RENDER_RADIUS_CHUNKS; chunkX++) {
            for (int chunkZ = centerChunkZ - RENDER_RADIUS_CHUNKS; chunkZ <= centerChunkZ + RENDER_RADIUS_CHUNKS; chunkZ++) {
                LevelChunk chunk = level.getChunk(chunkX, chunkZ);
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (blockEntity instanceof SignBlockEntity sign) {
                        renderSign(context, level, sign);
                    }
                }
            }
        }
        renderPreview(context, minecraft);
    }

    private static void renderSign(LevelRenderContext context, ClientLevel level, SignBlockEntity sign) {
        EntryId entry = EntryId.fromSignText(sign.getFrontText());
        if (!entry.isValid()) {
            entry = EntryId.fromSignText(sign.getBackText());
        }
        if (!entry.isValid()) {
            return;
        }
        ContentId contentId = entry.contentId();
        if (contentId == null) {
            return;
        }
        SignPictureImage image = SignPictureClient.IMAGE_CACHE.get(contentId);
        Identifier texture = image.textureId();
        if (image.status() != SignPictureImage.Status.AVAILABLE || texture == null) {
            return;
        }
        BlockPos pos = sign.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SignBlock)) {
            return;
        }
        submitImage(context, pos, stack -> applySignTransform(stack, state), entry, image, texture, 1.0f);
    }

    private static void renderPreview(LevelRenderContext context, Minecraft minecraft) {
        CurrentMode mode = CurrentMode.INSTANCE;
        if (!mode.isState(CurrentMode.State.PREVIEW)) {
            return;
        }
        EntryId entry = mode.entryId();
        ContentId contentId = entry.contentId();
        if (!entry.isValid() || contentId == null) {
            return;
        }
        if (mode.isMode(CurrentMode.Mode.PLACE) || mode.isMode(CurrentMode.Mode.SETPREVIEW)) {
            SignPictureInteractions.capturePreviewPlacement(minecraft, mode);
        }
        if (!mode.hasPreview()) {
            return;
        }
        SignPictureImage image = SignPictureClient.IMAGE_CACHE.get(contentId);
        Identifier texture = image.textureId();
        if (image.status() != SignPictureImage.Status.AVAILABLE || texture == null) {
            return;
        }
        float opacity = (float) (mode.isMode(CurrentMode.Mode.PLACE) || mode.isMode(CurrentMode.Mode.SETPREVIEW)
                ? SignPictureConfig.renderPreviewFloatedOpacity()
                : SignPictureConfig.renderPreviewFixedOpacity());
        Direction facing = mode.previewFacing();
        boolean wall = mode.previewWall();
        int rotation = mode.previewRotation();
        submitImage(context, mode.previewPos(), stack -> applyPreviewTransform(stack, facing, wall, rotation), entry, image, texture, opacity);
    }

    private static void submitImage(LevelRenderContext context, BlockPos pos, Transform transform, EntryId entry, SignPictureImage image, Identifier texture, float opacityMultiplier) {
        SignPictureMeta meta = entry.meta();
        SignPictureMeta.Size size = meta.resolveSize(image.width(), image.height());
        PoseStack stack = new PoseStack();
        Vec3 camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
        stack.translate(pos.getX() + 0.5 - camera.x, pos.getY() + 0.5 - camera.y, pos.getZ() + 0.5 - camera.z);
        transform.apply(stack);
        stack.translate(meta.offsetX + meta.centerX, -(meta.offsetY + meta.centerY), 0.03125f + meta.offsetZ + meta.centerZ);
        stack.mulPose(meta.rotation());
        float halfWidth = size.width() * 0.5f;
        float halfHeight = size.height() * 0.5f;
        float u1 = meta.u;
        float v1 = meta.v;
        float u2 = meta.u + meta.textureWidth / Math.max(0.0001f, meta.splitWidth);
        float v2 = meta.v + meta.textureHeight / Math.max(0.0001f, meta.splitHeight);
        float seeMultiplier = CurrentMode.INSTANCE.isState(CurrentMode.State.SEE) ? (float) SignPictureConfig.renderSeeOpacity() : 1.0f;
        int alpha = Math.max(0, Math.min(255, Math.round(meta.opacity * opacityMultiplier * seeMultiplier * 255.0f)));
        SubmitNodeCollector collector = context.submitNodeCollector();
        collector.submitCustomGeometry(stack, RenderTypes.entityTranslucent(texture), (pose, vertices) -> quad(pose, vertices, halfWidth, halfHeight, u1, v1, u2, v2, alpha));
        if (CurrentMode.INSTANCE.isState(CurrentMode.State.SEE)) {
            int guideAlpha = Math.max(0, Math.min(255, Math.round(opacityMultiplier * (float) SignPictureConfig.renderSeeOpacity() * 255.0f)));
            collector.submitCustomGeometry(stack, RenderTypes.linesTranslucent(), (pose, vertices) -> guide(pose, vertices, halfWidth, halfHeight, guideAlpha));
        }
    }

    private static void applySignTransform(PoseStack stack, BlockState state) {
        if (state.getBlock() instanceof WallSignBlock) {
            Direction facing = state.getValue(WallSignBlock.FACING);
            stack.mulPose(new Quaternionf().rotateY((float) Math.toRadians(180.0f - facing.toYRot())));
            stack.translate(0.0f, 0.12f, -0.4375f);
        } else if (state.getBlock() instanceof WallHangingSignBlock) {
            Direction facing = state.getValue(WallHangingSignBlock.FACING);
            stack.mulPose(new Quaternionf().rotateY((float) Math.toRadians(180.0f - facing.toYRot())));
            stack.translate(0.0f, -0.08f, -0.4375f);
        } else if (state.getBlock() instanceof StandingSignBlock) {
            float rotation = state.getValue(StandingSignBlock.ROTATION) * 360.0f / 16.0f;
            stack.mulPose(new Quaternionf().rotateY((float) Math.toRadians(-rotation)));
            stack.translate(0.0f, 0.12f, 0.0f);
        } else {
            stack.translate(0.0f, 0.0f, -0.4375f);
        }
        stack.scale(0.6666667f, -0.6666667f, 0.6666667f);
    }

    private static void applyPreviewTransform(PoseStack stack, Direction facing, boolean wall, int standingRotation) {
        if (wall) {
            stack.mulPose(new Quaternionf().rotateY((float) Math.toRadians(180.0f - facing.toYRot())));
            stack.translate(0.0f, 0.12f, -0.4375f);
        } else {
            float rotation = standingRotation * 360.0f / 16.0f;
            stack.mulPose(new Quaternionf().rotateY((float) Math.toRadians(-rotation)));
            stack.translate(0.0f, 0.12f, 0.0f);
        }
        stack.scale(0.6666667f, -0.6666667f, 0.6666667f);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer vertices, float halfWidth, float halfHeight, float u1, float v1, float u2, float v2, int alpha) {
        vertex(pose, vertices, -halfWidth, -halfHeight, 0.0f, u1, v1, alpha, 0.0f, 0.0f, -1.0f);
        vertex(pose, vertices, halfWidth, -halfHeight, 0.0f, u2, v1, alpha, 0.0f, 0.0f, -1.0f);
        vertex(pose, vertices, halfWidth, halfHeight, 0.0f, u2, v2, alpha, 0.0f, 0.0f, -1.0f);
        vertex(pose, vertices, -halfWidth, halfHeight, 0.0f, u1, v2, alpha, 0.0f, 0.0f, -1.0f);
        vertex(pose, vertices, -halfWidth, halfHeight, 0.0f, u1, v2, alpha, 0.0f, 0.0f, 1.0f);
        vertex(pose, vertices, halfWidth, halfHeight, 0.0f, u2, v2, alpha, 0.0f, 0.0f, 1.0f);
        vertex(pose, vertices, halfWidth, -halfHeight, 0.0f, u2, v1, alpha, 0.0f, 0.0f, 1.0f);
        vertex(pose, vertices, -halfWidth, -halfHeight, 0.0f, u1, v1, alpha, 0.0f, 0.0f, 1.0f);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer vertices, float x, float y, float z, float u, float v, int alpha, float normalX, float normalY, float normalZ) {
        vertices.addVertex(pose, x, y, z).setColor(255, 255, 255, alpha).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xf000f0).setNormal(pose, normalX, normalY, normalZ);
    }

    private static void guide(PoseStack.Pose pose, VertexConsumer vertices, float halfWidth, float halfHeight, int alpha) {
        line(pose, vertices, -halfWidth, -halfHeight, halfWidth, -halfHeight, alpha);
        line(pose, vertices, halfWidth, -halfHeight, halfWidth, halfHeight, alpha);
        line(pose, vertices, halfWidth, halfHeight, -halfWidth, halfHeight, alpha);
        line(pose, vertices, -halfWidth, halfHeight, -halfWidth, -halfHeight, alpha);
        line(pose, vertices, -halfWidth, 0.0f, halfWidth, 0.0f, alpha);
        line(pose, vertices, 0.0f, -halfHeight, 0.0f, halfHeight, alpha);
    }

    private static void line(PoseStack.Pose pose, VertexConsumer vertices, float x1, float y1, float x2, float y2, int alpha) {
        vertices.addVertex(pose, x1, y1, 0.001f).setColor(128, 128, 128, alpha).setNormal(pose, 0.0f, 0.0f, 1.0f).setLineWidth(1.0f);
        vertices.addVertex(pose, x2, y2, 0.001f).setColor(128, 128, 128, alpha).setNormal(pose, 0.0f, 0.0f, 1.0f).setLineWidth(1.0f);
    }

    private interface Transform {
        void apply(PoseStack stack);
    }
}
