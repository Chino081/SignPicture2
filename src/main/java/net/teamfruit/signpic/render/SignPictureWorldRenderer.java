package net.teamfruit.signpic.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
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
import net.teamfruit.signpic.entry.ContentId;
import net.teamfruit.signpic.entry.EntryId;
import net.teamfruit.signpic.image.SignPictureImage;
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
            texture = ContentId.ERROR_TEXTURE;
        }
        BlockPos pos = sign.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SignBlock)) {
            return;
        }
        SignPictureMeta meta = entry.meta();
        SignPictureMeta.Size size = meta.resolveSize(image.width(), image.height());
        PoseStack stack = context.poseStack();
        Vec3 camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
        stack.pushPose();
        stack.translate(pos.getX() + 0.5 - camera.x, pos.getY() + 0.5 - camera.y, pos.getZ() + 0.5 - camera.z);
        applySignTransform(stack, state);
        stack.translate(meta.offsetX + meta.centerX, meta.offsetY + meta.centerY, 0.03125f + meta.offsetZ + meta.centerZ);
        stack.mulPose(meta.rotation());
        float halfWidth = size.width() * 0.5f;
        float halfHeight = size.height() * 0.5f;
        float u1 = meta.u;
        float v1 = meta.v;
        float u2 = meta.u + meta.textureWidth / Math.max(0.0001f, meta.splitWidth);
        float v2 = meta.v + meta.textureHeight / Math.max(0.0001f, meta.splitHeight);
        int alpha = Math.max(0, Math.min(255, Math.round(meta.opacity * 255.0f)));
        SubmitNodeCollector collector = context.submitNodeCollector();
        collector.submitCustomGeometry(stack, RenderTypes.entityTranslucent(texture), (pose, vertices) -> quad(vertices, halfWidth, halfHeight, u1, v1, u2, v2, alpha));
        stack.popPose();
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

    private static void quad(VertexConsumer vertices, float halfWidth, float halfHeight, float u1, float v1, float u2, float v2, int alpha) {
        vertices.addVertex(-halfWidth, -halfHeight, 0.0f).setColor(255, 255, 255, alpha).setUv(u1, v2).setOverlay(0).setLight(0xf000f0).setNormal(0.0f, 0.0f, -1.0f);
        vertices.addVertex(halfWidth, -halfHeight, 0.0f).setColor(255, 255, 255, alpha).setUv(u2, v2).setOverlay(0).setLight(0xf000f0).setNormal(0.0f, 0.0f, -1.0f);
        vertices.addVertex(halfWidth, halfHeight, 0.0f).setColor(255, 255, 255, alpha).setUv(u2, v1).setOverlay(0).setLight(0xf000f0).setNormal(0.0f, 0.0f, -1.0f);
        vertices.addVertex(-halfWidth, halfHeight, 0.0f).setColor(255, 255, 255, alpha).setUv(u1, v1).setOverlay(0).setLight(0xf000f0).setNormal(0.0f, 0.0f, -1.0f);
    }
}
