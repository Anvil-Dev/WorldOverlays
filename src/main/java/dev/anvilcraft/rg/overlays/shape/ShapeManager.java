package dev.anvilcraft.rg.overlays.shape;

import com.google.gson.reflect.TypeToken;
import dev.anvilcraft.rg.api.client.RGClientProfileStore;
import dev.anvilcraft.rg.api.client.RGColorUtil;
import dev.anvilcraft.rg.api.client.render.RGWorldRenderHelper;
import dev.anvilcraft.rg.overlays.WorldOverlays;
import dev.anvilcraft.rg.overlays.WorldOverlaysRules;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages persistent configurable 3D shapes stored via {@link RGClientProfileStore}
 * and renders them through {@link RGWorldRenderHelper}.
 */
public final class ShapeManager {
    private static final String PROFILE_NAME = "shapes";
    private static final Type SHAPE_LIST_TYPE = new TypeToken<List<ShapeConfig>>() {}.getType();
    private static final ShapeManager INSTANCE = new ShapeManager();

    private final List<ShapeConfig> shapes = new ArrayList<>();
    private final Map<String, CachedEntry> geometryCache = new HashMap<>();

    private ShapeManager() {
    }

    public static ShapeManager getInstance() {
        return INSTANCE;
    }

    public void load() {
        List<ShapeConfig> loaded = RGClientProfileStore.load(
            WorldOverlays.MODID,
            PROFILE_NAME,
            SHAPE_LIST_TYPE,
            ArrayList::new
        );
        this.shapes.clear();
        for (ShapeConfig cfg : loaded) {
            if (cfg != null) {
                if (cfg.type == null) cfg.type = ShapeType.DESPAWN_SPHERE;
                if (cfg.renderType == null) cfg.renderType = ShapeRenderType.OUTER_EDGE;
                if (cfg.color == null || cfg.color.isBlank()) cfg.color = cfg.type.defaultColor();
                this.shapes.add(cfg);
            }
        }
        this.geometryCache.clear();
    }

    public void save() {
        RGClientProfileStore.save(WorldOverlays.MODID, PROFILE_NAME, this.shapes);
    }

    public @NotNull List<ShapeConfig> getShapes() {
        return Collections.unmodifiableList(this.shapes);
    }

    public void addShape(@NotNull ShapeConfig shape) {
        this.shapes.add(shape);
        this.save();
    }

    public void removeShape(@NotNull ShapeConfig shape) {
        this.shapes.remove(shape);
        this.geometryCache.remove(shape.id);
        this.save();
    }

    public void invalidateCache(@NotNull ShapeConfig shape) {
        this.geometryCache.remove(shape.id);
    }

    public void clearCache() {
        this.geometryCache.clear();
    }

    public void renderAll(@NotNull RGWorldRenderHelper.RenderContext ctx) {
        if (!WorldOverlaysRules.shapesEnabled || this.shapes.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Vec3 playerPos = mc.player != null ? mc.player.position() : ctx.cameraPos();
        float lineWidth = Math.max(1.0F, WorldOverlaysRules.shapeLineWidth);

        for (ShapeConfig shape : this.shapes) {
            if (!shape.enabled) {
                continue;
            }
            double cx = shape.snapToPlayer ? Math.floor(playerPos.x) + 0.5 : shape.centerX;
            double cy = shape.snapToPlayer ? Math.floor(playerPos.y) : shape.centerY;
            double cz = shape.snapToPlayer ? Math.floor(playerPos.z) + 0.5 : shape.centerZ;

            String key = shape.geometryKey(cx, cy, cz);
            CachedEntry cached = this.geometryCache.get(shape.id);
            if (cached == null || !cached.key().equals(key)) {
                ShapeGeometryGenerator.CompiledGeometry compiled = ShapeGeometryGenerator.compile(shape, cx, cy, cz);
                cached = new CachedEntry(key, compiled);
                this.geometryCache.put(shape.id, cached);
            }

            int argb = shape.argbColor();
            ShapeGeometryGenerator.CompiledGeometry geom = cached.geometry();
            for (ShapeGeometryGenerator.Segment seg : geom.lines()) {
                ctx.drawLine(seg.a(), seg.b(), argb, lineWidth);
            }
            if (WorldOverlaysRules.shapeRenderFilled && !geom.quads().isEmpty()) {
                int fillArgb = RGColorUtil.withAlpha(argb, 0.22F);
                for (ShapeGeometryGenerator.Quad quad : geom.quads()) {
                    ctx.drawFilledQuad(quad.p1(), quad.p2(), quad.p3(), quad.p4(), fillArgb);
                }
            }
        }
    }

    private record CachedEntry(String key, ShapeGeometryGenerator.CompiledGeometry geometry) {
    }
}
