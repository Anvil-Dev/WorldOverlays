package dev.anvilcraft.rg.overlays.shape;

import dev.anvilcraft.lib.v2.util.client.Line;
import dev.anvilcraft.rg.api.client.render.RGWorldRenderHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Generates cached 3D wireframe lines and translucent quads for all 15 {@link ShapeType}s
 * across {@link ShapeRenderType#OUTER_EDGE}, {@link ShapeRenderType#INNER_EDGE}, and {@link ShapeRenderType#FULL_BLOCK}.
 */
public final class ShapeGeometryGenerator {
    private static final int MAX_VOXEL_SHELL_BLOCKS = 12000;

    private ShapeGeometryGenerator() {
    }

    public record CompiledGeometry(
        @NotNull List<Segment> lines,
        @NotNull List<Quad> quads
    ) {
        public static final CompiledGeometry EMPTY = new CompiledGeometry(List.of(), List.of());
    }

    public record Segment(@NotNull Vec3 a, @NotNull Vec3 b) {
    }

    public record Quad(@NotNull Vec3 p1, @NotNull Vec3 p2, @NotNull Vec3 p3, @NotNull Vec3 p4) {
    }

    public static @NotNull CompiledGeometry compile(@NotNull ShapeConfig cfg, double cx, double cy, double cz) {
        ShapeType type = cfg.type != null ? cfg.type : ShapeType.DESPAWN_SPHERE;
        ShapeRenderType renderType = cfg.renderType != null ? cfg.renderType : ShapeRenderType.OUTER_EDGE;

        return switch (type) {
            case DESPAWN_SPHERE -> buildSmoothSphere(cx, cy, cz, 128.0, 128.0, 128.0, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, renderType);
            case CAN_DESPAWN_SPHERE -> buildSmoothSphere(cx, cy, cz, 32.0, 32.0, 32.0, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, renderType);
            case CAN_SPAWN_SPHERE -> buildSmoothSphere(cx, cy, cz, 24.0, 24.0, 24.0, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, renderType);
            case SPAWN_SPHERE -> buildSmoothSphere(cx, cy, cz, Math.max(1.0, cfg.radiusX), Math.max(1.0, cfg.radiusX), Math.max(1.0, cfg.radiusX), cfg.minY, cfg.maxY, renderType);
            case ELLIPSOID_SPAWN -> buildSmoothSphere(cx, cy, cz, Math.max(1.0, cfg.radiusX), Math.max(1.0, cfg.radiusY), Math.max(1.0, cfg.radiusZ), Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, renderType);
            case SPHERE_BLOCKY -> buildVoxelShape(collectBlockySphere(cx, cy, cz, Math.clamp(cfg.radiusX, 1.0, 48.0)), renderType);
            case CIRCLE -> buildVoxelShape(collectCircle(cx, cy, cz, Math.clamp(cfg.radiusX, 1.0, 64.0), Math.clamp(cfg.height, 1, 64)), renderType);
            case SQUARE -> buildVoxelShape(collectSquare(cx, cy, cz, Math.clamp(cfg.radiusX, 1.0, 64.0), Math.clamp(cfg.height, 1, 64)), renderType);
            case CENTERED_BOX -> buildCenteredBox(cx, cy, cz, Math.max(0.5, cfg.radiusX), Math.max(0.5, cfg.radiusY), Math.max(0.5, cfg.radiusZ), renderType);
            case LINE_BLOCK -> buildVoxelShape(collectLineBlocks(cx, cy, cz, cfg.endX, cfg.endY, cfg.endZ), renderType);
            case CONE -> buildVoxelShape(collectCone(cx, cy, cz, Math.clamp(cfg.radiusX, 1.0, 48.0), Math.clamp(cfg.height, 1, 64)), renderType);
            case PYRAMID -> buildVoxelShape(collectPyramid(cx, cy, cz, Math.clamp(cfg.radiusX, 1.0, 48.0), Math.clamp(cfg.height, 1, 64), PyramidMode.SQUARE), renderType);
            case DIAMOND_PYRAMID -> buildVoxelShape(collectPyramid(cx, cy, cz, Math.clamp(cfg.radiusX, 1.0, 48.0), Math.clamp(cfg.height, 1, 64), PyramidMode.DIAMOND), renderType);
            case OCTAGON_PYRAMID -> buildVoxelShape(collectPyramid(cx, cy, cz, Math.clamp(cfg.radiusX, 1.0, 48.0), Math.clamp(cfg.height, 1, 64), PyramidMode.OCTAGON), renderType);
            case RHOMBUS -> buildVoxelShape(collectRhombus(cx, cy, cz, Math.clamp(cfg.radiusX, 1.0, 40.0), Math.clamp(cfg.height, 2, 64)), renderType);
        };
    }

    private enum PyramidMode {
        SQUARE,
        DIAMOND,
        OCTAGON
    }

    // =========================================================================
    // Smooth Latitude/Longitude Sphere & Ellipsoid (fast even at r = 128)
    // =========================================================================

    private static CompiledGeometry buildSmoothSphere(
        double cx,
        double cy,
        double cz,
        double rx,
        double ry,
        double rz,
        double minY,
        double maxY,
        ShapeRenderType renderType
    ) {
        int latSteps = renderType == ShapeRenderType.INNER_EDGE ? 24 : 18;
        int lonSteps = renderType == ShapeRenderType.INNER_EDGE ? 48 : 36;

        List<Segment> lines = new ArrayList<>();
        List<Quad> quads = new ArrayList<>();

        Vec3[][] grid = new Vec3[latSteps + 1][lonSteps];
        for (int i = 0; i <= latSteps; i++) {
            double phi = -Math.PI / 2.0 + Math.PI * i / latSteps;
            double cosPhi = Math.cos(phi);
            double sinPhi = Math.sin(phi);
            double y = Math.clamp(cy + ry * sinPhi, minY, maxY);
            double effectiveScale = cosPhi;
            if (y != cy + ry * sinPhi && ry > 1.0E-4) {
                double clampedSin = Math.clamp((y - cy) / ry, -1.0, 1.0);
                effectiveScale = Math.sqrt(Math.max(0.0, 1.0 - clampedSin * clampedSin));
            }
            for (int j = 0; j < lonSteps; j++) {
                double theta = 2.0 * Math.PI * j / lonSteps;
                double x = cx + rx * effectiveScale * Math.cos(theta);
                double z = cz + rz * effectiveScale * Math.sin(theta);
                grid[i][j] = new Vec3(x, y, z);
            }
        }

        // Latitude rings
        for (int i = 1; i < latSteps; i++) {
            for (int j = 0; j < lonSteps; j++) {
                Vec3 a = grid[i][j];
                Vec3 b = grid[i][(j + 1) % lonSteps];
                lines.add(new Segment(a, b));
            }
        }
        // Longitude meridians
        int meridianStep = renderType == ShapeRenderType.OUTER_EDGE ? 2 : 1;
        for (int j = 0; j < lonSteps; j += meridianStep) {
            for (int i = 0; i < latSteps; i++) {
                lines.add(new Segment(grid[i][j], grid[i + 1][j]));
            }
        }

        if (renderType == ShapeRenderType.FULL_BLOCK) {
            for (int i = 0; i < latSteps; i++) {
                for (int j = 0; j < lonSteps; j++) {
                    int nextJ = (j + 1) % lonSteps;
                    quads.add(new Quad(grid[i][j], grid[i][nextJ], grid[i + 1][nextJ], grid[i + 1][j]));
                }
            }
        }

        return new CompiledGeometry(lines, quads);
    }

    // =========================================================================
    // Centered Box (exact AABB + optional inner grid)
    // =========================================================================

    private static CompiledGeometry buildCenteredBox(
        double cx,
        double cy,
        double cz,
        double rx,
        double ry,
        double rz,
        ShapeRenderType renderType
    ) {
        double x1 = cx - rx, y1 = cy - ry, z1 = cz - rz;
        double x2 = cx + rx, y2 = cy + ry, z2 = cz + rz;
        List<Segment> lines = new ArrayList<>();
        List<Quad> quads = new ArrayList<>();

        addBoxEdges(lines, x1, y1, z1, x2, y2, z2);
        if (renderType == ShapeRenderType.INNER_EDGE) {
            int step = Math.max(1, (int) Math.ceil(Math.max(rx, Math.max(ry, rz)) / 8.0));
            for (double x = Math.ceil(x1); x < x2; x += step) {
                lines.add(new Segment(new Vec3(x, y1, z1), new Vec3(x, y2, z1)));
                lines.add(new Segment(new Vec3(x, y1, z2), new Vec3(x, y2, z2)));
                lines.add(new Segment(new Vec3(x, y1, z1), new Vec3(x, y1, z2)));
                lines.add(new Segment(new Vec3(x, y2, z1), new Vec3(x, y2, z2)));
            }
            for (double z = Math.ceil(z1); z < z2; z += step) {
                lines.add(new Segment(new Vec3(x1, y1, z), new Vec3(x1, y2, z)));
                lines.add(new Segment(new Vec3(x2, y1, z), new Vec3(x2, y2, z)));
                lines.add(new Segment(new Vec3(x1, y1, z), new Vec3(x2, y1, z)));
                lines.add(new Segment(new Vec3(x1, y2, z), new Vec3(x2, y2, z)));
            }
        }
        if (renderType == ShapeRenderType.FULL_BLOCK) {
            addBoxQuads(quads, x1, y1, z1, x2, y2, z2);
        }
        return new CompiledGeometry(lines, quads);
    }

    // =========================================================================
    // Voxel Shell Collectors (Blocky Sphere, Circle, Square, Line, Cone, Pyramids, Rhombus)
    // =========================================================================

    private static Set<BlockPos> collectBlockySphere(double cx, double cy, double cz, double radius) {
        Set<BlockPos> blocks = new HashSet<>();
        int r = (int) Math.ceil(radius);
        int bx = (int) Math.floor(cx);
        int by = (int) Math.floor(cy);
        int bz = (int) Math.floor(cz);
        double rSq = radius * radius;
        double innerRSq = Math.max(0.0, (radius - 1.15) * (radius - 1.15));

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double xzSq = dx * dx + dz * dz;
                if (xzSq > rSq) {
                    continue;
                }
                int maxDy = (int) Math.floor(Math.sqrt(rSq - xzSq));
                for (int dy = -maxDy; dy <= maxDy; dy++) {
                    double dSq = xzSq + dy * dy;
                    if (dSq <= rSq && dSq >= innerRSq) {
                        blocks.add(new BlockPos(bx + dx, by + dy, bz + dz));
                        if (blocks.size() >= MAX_VOXEL_SHELL_BLOCKS) {
                            return blocks;
                        }
                    }
                }
            }
        }
        return blocks;
    }

    private static Set<BlockPos> collectCircle(double cx, double cy, double cz, double radius, int height) {
        Set<BlockPos> blocks = new HashSet<>();
        int r = (int) Math.ceil(radius);
        int bx = (int) Math.floor(cx);
        int by = (int) Math.floor(cy);
        int bz = (int) Math.floor(cz);
        double rSq = radius * radius;
        double innerRSq = Math.max(0.0, (radius - 1.15) * (radius - 1.15));

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double dSq = dx * dx + dz * dz;
                if (dSq <= rSq && dSq >= innerRSq) {
                    for (int dy = 0; dy < height; dy++) {
                        blocks.add(new BlockPos(bx + dx, by + dy, bz + dz));
                        if (blocks.size() >= MAX_VOXEL_SHELL_BLOCKS) {
                            return blocks;
                        }
                    }
                }
            }
        }
        return blocks;
    }

    private static Set<BlockPos> collectSquare(double cx, double cy, double cz, double radius, int height) {
        Set<BlockPos> blocks = new HashSet<>();
        int r = Math.max(1, (int) Math.round(radius));
        int bx = (int) Math.floor(cx);
        int by = (int) Math.floor(cy);
        int bz = (int) Math.floor(cz);

        for (int dy = 0; dy < height; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                blocks.add(new BlockPos(bx + dx, by + dy, bz - r));
                blocks.add(new BlockPos(bx + dx, by + dy, bz + r));
            }
            for (int dz = -r + 1; dz < r; dz++) {
                blocks.add(new BlockPos(bx - r, by + dy, bz + dz));
                blocks.add(new BlockPos(bx + r, by + dy, bz + dz));
            }
            if (blocks.size() >= MAX_VOXEL_SHELL_BLOCKS) {
                return blocks;
            }
        }
        return blocks;
    }

    private static Set<BlockPos> collectLineBlocks(double x1, double y1, double z1, double x2, double y2, double z2) {
        Set<BlockPos> blocks = new HashSet<>();
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dz = z2 - z1;
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) * 2.0));
        steps = Math.min(steps, MAX_VOXEL_SHELL_BLOCKS);
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            blocks.add(BlockPos.containing(x1 + dx * t, y1 + dy * t, z1 + dz * t));
        }
        return blocks;
    }

    private static Set<BlockPos> collectCone(double cx, double cy, double cz, double baseRadius, int height) {
        Set<BlockPos> blocks = new HashSet<>();
        int bx = (int) Math.floor(cx);
        int by = (int) Math.floor(cy);
        int bz = (int) Math.floor(cz);
        int h = Math.max(1, height);

        for (int dy = 0; dy < h; dy++) {
            double frac = 1.0 - (double) dy / h;
            double r = baseRadius * frac;
            int ir = (int) Math.ceil(r);
            double rSq = r * r;
            double innerRSq = Math.max(0.0, (r - 1.15) * (r - 1.15));
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    double dSq = dx * dx + dz * dz;
                    if (dSq <= rSq && (dy == 0 || dSq >= innerRSq || r <= 1.2)) {
                        blocks.add(new BlockPos(bx + dx, by + dy, bz + dz));
                        if (blocks.size() >= MAX_VOXEL_SHELL_BLOCKS) {
                            return blocks;
                        }
                    }
                }
            }
        }
        return blocks;
    }

    private static Set<BlockPos> collectPyramid(double cx, double cy, double cz, double baseRadius, int height, PyramidMode mode) {
        Set<BlockPos> blocks = new HashSet<>();
        int bx = (int) Math.floor(cx);
        int by = (int) Math.floor(cy);
        int bz = (int) Math.floor(cz);
        int h = Math.max(1, height);

        for (int dy = 0; dy < h; dy++) {
            double frac = 1.0 - (double) dy / h;
            double r = baseRadius * frac;
            int ir = (int) Math.ceil(r);
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    int ax = Math.abs(dx);
                    int az = Math.abs(dz);
                    boolean inside;
                    boolean onEdge;
                    switch (mode) {
                        case SQUARE -> {
                            int maxA = Math.max(ax, az);
                            inside = maxA <= r;
                            onEdge = maxA >= r - 1.0;
                        }
                        case DIAMOND -> {
                            int manhattan = ax + az;
                            inside = manhattan <= r;
                            onEdge = manhattan >= r - 1.0;
                        }
                        case OCTAGON -> {
                            double octDist = Math.max(Math.max(ax, az), (ax + az) / 1.41421356);
                            inside = octDist <= r;
                            onEdge = octDist >= r - 1.1;
                        }
                        default -> {
                            inside = false;
                            onEdge = false;
                        }
                    }
                    if (inside && (onEdge || r <= 1.0)) {
                        blocks.add(new BlockPos(bx + dx, by + dy, bz + dz));
                        if (blocks.size() >= MAX_VOXEL_SHELL_BLOCKS) {
                            return blocks;
                        }
                    }
                }
            }
        }
        return blocks;
    }

    private static Set<BlockPos> collectRhombus(double cx, double cy, double cz, double radius, int height) {
        Set<BlockPos> blocks = new HashSet<>();
        int bx = (int) Math.floor(cx);
        int by = (int) Math.floor(cy);
        int bz = (int) Math.floor(cz);
        int halfH = Math.max(1, height / 2);

        for (int dy = -halfH; dy <= halfH; dy++) {
            double frac = 1.0 - Math.abs((double) dy) / (halfH + 0.5);
            double r = radius * frac;
            int ir = (int) Math.ceil(r);
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    int manhattan = Math.abs(dx) + Math.abs(dz);
                    if (manhattan <= r && (manhattan >= r - 1.0 || r <= 1.0)) {
                        blocks.add(new BlockPos(bx + dx, by + dy, bz + dz));
                        if (blocks.size() >= MAX_VOXEL_SHELL_BLOCKS) {
                            return blocks;
                        }
                    }
                }
            }
        }
        return blocks;
    }

    // =========================================================================
    // Voxel Set -> Outer / Inner / Full Block Geometry (with AnvilLib OutlineUtil)
    // =========================================================================

    private static CompiledGeometry buildVoxelShape(@NotNull Set<BlockPos> blocks, @NotNull ShapeRenderType renderType) {
        if (blocks.isEmpty()) {
            return CompiledGeometry.EMPTY;
        }
        List<Segment> lines = new ArrayList<>();
        List<Quad> quads = new ArrayList<>();

        if (renderType == ShapeRenderType.OUTER_EDGE && blocks.size() <= 1500) {
            List<AABB> aabbs = new ArrayList<>(blocks.size());
            for (BlockPos pos : blocks) {
                aabbs.add(new AABB(pos));
            }
            for (Line line : RGWorldRenderHelper.extractMergedOutline(aabbs)) {
                lines.add(new Segment(line.start(), line.end()));
            }
            return new CompiledGeometry(lines, quads);
        }

        for (BlockPos pos : blocks) {
            double x1 = pos.getX(), y1 = pos.getY(), z1 = pos.getZ();
            double x2 = x1 + 1.0, y2 = y1 + 1.0, z2 = z1 + 1.0;

            boolean nPosX = blocks.contains(pos.east());
            boolean nNegX = blocks.contains(pos.west());
            boolean nPosY = blocks.contains(pos.above());
            boolean nNegY = blocks.contains(pos.below());
            boolean nPosZ = blocks.contains(pos.south());
            boolean nNegZ = blocks.contains(pos.north());

            if (renderType == ShapeRenderType.INNER_EDGE) {
                addBoxEdges(lines, x1, y1, z1, x2, y2, z2);
            } else {
                // Exposed silhouette edges only
                if (!nNegY || !nNegZ) lines.add(new Segment(new Vec3(x1, y1, z1), new Vec3(x2, y1, z1)));
                if (!nNegY || !nPosZ) lines.add(new Segment(new Vec3(x1, y1, z2), new Vec3(x2, y1, z2)));
                if (!nPosY || !nNegZ) lines.add(new Segment(new Vec3(x1, y2, z1), new Vec3(x2, y2, z1)));
                if (!nPosY || !nPosZ) lines.add(new Segment(new Vec3(x1, y2, z2), new Vec3(x2, y2, z2)));

                if (!nNegY || !nNegX) lines.add(new Segment(new Vec3(x1, y1, z1), new Vec3(x1, y1, z2)));
                if (!nNegY || !nPosX) lines.add(new Segment(new Vec3(x2, y1, z1), new Vec3(x2, y1, z2)));
                if (!nPosY || !nNegX) lines.add(new Segment(new Vec3(x1, y2, z1), new Vec3(x1, y2, z2)));
                if (!nPosY || !nPosX) lines.add(new Segment(new Vec3(x2, y2, z1), new Vec3(x2, y2, z2)));

                if (!nNegX || !nNegZ) lines.add(new Segment(new Vec3(x1, y1, z1), new Vec3(x1, y2, z1)));
                if (!nPosX || !nNegZ) lines.add(new Segment(new Vec3(x2, y1, z1), new Vec3(x2, y2, z1)));
                if (!nNegX || !nPosZ) lines.add(new Segment(new Vec3(x1, y1, z2), new Vec3(x1, y2, z2)));
                if (!nPosX || !nPosZ) lines.add(new Segment(new Vec3(x2, y1, z2), new Vec3(x2, y2, z2)));
            }

            if (renderType == ShapeRenderType.FULL_BLOCK) {
                if (!nNegY) quads.add(new Quad(new Vec3(x1, y1, z1), new Vec3(x2, y1, z1), new Vec3(x2, y1, z2), new Vec3(x1, y1, z2)));
                if (!nPosY) quads.add(new Quad(new Vec3(x1, y2, z2), new Vec3(x2, y2, z2), new Vec3(x2, y2, z1), new Vec3(x1, y2, z1)));
                if (!nNegZ) quads.add(new Quad(new Vec3(x1, y1, z1), new Vec3(x1, y2, z1), new Vec3(x2, y2, z1), new Vec3(x2, y1, z1)));
                if (!nPosZ) quads.add(new Quad(new Vec3(x2, y1, z2), new Vec3(x2, y2, z2), new Vec3(x1, y2, z2), new Vec3(x1, y1, z2)));
                if (!nNegX) quads.add(new Quad(new Vec3(x1, y1, z2), new Vec3(x1, y2, z2), new Vec3(x1, y2, z1), new Vec3(x1, y1, z1)));
                if (!nPosX) quads.add(new Quad(new Vec3(x2, y1, z1), new Vec3(x2, y2, z1), new Vec3(x2, y2, z2), new Vec3(x2, y1, z2)));
            }
        }
        return new CompiledGeometry(lines, quads);
    }

    private static void addBoxEdges(List<Segment> lines, double x1, double y1, double z1, double x2, double y2, double z2) {
        lines.add(new Segment(new Vec3(x1, y1, z1), new Vec3(x2, y1, z1)));
        lines.add(new Segment(new Vec3(x2, y1, z1), new Vec3(x2, y1, z2)));
        lines.add(new Segment(new Vec3(x2, y1, z2), new Vec3(x1, y1, z2)));
        lines.add(new Segment(new Vec3(x1, y1, z2), new Vec3(x1, y1, z1)));

        lines.add(new Segment(new Vec3(x1, y2, z1), new Vec3(x2, y2, z1)));
        lines.add(new Segment(new Vec3(x2, y2, z1), new Vec3(x2, y2, z2)));
        lines.add(new Segment(new Vec3(x2, y2, z2), new Vec3(x1, y2, z2)));
        lines.add(new Segment(new Vec3(x1, y2, z2), new Vec3(x1, y2, z1)));

        lines.add(new Segment(new Vec3(x1, y1, z1), new Vec3(x1, y2, z1)));
        lines.add(new Segment(new Vec3(x2, y1, z1), new Vec3(x2, y2, z1)));
        lines.add(new Segment(new Vec3(x2, y1, z2), new Vec3(x2, y2, z2)));
        lines.add(new Segment(new Vec3(x1, y1, z2), new Vec3(x1, y2, z2)));
    }

    private static void addBoxQuads(List<Quad> quads, double x1, double y1, double z1, double x2, double y2, double z2) {
        quads.add(new Quad(new Vec3(x1, y1, z1), new Vec3(x2, y1, z1), new Vec3(x2, y1, z2), new Vec3(x1, y1, z2)));
        quads.add(new Quad(new Vec3(x1, y2, z2), new Vec3(x2, y2, z2), new Vec3(x2, y2, z1), new Vec3(x1, y2, z1)));
        quads.add(new Quad(new Vec3(x1, y1, z1), new Vec3(x1, y2, z1), new Vec3(x2, y2, z1), new Vec3(x2, y1, z1)));
        quads.add(new Quad(new Vec3(x2, y1, z2), new Vec3(x2, y2, z2), new Vec3(x1, y2, z2), new Vec3(x1, y1, z2)));
        quads.add(new Quad(new Vec3(x1, y1, z2), new Vec3(x1, y2, z2), new Vec3(x1, y2, z1), new Vec3(x1, y1, z1)));
        quads.add(new Quad(new Vec3(x2, y1, z1), new Vec3(x2, y2, z1), new Vec3(x2, y2, z2), new Vec3(x2, y1, z2)));
    }
}
