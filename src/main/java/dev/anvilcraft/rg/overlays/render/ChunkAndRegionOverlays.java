package dev.anvilcraft.rg.overlays.render;

import dev.anvilcraft.rg.api.client.RGColorUtil;
import dev.anvilcraft.rg.api.client.render.RGWorldRenderHelper;
import dev.anvilcraft.rg.overlays.WorldOverlaysRules;
import dev.anvilcraft.rg.overlays.data.OverlayDataCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import java.util.Random;

/**
 * 3D Chunk, Region, Spawn, Slime, Random-Tick, Grid, Biome Border, and Spawnable Column Height overlays.
 */
public final class ChunkAndRegionOverlays {
    private ChunkAndRegionOverlays() {
    }

    public static void collect(@NotNull RGWorldRenderHelper.RenderContext ctx) {
        if (!WorldOverlaysRules.overlaysEnabled) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        ClientLevel level = ctx.level();
        Vec3 playerPos = mc.player.position();
        BlockPos playerBlock = mc.player.blockPosition();
        float lineWidth = Math.max(1.0F, WorldOverlaysRules.overlayLineWidth);

        if (WorldOverlaysRules.overlaySlimeChunks) {
            renderSlimeChunks(ctx, level, playerBlock, lineWidth);
        }
        if (WorldOverlaysRules.overlaySpawnChunksReal) {
            BlockPos spawnPos = OverlayDataCache.resolveWorldSpawnPos(level);
            int color = RGColorUtil.parseArgb(WorldOverlaysRules.colorSpawnChunksReal, 0xCC33CCFF);
            renderSpawnChunksAround(ctx, level, spawnPos, color, lineWidth);
        }
        if (WorldOverlaysRules.overlaySpawnChunksPlayer) {
            int color = RGColorUtil.parseArgb(WorldOverlaysRules.colorSpawnChunksPlayer, 0xCCFF8833);
            renderSpawnChunksAround(ctx, level, playerBlock, color, lineWidth);
        }
        if (WorldOverlaysRules.overlayRandomTickFixed) {
            Vec3 anchor = OverlayDataCache.getFixedRandomTickAnchor(level.dimension());
            if (anchor == null && OverlayDataCache.getFixedRandomTickAnchor() == null) {
                anchor = playerPos;
                OverlayDataCache.setFixedRandomTickAnchor(anchor, level.dimension());
            }
            if (anchor != null) {
                int color = RGColorUtil.parseArgb(WorldOverlaysRules.colorRandomTickFixed, 0xCCEE44EE);
                renderRandomTickRange(ctx, level, anchor, color, lineWidth);
            }
        }
        if (WorldOverlaysRules.overlayRandomTickPlayer) {
            int color = RGColorUtil.parseArgb(WorldOverlaysRules.colorRandomTickPlayer, 0xCC55FFAA);
            renderRandomTickRange(ctx, level, playerPos, color, lineWidth);
        }
        if (WorldOverlaysRules.overlayRegionFile) {
            renderRegionFileGrid(ctx, level, playerBlock, lineWidth);
        }
        if (WorldOverlaysRules.overlayChunkGrid || WorldOverlaysRules.overlaySubchunkGrid) {
            renderChunkGrid(ctx, level, playerBlock, lineWidth);
        }
        if (WorldOverlaysRules.overlayBlockGrid) {
            renderBlockGrid(ctx, playerBlock, lineWidth);
        }
        if (WorldOverlaysRules.overlayBiomeBorder) {
            renderBiomeBorders(ctx, level, playerBlock, lineWidth);
        }
        if (WorldOverlaysRules.overlaySpawnableColumnHeights) {
            renderSpawnableColumnHeights(ctx, level, playerBlock, lineWidth);
        }
    }

    /**
     * Exact vanilla Java Edition slime-chunk RNG formula.
     */
    public static boolean isSlimeChunk(long worldSeed, int chunkX, int chunkZ) {
        Random random = new Random(
            worldSeed
                + (long) (chunkX * chunkX * 0x4c1906)
                + (long) (chunkX * 0x5ac0db)
                + (long) (chunkZ * chunkZ) * 0x4307a7L
                + (long) (chunkZ * 0x5f24f)
                ^ 0x3ad8025fL
        );
        return random.nextInt(10) == 0;
    }

