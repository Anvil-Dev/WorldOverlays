package dev.anvilcraft.rg.overlays.data;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Immutable client-side snapshot of a world structure's main bounding box and piece boxes.
 */
public record StructureBoxData(
    @NotNull String structureId,
    @NotNull BoundingBox mainBox,
    @NotNull List<BoundingBox> pieces
) {
}
