package net.teamfruit.signpic.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.teamfruit.signpic.entry.EntryId;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SignPictureSignRefresher {
    private static final int PENDING_REFRESH_TICKS = 20;
    private static final Map<Long, Integer> PENDING_REFRESHES = new ConcurrentHashMap<>();

    private SignPictureSignRefresher() {
    }

    public static void refresh(BlockPos pos) {
        refresh(pos, true);
    }

    public static void refreshVisiblePictureSigns() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            return;
        }
        BlockPos center = minecraft.player.blockPosition();
        int centerChunkX = center.getX() >> 4;
        int centerChunkZ = center.getZ() >> 4;
        for (int chunkX = centerChunkX - 4; chunkX <= centerChunkX + 4; chunkX++) {
            for (int chunkZ = centerChunkZ - 4; chunkZ <= centerChunkZ + 4; chunkZ++) {
                if (!level.hasChunk(chunkX, chunkZ)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(chunkX, chunkZ);
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (blockEntity instanceof SignBlockEntity sign && isPictureSign(sign)) {
                        refresh(sign.getBlockPos());
                    }
                }
            }
        }
    }

    public static void tick() {
        PENDING_REFRESHES.forEach((key, ticks) -> {
            BlockPos pos = BlockPos.of(key);
            refresh(pos, false);
            if (ticks <= 1) {
                PENDING_REFRESHES.remove(key, ticks);
            } else {
                PENDING_REFRESHES.replace(key, ticks, ticks - 1);
            }
        });
    }

    private static boolean isPictureSign(SignBlockEntity sign) {
        return EntryId.fromSignText(sign.getFrontText()).isValid() || EntryId.fromSignText(sign.getBackText()).isValid();
    }

    private static void refresh(BlockPos pos, boolean scheduleMore) {
        if (pos == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        if (scheduleMore) {
            PENDING_REFRESHES.put(pos.asLong(), PENDING_REFRESH_TICKS);
        }
        BlockState state = level.getBlockState(pos);
        level.sendBlockUpdated(pos, state, state, 8);
        level.setBlocksDirty(pos, state, state);
        int sectionX = SectionPos.blockToSectionCoord(pos.getX());
        int sectionY = SectionPos.blockToSectionCoord(pos.getY());
        int sectionZ = SectionPos.blockToSectionCoord(pos.getZ());
        level.setSectionDirtyWithNeighbors(sectionX, sectionY, sectionZ);
        level.setSectionRangeDirty(sectionX - 1, sectionY - 1, sectionZ - 1, sectionX + 1, sectionY + 1, sectionZ + 1);
        refreshSodium(pos);
    }

    private static void refreshSodium(BlockPos pos) {
        try {
            Class<?> rendererClass = Class.forName("net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer");
            Method instanceNullable = rendererClass.getMethod("instanceNullable");
            Object renderer = instanceNullable.invoke(null);
            if (renderer == null) {
                return;
            }
            Method rebuild = rendererClass.getMethod("scheduleRebuildForBlockArea", int.class, int.class, int.class, int.class, int.class, int.class, boolean.class);
            rebuild.invoke(renderer, pos.getX() - 1, pos.getY() - 1, pos.getZ() - 1, pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1, true);
        } catch (ReflectiveOperationException | LinkageError ignored) {
        }
    }
}
