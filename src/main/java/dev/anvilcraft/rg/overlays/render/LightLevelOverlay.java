package dev.anvilcraft.rg.overlays.render;

import dev.anvilcraft.rg.api.client.RGColorUtil;
import dev.anvilcraft.rg.api.client.render.RGWorldRenderHelper;
import dev.anvilcraft.rg.overlays.WorldOverlaysRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * 3D Light Level & Spawnable-Spot Overlay (MiniHUD parity):
 * renders red (always spawnable), yellow (night spawnable), and optional green (safe)
 * ground indicators plus optional 3D block/sky light numbers.
 */
public final class LightLevelOverlay {
    private LightLevelOverlay() {
    }

    public static void collect(@NotNull RGWorldRenderHelper.RenderContext ctx) {
        if (!WorldOverlaysRules.overlaysEnabled || !WorldOverlaysRules.overlayLightLevel) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        ClientLevel level = ctx.level();
        BlockPos origin = mc.player.blockPosition();
        int range = Math.clamp(WorldOverlaysRules.lightLevelRange, 4, 48);
        int vertRange = Math.min(12, range);
        int blockThreshold = WorldOverlaysRules.lightLevelBlockThreshold;
        int skyThreshold = WorldOverlaysRules.lightLevelSkyThreshold;
        boolean showSafe = WorldOverlaysRules.lightLevelShowSafe;
        boolean showNumbers = WorldOverlaysRules.lightLevelShowNumbers;
        boolean fillQuads = WorldOverlaysRules.overlayRenderFilledFaces;
        float lineWidth = Math.max(1.0F, WorldOverlaysRules.overlayLineWidth);

        int colorRed = RGColorUtil.parseArgb(WorldOverlaysRules.colorLightAlwaysSpawn, 0xE0FF3333);
        int colorYellow = RGColorUtil.parseArgb(WorldOverlaysRules.colorLightNightSpawn, 0xE0FFCC22);
        int colorGreen = RGColorUtil.parseArgb(WorldOverlaysRules.colorLightSafe, 0xB033EE66);

        int minY = Math.max(level.getMinY() + 1, origin.getY() - vertRange);
        int maxY = Math.min(level.getMaxY() - 2, origin.getY() + vertRange);
        int rangeSq = range * range;
        int numberRangeSq = Math.min(144, rangeSq);

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();

        for (int dx = -range; dx <= range; dx++) {
            for (int dz = -range; dz <= range; dz++) {
                int horizSq = dx * dx + dz * dz;
                if (horizSq > rangeSq) {
                    continue;
                }
                int x = origin.getX() + dx;
                int z = origin.getZ() + dz;
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    continue;
                }

                for (int y = minY; y <= maxY; y++) {
                    pos.set(x, y, z);
                    below.set(x, y - 1, z);
                    above.set(x, y + 1, z);

                    if (!isSpawnableSpot(level, pos, below, above)) {
                        continue;
                    }

                    int blockLight = level.getBrightness(LightLayer.BLOCK, pos);
                    int skyLight = level.getBrightness(LightLayer.SKY, pos);

                    int color;
                    boolean dangerous;
                    if (blockLight <= blockThreshold && skyLight <= skyThreshold) {
                        color = colorRed;
                        dangerous = true;
                    } else if (blockLight <= blockThreshold) {
                        color = colorYellow;
                        dangerous = true;
                    } else {
                        if (!showSafe) {
                            continue;
                        }
                        color = colorGreen;
                        dangerous = false;
                    }

                    double surfaceY = y + 0.025;
                    double pad = 0.20;
                    // Draw crisp X-cross on spawnable surface
                    ctx.drawLine(x + pad, surfaceY, z + pad, x + 1.0 - pad, surfaceY, z + 1.0 - pad, color, lineWidth);
                    ctx.drawLine(x + 1.0 - pad, surfaceY, z + pad, x + pad, surfaceY, z + 1.0 - pad, color, lineWidth);

                    if (fillQuads && dangerous) {
                        int quadColor = RGColorUtil.withAlpha(color, 0.20F);
                        ctx.drawFilledQuad(
                            new Vec3(x + pad, surfaceY, z + pad),
                            new Vec3(x + 1.0 - pad, surfaceY, z + pad),
                            new Vec3(x + 1.0 - pad, surfaceY, z + 1.0 - pad),
                            new Vec3(x + pad, surfaceY, z + 1.0 - pad),
                            quadColor
                        );
                    }

                    if (showNumbers && horizSq <= numberRangeSq) {
                        String text = blockLight + "/" + skyLight;
                        int textColor = 0xFF000000 | (color & 0x00FFFFFF);
                        OverlayBillboardCache.add(new Vec3(x + 0.5, y + 0.18, z + 0.5), text, textColor, 0.42F);
                    }
                }
            }
        }
    }

    private static boolean isSpawnableSpot(
        ClientLevel level,
        BlockPos pos,
        BlockPos below,
        BlockPos above
    ) {
        BlockState floorState = level.getBlockState(below);
        if (floorState.isAir() || floorState.is(Blocks.BEDROCK) || floorState.is(Blocks.BARRIER)) {
            return false;
        }
        if (!floorState.isFaceSturdy(level, below, Direction.UP)) {
            return false;
        }
        BlockState feetState = level.getBlockState(pos);
        if (!feetState.getFluidState().isEmpty() || !feetState.getCollisionShape(level, pos).isEmpty()) {
            return false;
        }
        BlockState headState = level.getBlockState(above);
        return headState.getFluidState().isEmpty() && headState.getCollisionShape(level, above).isEmpty();
    }
}
