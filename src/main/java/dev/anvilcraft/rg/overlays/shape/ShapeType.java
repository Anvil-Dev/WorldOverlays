package dev.anvilcraft.rg.overlays.shape;

import org.jetbrains.annotations.NotNull;

/**
 * Supported configurable 3D geometric shapes (MiniHUD parity).
 */
public enum ShapeType {
    DESPAWN_SPHERE("despawn_sphere", "Despawn Sphere (128m)", 128.0, 128.0, 128.0, 1, "#90FF4444"),
    CAN_DESPAWN_SPHERE("can_despawn_sphere", "Can-Despawn Sphere (32m)", 32.0, 32.0, 32.0, 1, "#90FFAA22"),
    CAN_SPAWN_SPHERE("can_spawn_sphere", "Can-Spawn Sphere (24m)", 24.0, 24.0, 24.0, 1, "#9044FF66"),
    SPAWN_SPHERE("spawn_sphere", "Spawn Sphere (Clipped Y)", 128.0, 128.0, 128.0, 1, "#9033CCFF"),
    ELLIPSOID_SPAWN("ellipsoid_spawn", "Ellipsoid Spawn", 32.0, 16.0, 32.0, 1, "#90CC66FF"),
    SPHERE_BLOCKY("sphere_blocky", "Blocky Sphere", 16.0, 16.0, 16.0, 1, "#AA44DDFF"),
    CIRCLE("circle", "Circle", 16.0, 1.0, 16.0, 1, "#AA55FF88"),
    SQUARE("square", "Square", 16.0, 1.0, 16.0, 1, "#AAFFDD44"),
    CENTERED_BOX("centered_box", "Centered Box", 16.0, 16.0, 16.0, 16, "#AA44AAFF"),
    LINE_BLOCK("line_block", "Line Block", 16.0, 1.0, 1.0, 1, "#AAFF66CC"),
    CONE("cone", "Cone", 16.0, 24.0, 16.0, 24, "#AAFF9933"),
    PYRAMID("pyramid", "Pyramid", 16.0, 16.0, 16.0, 16, "#AAFFCC33"),
    DIAMOND_PYRAMID("diamond_pyramid", "Diamond Pyramid", 16.0, 16.0, 16.0, 16, "#AA33FFEE"),
    OCTAGON_PYRAMID("octagon_pyramid", "Octagon Pyramid", 16.0, 16.0, 16.0, 16, "#AA99FF33"),
    RHOMBUS("rhombus", "Rhombus", 16.0, 16.0, 16.0, 16, "#AAFF5599");

    private final String id;
    private final String defaultDisplayName;
    private final double defaultRadiusX;
    private final double defaultRadiusY;
    private final double defaultRadiusZ;
    private final int defaultHeight;
    private final String defaultColor;

    ShapeType(
        String id,
        String defaultDisplayName,
        double defaultRadiusX,
        double defaultRadiusY,
        double defaultRadiusZ,
        int defaultHeight,
        String defaultColor
    ) {
        this.id = id;
        this.defaultDisplayName = defaultDisplayName;
        this.defaultRadiusX = defaultRadiusX;
        this.defaultRadiusY = defaultRadiusY;
        this.defaultRadiusZ = defaultRadiusZ;
        this.defaultHeight = defaultHeight;
        this.defaultColor = defaultColor;
    }

    public @NotNull String id() {
        return this.id;
    }

    public @NotNull String translationKey() {
        return "world_overlays.shape.type." + this.id;
    }

    public @NotNull String defaultDisplayName() {
        return this.defaultDisplayName;
    }

    public double defaultRadiusX() {
        return this.defaultRadiusX;
    }

    public double defaultRadiusY() {
        return this.defaultRadiusY;
    }

    public double defaultRadiusZ() {
        return this.defaultRadiusZ;
    }

    public int defaultHeight() {
        return this.defaultHeight;
    }

    public @NotNull String defaultColor() {
        return this.defaultColor;
    }

    public @NotNull ShapeType next() {
        ShapeType[] vals = values();
        return vals[(this.ordinal() + 1) % vals.length];
    }

    public boolean isFixedPresetRadius() {
        return this == DESPAWN_SPHERE || this == CAN_DESPAWN_SPHERE || this == CAN_SPAWN_SPHERE;
    }

    public boolean usesYClip() {
        return this == SPAWN_SPHERE;
    }

    public boolean usesEndPoint() {
        return this == LINE_BLOCK;
    }

    public boolean usesHeight() {
        return this == CIRCLE || this == SQUARE || this == CONE || this == PYRAMID
            || this == DIAMOND_PYRAMID || this == OCTAGON_PYRAMID || this == RHOMBUS;
    }

    public boolean usesIndependentRadii() {
        return this == ELLIPSOID_SPAWN || this == CENTERED_BOX;
    }
}
