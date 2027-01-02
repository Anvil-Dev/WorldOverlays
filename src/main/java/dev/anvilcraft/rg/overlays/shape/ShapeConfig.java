package dev.anvilcraft.rg.overlays.shape;

import dev.anvilcraft.rg.api.client.RGColorUtil;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * JSON-persisted configuration for a single 3D geometric shape.
 */
public class ShapeConfig {
    public String id = UUID.randomUUID().toString();
    public String name = "Despawn Sphere";
    public ShapeType type = ShapeType.DESPAWN_SPHERE;
    public boolean enabled = true;
    public double centerX = 0.0;
    public double centerY = 64.0;
    public double centerZ = 0.0;
    public double radiusX = 128.0;
    public double radiusY = 128.0;
    public double radiusZ = 128.0;
    public int height = 1;
    public int minY = -64;
    public int maxY = 320;
    public double endX = 16.0;
    public double endY = 64.0;
    public double endZ = 0.0;
    public String color = "#90FF4444";
    public ShapeRenderType renderType = ShapeRenderType.OUTER_EDGE;
    public boolean snapToPlayer = false;

    public ShapeConfig() {
    }

    public static @NotNull ShapeConfig createDefault(@NotNull ShapeType type, @NotNull Vec3 center) {
        ShapeConfig cfg = new ShapeConfig();
        cfg.id = UUID.randomUUID().toString();
        cfg.name = type.defaultDisplayName();
        cfg.type = type;
        cfg.enabled = true;
        cfg.centerX = Math.floor(center.x) + 0.5;
        cfg.centerY = Math.floor(center.y);
        cfg.centerZ = Math.floor(center.z) + 0.5;
        cfg.radiusX = type.defaultRadiusX();
        cfg.radiusY = type.defaultRadiusY();
        cfg.radiusZ = type.defaultRadiusZ();
        cfg.height = type.defaultHeight();
        cfg.minY = (int) Math.floor(center.y) - 32;
        cfg.maxY = (int) Math.floor(center.y) + 64;
        cfg.endX = cfg.centerX + 16.0;
        cfg.endY = cfg.centerY;
        cfg.endZ = cfg.centerZ;
        cfg.color = type.defaultColor();
        cfg.renderType = ShapeRenderType.OUTER_EDGE;
        cfg.snapToPlayer = false;
        return cfg;
    }

    public @NotNull ShapeConfig copy() {
        return this.copy(" Copy");
    }

    public @NotNull ShapeConfig copy(@NotNull String copySuffix) {
        ShapeConfig c = new ShapeConfig();
        c.id = UUID.randomUUID().toString();
        c.name = this.name + copySuffix;
        c.type = this.type;
        c.enabled = this.enabled;
        c.centerX = this.centerX;
        c.centerY = this.centerY;
        c.centerZ = this.centerZ;
        c.radiusX = this.radiusX;
        c.radiusY = this.radiusY;
        c.radiusZ = this.radiusZ;
        c.height = this.height;
        c.minY = this.minY;
        c.maxY = this.maxY;
        c.endX = this.endX;
        c.endY = this.endY;
        c.endZ = this.endZ;
        c.color = this.color;
        c.renderType = this.renderType;
        c.snapToPlayer = this.snapToPlayer;
        return c;
    }

    public int argbColor() {
        return RGColorUtil.parseArgb(this.color, 0x90FF4444);
    }

    public void applyTypeDefaults(@NotNull ShapeType newType) {
        this.type = newType;
        this.radiusX = newType.defaultRadiusX();
        this.radiusY = newType.defaultRadiusY();
        this.radiusZ = newType.defaultRadiusZ();
        this.height = newType.defaultHeight();
        if (this.color == null || this.color.isBlank()) {
            this.color = newType.defaultColor();
        }
    }

    /**
     * Cache key representing all geometric parameters (excluding color/enabled/name).
     */
    public @NotNull String geometryKey(double cx, double cy, double cz) {
        return this.type + "|" + this.renderType + "|"
            + Math.round(cx * 100.0) + "," + Math.round(cy * 100.0) + "," + Math.round(cz * 100.0) + "|"
            + Math.round(this.radiusX * 100.0) + "," + Math.round(this.radiusY * 100.0) + "," + Math.round(this.radiusZ * 100.0) + "|"
            + this.height + "|" + this.minY + "|" + this.maxY + "|"
            + Math.round(this.endX * 100.0) + "," + Math.round(this.endY * 100.0) + "," + Math.round(this.endZ * 100.0);
    }
}