    private static void renderSlimeChunks(
        RGWorldRenderHelper.RenderContext ctx,
        ClientLevel level,
        BlockPos playerBlock,
        float lineWidth
    ) {
        OptionalLong seedOpt = OverlayDataCache.resolveWorldSeed();
        if (seedOpt.isEmpty()) {
            return;
        }
        long seed = seedOpt.getAsLong();
        int range = Math.clamp(WorldOverlaysRules.slimeChunkRange, 2, 24);
        int minY = Math.max(level.getMinY(), WorldOverlaysRules.slimeChunkMinY);
        int maxY = Math.min(level.getMaxY(), Math.max(minY + 1, WorldOverlaysRules.slimeChunkMaxY));
        int color = RGColorUtil.parseArgb(WorldOverlaysRules.colorSlimeChunk, 0xCC44EE66);
        int fillColor = RGColorUtil.withAlpha(color, 0.14F);

        int centerCx = playerBlock.getX() >> 4;
        int centerCz = playerBlock.getZ() >> 4;

        for (int dx = -range; dx <= range; dx++) {
            for (int dz = -range; dz <= range; dz++) {
                int cx = centerCx + dx;
                int cz = centerCz + dz;
                if (!isSlimeChunk(seed, cx, cz)) {
                    continue;
                }
                double x1 = cx * 16.0;
                double z1 = cz * 16.0;
                double x2 = x1 + 16.0;
                double z2 = z1 + 16.0;
                AABB box = new AABB(x1, minY, z1, x2, maxY, z2);
                ctx.drawBoxOutline(box, color, lineWidth);

                // Horizontal slice rings every 16 blocks for depth readability
                int firstRingY = ((minY >> 4) + 1) << 4;
                for (int y = firstRingY; y < maxY; y += 16) {
                    ctx.drawLine(x1, y, z1, x2, y, z1, color, lineWidth * 0.75F);
                    ctx.drawLine(x2, y, z1, x2, y, z2, color, lineWidth * 0.75F);
                    ctx.drawLine(x2, y, z2, x1, y, z2, color, lineWidth * 0.75F);
                    ctx.drawLine(x1, y, z2, x1, y, z1, color, lineWidth * 0.75F);
                }

                if (WorldOverlaysRules.overlayRenderFilledFaces) {
                    ctx.drawFilledQuad(
                        new Vec3(x1, maxY, z2),
                        new Vec3(x2, maxY, z2),
                        new Vec3(x2, maxY, z1),
                        new Vec3(x1, maxY, z1),
                        fillColor
                    );
                }
            }
        }
    }

