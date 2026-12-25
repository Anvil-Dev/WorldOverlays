package dev.anvilcraft.rg.overlays.render;

import dev.anvilcraft.rg.api.client.RGColorUtil;
import dev.anvilcraft.rg.api.client.render.RGWorldRenderHelper;
import dev.anvilcraft.rg.overlays.WorldOverlaysRules;
import dev.anvilcraft.rg.overlays.data.OverlayDataCache;
import dev.anvilcraft.rg.overlays.data.StructureBoxData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ConduitBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * 3D Range Overlays (Beacon tier 1-4, Conduit, Lightning Rod),
 * Structure Bounding Boxes, and Villager Info overlays.
 */
public final class RangeAndEntityOverlays {
    private static final double LIGHTNING_ROD_RADIUS = 128.0;
    private static List<BlockPos> cachedLightningRods = List.of();
    private static int rodScanCooldown = 0;

    private RangeAndEntityOverlays() {
    }

    public static void clearCaches() {
        cachedLightningRods = List.of();
        rodScanCooldown = 0;
    }

    public static void onClientTick() {
        if (!WorldOverlaysRules.overlaysEnabled || !WorldOverlaysRules.overlayLightningRodRange) {
            cachedLightningRods = List.of();
            return;
        }
        if (++rodScanCooldown < 20) {
            return;
        }
        rodScanCooldown = 0;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        cachedLightningRods = scanNearbyLightningRods(mc.level, mc.player.blockPosition(), WorldOverlaysRules.rangeOverlayScanRadius);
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
        BlockPos playerBlock = mc.player.blockPosition();
        float lineWidth = Math.max(1.0F, WorldOverlaysRules.overlayLineWidth);

        if (WorldOverlaysRules.overlayBeaconRange || WorldOverlaysRules.overlayConduitRange) {
            renderBlockEntityRanges(ctx, level, playerBlock, lineWidth);
        }
        if (WorldOverlaysRules.overlayLightningRodRange) {
            renderLightningRodRanges(ctx, lineWidth);
        }
        if (WorldOverlaysRules.overlayStructures) {
            renderStructureBoxes(ctx, playerBlock, lineWidth);
        }
        if (WorldOverlaysRules.overlayVillagerInfo) {
            renderVillagerInfo(ctx, level, playerBlock, lineWidth);
        }
    }

    // =========================================================================
    // Beacon (Tier 1-4) & Conduit Ranges
    // =========================================================================

