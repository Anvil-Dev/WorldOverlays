package dev.anvilcraft.rg.overlays.render;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-frame collector of 3D world-space billboard text labels rendered via
 * Minecraft's native {@link net.minecraft.gizmos.Gizmos#billboardText} API.
 */
public final class OverlayBillboardCache {
    private static final int MAX_LABELS = 1024;
    private static final List<Label> LABELS = new ArrayList<>();

    private OverlayBillboardCache() {
    }

    public static void clear() {
        LABELS.clear();
    }

    public static void add(@NotNull Vec3 pos, @NotNull String text, int argb, float scale) {
        if (LABELS.size() < MAX_LABELS) {
            LABELS.add(new Label(pos, text, argb, scale));
        }
    }

    public static @NotNull List<Label> getLabels() {
        return LABELS;
    }

    public record Label(@NotNull Vec3 pos, @NotNull String text, int argb, float scale) {
    }
}
