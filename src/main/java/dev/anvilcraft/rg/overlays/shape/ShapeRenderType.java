package dev.anvilcraft.rg.overlays.shape;

import org.jetbrains.annotations.NotNull;

/**
 * Rendering style for configurable 3D shapes.
 */
public enum ShapeRenderType {
    OUTER_EDGE("outer_edge", "Outer Edge"),
    INNER_EDGE("inner_edge", "Inner Edge"),
    FULL_BLOCK("full_block", "Full Block");

    private final String id;
    private final String defaultDisplayName;

    ShapeRenderType(String id, String defaultDisplayName) {
        this.id = id;
        this.defaultDisplayName = defaultDisplayName;
    }

    public @NotNull String id() {
        return this.id;
    }

    public @NotNull String translationKey() {
        return "world_overlays.shape.render_type." + this.id;
    }

    public @NotNull String defaultDisplayName() {
        return this.defaultDisplayName;
    }

    public @NotNull ShapeRenderType next() {
        ShapeRenderType[] vals = values();
        return vals[(this.ordinal() + 1) % vals.length];
    }
}