    private static void renderBlockEntityRanges(
        RGWorldRenderHelper.RenderContext ctx,
        ClientLevel level,
        BlockPos playerBlock,
        float lineWidth
    ) {
        int scanRadius = Math.clamp(WorldOverlaysRules.rangeOverlayScanRadius, 16, 160);
        int chunkRadius = (scanRadius + 15) / 16;
        int centerCx = playerBlock.getX() >> 4;
        int centerCz = playerBlock.getZ() >> 4;
        double scanRadiusSq = (double) scanRadius * scanRadius;

        int beaconColor = RGColorUtil.parseArgb(WorldOverlaysRules.colorBeaconRange, 0xCC44FFEE);
        int conduitColor = RGColorUtil.parseArgb(WorldOverlaysRules.colorConduitRange, 0xCC3399FF);

        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                int cx = centerCx + dx;
                int cz = centerCz + dz;
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    BlockPos pos = be.getBlockPos();
                    if (pos.distSqr(playerBlock) > scanRadiusSq) {
                        continue;
                    }
                    if (WorldOverlaysRules.overlayBeaconRange && be instanceof BeaconBlockEntity) {
                        int tier = computeBeaconTier(level, pos);
                        if (tier > 0) {
                            double radius = 10.0 + tier * 10.0;
                            AABB rangeBox = new AABB(
                                pos.getX() - radius,
                                Math.max(level.getMinY(), pos.getY() - radius),
                                pos.getZ() - radius,
                                pos.getX() + 1.0 + radius,
                                level.getMaxY(),
                                pos.getZ() + 1.0 + radius
                            );
                            ctx.drawBoxOutline(rangeBox, beaconColor, lineWidth);
                            if (WorldOverlaysRules.overlayRenderFilledFaces) {
                                ctx.drawFilledBox(rangeBox, RGColorUtil.withAlpha(beaconColor, 0.08F));
                            }
                            OverlayBillboardCache.add(
                                Vec3.atCenterOf(pos).add(0.0, 1.2, 0.0),
                                "Beacon T" + tier + " (" + (int) radius + "m)",
                                0xFF000000 | (beaconColor & 0x00FFFFFF),
                                0.55F
                            );
                        }
                    } else if (WorldOverlaysRules.overlayConduitRange && be instanceof ConduitBlockEntity) {
                        int frameBlocks = countConduitFrameBlocks(level, pos);
                        if (frameBlocks >= 16) {
                            double radius = (frameBlocks / 7) * 16.0;
                            AABB rangeBox = new AABB(
                                pos.getX() - radius,
                                pos.getY() - radius,
                                pos.getZ() - radius,
                                pos.getX() + 1.0 + radius,
                                pos.getY() + 1.0 + radius,
                                pos.getZ() + 1.0 + radius
                            );
                            ctx.drawBoxOutline(rangeBox, conduitColor, lineWidth);
                            drawHorizontalRing(ctx, Vec3.atCenterOf(pos), radius, conduitColor, lineWidth);
                            OverlayBillboardCache.add(
                                Vec3.atCenterOf(pos).add(0.0, 1.1, 0.0),
                                "Conduit (" + (int) radius + "m)",
                                0xFF000000 | (conduitColor & 0x00FFFFFF),
                                0.55F
                            );
                        }
                    }
                }
            }
        }
    }

    /**
     * Computes vanilla Beacon pyramid tier (0..4) directly from client-side world blocks.
     */
    private static int computeBeaconTier(ClientLevel level, BlockPos beaconPos) {
        int levels = 0;
        for (int layer = 1; layer <= 4; layer++) {
            int y = beaconPos.getY() - layer;
            if (y < level.getMinY()) {
                break;
            }
            boolean complete = true;
            for (int x = beaconPos.getX() - layer; x <= beaconPos.getX() + layer && complete; x++) {
                for (int z = beaconPos.getZ() - layer; z <= beaconPos.getZ() + layer; z++) {
                    if (!level.getBlockState(new BlockPos(x, y, z)).is(BlockTags.BEACON_BASE_BLOCKS)) {
                        complete = false;
                        break;
                    }
                }
            }
            if (!complete) {
                break;
            }
            levels = layer;
        }
        return levels;
    }

    /**
     * Counts valid prismarine/sea lantern conduit frame blocks in the 5x5x5 shell around the conduit.
     */
    private static int countConduitFrameBlocks(ClientLevel level, BlockPos pos) {
        int count = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int ax = Math.abs(dx);
                    int ay = Math.abs(dy);
                    int az = Math.abs(dz);
                    if (ax == 2 || ay == 2 || az == 2) {
                        if ((dx == 0 && (ay == 2 || az == 2))
                            || (dy == 0 && (ax == 2 || az == 2))
                            || (dz == 0 && (ax == 2 || ay == 2))) {
                            Block b = level.getBlockState(pos.offset(dx, dy, dz)).getBlock();
                            if (b == Blocks.PRISMARINE || b == Blocks.PRISMARINE_BRICKS
                                || b == Blocks.DARK_PRISMARINE || b == Blocks.SEA_LANTERN) {
                                count++;
                            }
                        }
                    }
                }
            }
        }
        return count;
    }

    // =========================================================================
    // Lightning Rod Range (128m Java Edition)
    // =========================================================================

    private static List<BlockPos> scanNearbyLightningRods(ClientLevel level, BlockPos center, int scanRadius) {
        int clamped = Math.clamp(scanRadius, 16, 128);
        int chunkRadius = (clamped + 15) / 16;
        int centerCx = center.getX() >> 4;
        int centerCz = center.getZ() >> 4;
        List<BlockPos> found = new ArrayList<>();

        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                int cx = centerCx + dx;
                int cz = centerCz + dz;
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(cx, cz);
                LevelChunkSection[] sections = chunk.getSections();
                int minSectionY = level.getMinSectionY();
                for (int s = 0; s < sections.length; s++) {
                    LevelChunkSection section = sections[s];
                    if (section == null || section.hasOnlyAir()) {
                        continue;
                    }
                    if (!section.maybeHas(state -> state.getBlock() instanceof LightningRodBlock)) {
                        continue;
                    }
                    int baseY = (minSectionY + s) << 4;
                    int baseX = cx << 4;
                    int baseZ = cz << 4;
                    for (int lx = 0; lx < 16; lx++) {
                        for (int ly = 0; ly < 16; ly++) {
                            for (int lz = 0; lz < 16; lz++) {
                                BlockState state = section.getBlockState(lx, ly, lz);
                                if (state.getBlock() instanceof LightningRodBlock) {
                                    found.add(new BlockPos(baseX + lx, baseY + ly, baseZ + lz));
                                    if (found.size() >= 64) {
                                        return found;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return found;
    }

    private static void renderLightningRodRanges(RGWorldRenderHelper.RenderContext ctx, float lineWidth) {
        if (cachedLightningRods.isEmpty()) {
            return;
        }
        int color = RGColorUtil.parseArgb(WorldOverlaysRules.colorLightningRodRange, 0xCCFFEE33);
        for (BlockPos rodPos : cachedLightningRods) {
            Vec3 center = Vec3.atCenterOf(rodPos);
            drawHorizontalRing(ctx, center, LIGHTNING_ROD_RADIUS, color, lineWidth);
            // Vertical cross-rings for 3D spherical awareness
            int segments = 48;
            for (int i = 0; i < segments; i++) {
                double a1 = 2.0 * Math.PI * i / segments;
                double a2 = 2.0 * Math.PI * (i + 1) / segments;
                ctx.drawLine(
                    center.x + LIGHTNING_ROD_RADIUS * Math.cos(a1), center.y + LIGHTNING_ROD_RADIUS * Math.sin(a1), center.z,
                    center.x + LIGHTNING_ROD_RADIUS * Math.cos(a2), center.y + LIGHTNING_ROD_RADIUS * Math.sin(a2), center.z,
                    RGColorUtil.withAlpha(color, 0.55F), lineWidth * 0.8F
                );
                ctx.drawLine(
                    center.x, center.y + LIGHTNING_ROD_RADIUS * Math.sin(a1), center.z + LIGHTNING_ROD_RADIUS * Math.cos(a1),
                    center.x, center.y + LIGHTNING_ROD_RADIUS * Math.sin(a2), center.z + LIGHTNING_ROD_RADIUS * Math.cos(a2),
                    RGColorUtil.withAlpha(color, 0.55F), lineWidth * 0.8F
                );
            }
            ctx.drawBlockOutline(rodPos, 0xFFFFFFFF, lineWidth);
        }
    }

    private static void drawHorizontalRing(
        RGWorldRenderHelper.RenderContext ctx,
        Vec3 center,
        double radius,
        int argb,
        float lineWidth
    ) {
        int segments = 64;
        for (int i = 0; i < segments; i++) {
            double a1 = 2.0 * Math.PI * i / segments;
            double a2 = 2.0 * Math.PI * (i + 1) / segments;
            ctx.drawLine(
                center.x + radius * Math.cos(a1), center.y, center.z + radius * Math.sin(a1),
                center.x + radius * Math.cos(a2), center.y, center.z + radius * Math.sin(a2),
                argb, lineWidth
            );
        }
    }

    // =========================================================================
    // Structure Bounding Boxes
    // =========================================================================

    private static void renderStructureBoxes(
        RGWorldRenderHelper.RenderContext ctx,
        BlockPos playerBlock,
        float lineWidth
    ) {
        List<StructureBoxData> list = OverlayDataCache.getStructures();
        if (list.isEmpty()) {
            return;
        }
        int mainColor = RGColorUtil.parseArgb(WorldOverlaysRules.colorStructureMain, 0xDDFF7722);
        int pieceColor = RGColorUtil.parseArgb(WorldOverlaysRules.colorStructurePiece, 0xAA44DDFF);
        int maxDist = Math.clamp(WorldOverlaysRules.structureRenderRange, 32, 512);
        double maxDistSq = (double) maxDist * maxDist;

        for (StructureBoxData data : list) {
            BoundingBox main = data.mainBox();
            double cx = (main.minX() + main.maxX() + 1) * 0.5;
            double cy = (main.minY() + main.maxY() + 1) * 0.5;
            double cz = (main.minZ() + main.maxZ() + 1) * 0.5;
            double ddx = cx - playerBlock.getX();
            double ddz = cz - playerBlock.getZ();
            if (ddx * ddx + ddz * ddz > maxDistSq) {
                continue;
            }

            AABB mainAabb = toAabb(main);
            ctx.drawBoxOutline(mainAabb, mainColor, lineWidth * 1.15F);
            OverlayBillboardCache.add(
                new Vec3(cx, main.maxY() + 1.5, cz),
                data.structureId(),
                0xFF000000 | (mainColor & 0x00FFFFFF),
                0.70F
            );

            for (BoundingBox piece : data.pieces()) {
                AABB pieceAabb = toAabb(piece);
                ctx.drawBoxOutline(pieceAabb, pieceColor, lineWidth * 0.85F);
                if (WorldOverlaysRules.overlayRenderFilledFaces) {
                    ctx.drawFilledBox(pieceAabb, RGColorUtil.withAlpha(pieceColor, 0.08F));
                }
            }
        }
    }

    private static AABB toAabb(BoundingBox box) {
        return new AABB(box.minX(), box.minY(), box.minZ(), box.maxX() + 1.0, box.maxY() + 1.0, box.maxZ() + 1.0);
    }

    // =========================================================================
    // Villager Info Overlay
    // =========================================================================

    private static void renderVillagerInfo(
        RGWorldRenderHelper.RenderContext ctx,
        ClientLevel level,
        BlockPos playerBlock,
        float lineWidth
    ) {
        int range = Math.clamp(WorldOverlaysRules.villagerInfoRange, 8, 96);
        int color = RGColorUtil.parseArgb(WorldOverlaysRules.colorVillagerInfo, 0xCC66FF88);
        int bedColor = 0xCCFF6699;
        int jobColor = 0xCC44CCFF;

        AABB searchBox = new AABB(playerBlock).inflate(range);
        List<Villager> villagers = level.getEntitiesOfClass(Villager.class, searchBox);
        for (Villager villager : villagers) {
            AABB entityBox = villager.getBoundingBox().inflate(0.05);
            ctx.drawBoxOutline(entityBox, color, lineWidth);

            VillagerData data = villager.getVillagerData();
            String profName = data.profession().unwrapKey()
                .map(k -> k.identifier().getPath())
                .orElse("none");
            int levelNum = data.level();
            OverlayDataCache.VillagerExtraInfo extra = OverlayDataCache.getVillagerExtra(villager.getUUID());

            StringBuilder label = new StringBuilder();
            label.append(profName).append(" Lv.").append(levelNum);
            if (extra != null) {
                label.append(" (XP ").append(extra.villagerXp()).append(")");
                Vec3 vPos = villager.getEyePosition();
                if (extra.homeBedPos() != null) {
                    label.append(" [Bed]");
                    ctx.drawBlockOutline(extra.homeBedPos(), bedColor, lineWidth);
                    ctx.drawLine(vPos, Vec3.atCenterOf(extra.homeBedPos()), bedColor, lineWidth * 0.85F);
                }
                if (extra.jobSitePos() != null) {
                    label.append(" [Job]");
                    ctx.drawBlockOutline(extra.jobSitePos(), jobColor, lineWidth);
                    ctx.drawLine(vPos, Vec3.atCenterOf(extra.jobSitePos()), jobColor, lineWidth * 0.85F);
                }
            }

            OverlayBillboardCache.add(
                villager.position().add(0.0, villager.getBbHeight() + 0.45, 0.0),
                label.toString(),
                0xFF000000 | (color & 0x00FFFFFF),
                0.55F
            );
        }
    }
}