    private static void renderSpawnChunksAround(
        RGWorldRenderHelper.RenderContext ctx,
        ClientLevel level,
        BlockPos centerBlock,
        int color,
        float lineWidth
    ) {
        int radius = Math.clamp(WorldOverlaysRules.spawnChunkRadius, 1, 16);
        int centerCx = centerBlock.getX() >> 4;
        int centerCz = centerBlock.getZ() >> 4;
        double minY = level.getMinY();
        double maxY = level.getMaxY();

        // Outer entity-ticking spawn chunk perimeter
        double x1 = (centerCx - radius) * 16.0;
        double z1 = (centerCz - radius) * 16.0;
        double x2 = (centerCx + radius + 1) * 16.0;
        double z2 = (centerCz + radius + 1) * 16.0;
        ctx.drawBoxOutline(new AABB(x1, minY, z1, x2, maxY, z2), color, lineWidth);

        // Lazy-chunk ring (+1 chunk outside)
        int lazyColor = RGColorUtil.withAlpha(color, 0.55F);
        ctx.drawBoxOutline(new AABB(x1 - 16.0, minY, z1 - 16.0, x2 + 16.0, maxY, z2 + 16.0), lazyColor, lineWidth * 0.85F);

        // Center spawn chunk highlight
        int centerColor = 0xFFFFFFFF;
        double cx1 = centerCx * 16.0;
        double cz1 = centerCz * 16.0;
        ctx.drawBoxOutline(new AABB(cx1, minY, cz1, cx1 + 16.0, maxY, cz1 + 16.0), centerColor, lineWidth);

        // Horizontal reference rings near player Y
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            double refY = Math.floor(mc.player.getY()) + 0.05;
            ctx.drawLine(x1, refY, z1, x2, refY, z1, color, lineWidth);
            ctx.drawLine(x2, refY, z1, x2, refY, z2, color, lineWidth);
            ctx.drawLine(x2, refY, z2, x1, refY, z2, color, lineWidth);
            ctx.drawLine(x1, refY, z2, x1, refY, z1, color, lineWidth);
        }
    }

    private static void renderRandomTickRange(
        RGWorldRenderHelper.RenderContext ctx,
        ClientLevel level,
        Vec3 anchor,
        int color,
        float lineWidth
    ) {
        // Vanilla random ticks occur in chunks whose center (cx*16+8, cz*16+8) is < 128 blocks from player
        int centerCx = ((int) Math.floor(anchor.x)) >> 4;
        int centerCz = ((int) Math.floor(anchor.z)) >> 4;
        double minY = level.getMinY();
        double maxY = level.getMaxY();
        double maxDistSq = 128.0 * 128.0;

        List<AABB> chunkBoxes = new ArrayList<>();
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                int cx = centerCx + dx;
                int cz = centerCz + dz;
                double chunkMidX = cx * 16.0 + 8.0;
                double chunkMidZ = cz * 16.0 + 8.0;
                double ddx = chunkMidX - anchor.x;
                double ddz = chunkMidZ - anchor.z;
                if (ddx * ddx + ddz * ddz < maxDistSq) {
                    chunkBoxes.add(new AABB(cx * 16.0, minY, cz * 16.0, cx * 16.0 + 16.0, maxY, cz * 16.0 + 16.0));
                }
            }
        }
        if (!chunkBoxes.isEmpty()) {
            ctx.drawMergedBoxesOutline(chunkBoxes, color, lineWidth);
        }

        // Also draw a crisp 128m horizontal circle at anchor Y
        int segments = 64;
        double y = Math.floor(anchor.y) + 0.08;
        int ringColor = RGColorUtil.withAlpha(color, 0.75F);
        for (int i = 0; i < segments; i++) {
            double a1 = 2.0 * Math.PI * i / segments;
            double a2 = 2.0 * Math.PI * (i + 1) / segments;
            ctx.drawLine(
                anchor.x + 128.0 * Math.cos(a1), y, anchor.z + 128.0 * Math.sin(a1),
                anchor.x + 128.0 * Math.cos(a2), y, anchor.z + 128.0 * Math.sin(a2),
                ringColor, lineWidth
            );
        }
    }

    private static void renderRegionFileGrid(
        RGWorldRenderHelper.RenderContext ctx,
        ClientLevel level,
        BlockPos playerBlock,
        float lineWidth
    ) {
        int range = Math.clamp(WorldOverlaysRules.regionFileRange, 1, 4);
        int color = RGColorUtil.parseArgb(WorldOverlaysRules.colorRegionFile, 0xCCFF5533);
        int regionX = playerBlock.getX() >> 9;
        int regionZ = playerBlock.getZ() >> 9;
        double minY = level.getMinY();
        double maxY = level.getMaxY();

        for (int dx = -range; dx <= range; dx++) {
            for (int dz = -range; dz <= range; dz++) {
                double x1 = (regionX + dx) * 512.0;
                double z1 = (regionZ + dz) * 512.0;
                ctx.drawBoxOutline(new AABB(x1, minY, z1, x1 + 512.0, maxY, z1 + 512.0), color, lineWidth * 1.25F);
            }
        }
    }

    private static void renderChunkGrid(
        RGWorldRenderHelper.RenderContext ctx,
        ClientLevel level,
        BlockPos playerBlock,
        float lineWidth
    ) {
        int range = Math.clamp(WorldOverlaysRules.chunkGridRange, 1, 12);
        int color = RGColorUtil.parseArgb(WorldOverlaysRules.colorChunkGrid, 0xAA44AAFF);
        int subColor = RGColorUtil.withAlpha(color, 0.55F);
        int centerCx = playerBlock.getX() >> 4;
        int centerCz = playerBlock.getZ() >> 4;
        double minY = level.getMinY();
        double maxY = level.getMaxY();

        if (WorldOverlaysRules.overlayChunkGrid) {
            for (int dx = -range; dx <= range + 1; dx++) {
                double x = (centerCx + dx) * 16.0;
                for (int dz = -range; dz <= range + 1; dz++) {
                    double z = (centerCz + dz) * 16.0;
                    ctx.drawLine(x, minY, z, x, maxY, z, color, lineWidth);
                }
            }
        }

        if (WorldOverlaysRules.overlaySubchunkGrid) {
            double xStart = (centerCx - range) * 16.0;
            double xEnd = (centerCx + range + 1) * 16.0;
            double zStart = (centerCz - range) * 16.0;
            double zEnd = (centerCz + range + 1) * 16.0;
            int minSecY = (int) Math.floor(minY / 16.0) * 16;
            int maxSecY = (int) Math.ceil(maxY / 16.0) * 16;

            for (int y = minSecY; y <= maxSecY; y += 16) {
                for (int dx = -range; dx <= range + 1; dx++) {
                    double x = (centerCx + dx) * 16.0;
                    ctx.drawLine(x, y, zStart, x, y, zEnd, subColor, lineWidth * 0.75F);
                }
                for (int dz = -range; dz <= range + 1; dz++) {
                    double z = (centerCz + dz) * 16.0;
                    ctx.drawLine(xStart, y, z, xEnd, y, z, subColor, lineWidth * 0.75F);
                }
            }
        }
    }

    private static void renderBlockGrid(
        RGWorldRenderHelper.RenderContext ctx,
        BlockPos playerBlock,
        float lineWidth
    ) {
        int range = Math.clamp(WorldOverlaysRules.blockGridRange, 4, 32);
        int color = RGColorUtil.parseArgb(WorldOverlaysRules.colorBlockGrid, 0x88FFFFFF);
        double y = playerBlock.getY() + 0.02;
        int minX = playerBlock.getX() - range;
        int maxX = playerBlock.getX() + range + 1;
        int minZ = playerBlock.getZ() - range;
        int maxZ = playerBlock.getZ() + range + 1;

        for (int x = minX; x <= maxX; x++) {
            ctx.drawLine(x, y, minZ, x, y, maxZ, color, lineWidth * 0.75F);
        }
        for (int z = minZ; z <= maxZ; z++) {
            ctx.drawLine(minX, y, z, maxX, y, z, color, lineWidth * 0.75F);
        }
    }

    private static void renderBiomeBorders(
        RGWorldRenderHelper.RenderContext ctx,
        ClientLevel level,
        BlockPos playerBlock,
        float lineWidth
    ) {
        int range = Math.clamp(WorldOverlaysRules.biomeBorderRange, 8, 64);
        int color = RGColorUtil.parseArgb(WorldOverlaysRules.colorBiomeBorder, 0xCCFFDD44);
        int y = playerBlock.getY();
        double yBottom = y - 1.0;
        double yTop = y + 3.0;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos eastPos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos southPos = new BlockPos.MutableBlockPos();

        for (int dx = -range; dx <= range; dx++) {
            for (int dz = -range; dz <= range; dz++) {
                int x = playerBlock.getX() + dx;
                int z = playerBlock.getZ() + dz;
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    continue;
                }
                pos.set(x, y, z);
                Holder<Biome> biome = level.getBiome(pos);

                eastPos.set(x + 1, y, z);
                if (!biome.equals(level.getBiome(eastPos))) {
                    ctx.drawLine(x + 1.0, yBottom, z, x + 1.0, yBottom, z + 1.0, color, lineWidth);
                    ctx.drawLine(x + 1.0, yTop, z, x + 1.0, yTop, z + 1.0, color, lineWidth);
                    ctx.drawLine(x + 1.0, yBottom, z, x + 1.0, yTop, z, color, lineWidth);
                }

                southPos.set(x, y, z + 1);
                if (!biome.equals(level.getBiome(southPos))) {
                    ctx.drawLine(x, yBottom, z + 1.0, x + 1.0, yBottom, z + 1.0, color, lineWidth);
                    ctx.drawLine(x, yTop, z + 1.0, x + 1.0, yTop, z + 1.0, color, lineWidth);
                    ctx.drawLine(x, yBottom, z + 1.0, x, yTop, z + 1.0, color, lineWidth);
                }
            }
        }
    }

    private static void renderSpawnableColumnHeights(
        RGWorldRenderHelper.RenderContext ctx,
        ClientLevel level,
        BlockPos playerBlock,
        float lineWidth
    ) {
        int range = Math.clamp(WorldOverlaysRules.spawnableColumnRange, 4, 48);
        int color = RGColorUtil.parseArgb(WorldOverlaysRules.colorSpawnableColumn, 0xCCAA66FF);
        int subchunkColor = RGColorUtil.withAlpha(color, 0.55F);

        for (int dx = -range; dx <= range; dx++) {
            for (int dz = -range; dz <= range; dz++) {
                int x = playerBlock.getX() + dx;
                int z = playerBlock.getZ() + dz;
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    continue;
                }
                int heightY = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                double y = heightY + 0.04;
                // Highlight the exact column top
                ctx.drawLine(x + 0.1, y, z + 0.1, x + 0.9, y, z + 0.1, color, lineWidth);
                ctx.drawLine(x + 0.9, y, z + 0.1, x + 0.9, y, z + 0.9, color, lineWidth);
                ctx.drawLine(x + 0.9, y, z + 0.9, x + 0.1, y, z + 0.9, color, lineWidth);
                ctx.drawLine(x + 0.1, y, z + 0.9, x + 0.1, y, z + 0.1, color, lineWidth);

                // Mark subchunk ceiling (determines vanilla mob spawning heightmap weight)
                int subchunkTop = ((heightY >> 4) + 1) << 4;
                if (subchunkTop > heightY && (dx % 2 == 0 && dz % 2 == 0)) {
                    ctx.drawLine(x + 0.5, y, z + 0.5, x + 0.5, subchunkTop, z + 0.5, subchunkColor, lineWidth * 0.65F);
                }
            }
        }
    }
}
