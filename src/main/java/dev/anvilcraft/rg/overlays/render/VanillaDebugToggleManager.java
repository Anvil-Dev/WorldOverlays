package dev.anvilcraft.rg.overlays.render;

import dev.anvilcraft.rg.api.RGRule;
import dev.anvilcraft.rg.api.event.RGRuleChangeEvent;
import dev.anvilcraft.rg.overlays.WorldOverlays;
import dev.anvilcraft.rg.overlays.WorldOverlaysRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.BeeDebugRenderer;
import net.minecraft.client.renderer.debug.BrainDebugRenderer;
import net.minecraft.client.renderer.debug.BreezeDebugRenderer;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.client.renderer.debug.EntityBlockIntersectionDebugRenderer;
import net.minecraft.client.renderer.debug.GameEventListenerRenderer;
import net.minecraft.client.renderer.debug.GoalSelectorDebugRenderer;
import net.minecraft.client.renderer.debug.NeighborsUpdateRenderer;
import net.minecraft.client.renderer.debug.PathfindingRenderer;
import net.minecraft.client.renderer.debug.PoiDebugRenderer;
import net.minecraft.client.renderer.debug.RaidDebugRenderer;
import net.minecraft.client.renderer.debug.StructureRenderer;
import net.minecraft.client.renderer.debug.VillageSectionsDebugRenderer;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.debug.DebugValueAccess;
import net.neoforged.neoforge.client.event.RegisterDebugRenderersEvent;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Zero-Mixin bridge for Vanilla Debug Renderer Toggles and 3D Billboard Labels:
 * <ul>
 *     <li>Syncs {@link DebugScreenEntries}-driven debug overlays with {@code Minecraft.debugEntries}.</li>
 *     <li>Delegates {@code SharedConstants.DEBUG_*} debug renderers via NeoForge's {@link RegisterDebugRenderersEvent}.</li>
 *     <li>Emits {@link OverlayBillboardCache} labels via Minecraft's native {@link Gizmos#billboardText}.</li>
 * </ul>
 */
public final class VanillaDebugToggleManager {
    private static final Set<ResourceKey<DebugScreenEntry>> MANAGED_ENABLED = new HashSet<>();
    private static final Map<String, ResourceKey<DebugScreenEntry>> DEBUG_ENTRY_RULES = Map.ofEntries(
        Map.entry("debug_chunk_borders", DebugScreenEntries.CHUNK_BORDERS),
        Map.entry("debug_entity_hitboxes", DebugScreenEntries.ENTITY_HITBOXES),
        Map.entry("debug_collision_boxes", DebugScreenEntries.VISUALIZE_COLLISION_BOXES),
        Map.entry("debug_supporting_blocks", DebugScreenEntries.VISUALIZE_ENTITY_SUPPORTING_BLOCKS),
        Map.entry("debug_block_light", DebugScreenEntries.VISUALIZE_BLOCK_LIGHT_LEVELS),
        Map.entry("debug_sky_light", DebugScreenEntries.VISUALIZE_SKY_LIGHT_LEVELS),
        Map.entry("debug_sky_light_sections", DebugScreenEntries.VISUALIZE_SKY_LIGHT_SECTIONS),
        Map.entry("debug_heightmap", DebugScreenEntries.VISUALIZE_HEIGHTMAP),
        Map.entry("debug_water_levels", DebugScreenEntries.VISUALIZE_WATER_LEVELS),
        Map.entry("debug_solid_faces", DebugScreenEntries.VISUALIZE_SOLID_FACES),
        Map.entry("debug_server_chunks", DebugScreenEntries.VISUALIZE_CHUNKS_ON_SERVER),
        Map.entry("debug_chunk_octree", DebugScreenEntries.CHUNK_SECTION_OCTREE)
    );

    private VanillaDebugToggleManager() {
    }

    /**
     * Syncs a single debug-entry rule immediately when toggled in {@code RGConfigScreen} or via hotkey.
     */
    public static void onClientRuleChange(@NotNull RGRuleChangeEvent.Client<?> event) {
        RGRule<?> rule = event.getRule();
        if (!WorldOverlays.MODID.equals(rule.namespace())) {
            return;
        }
        ResourceKey<DebugScreenEntry> entry = DEBUG_ENTRY_RULES.get(rule.serialize());
        if (entry != null && event.getNewValue() instanceof Boolean enabled) {
            applyDebugEntry(entry, enabled);
        }
    }

    /**
     * Applies all configured debug-entry toggles to {@code Minecraft.debugEntries}.
     */
    public static void syncAllDebugEntries() {
        applyDebugEntry(DebugScreenEntries.CHUNK_BORDERS, WorldOverlaysRules.debugChunkBorders);
        applyDebugEntry(DebugScreenEntries.ENTITY_HITBOXES, WorldOverlaysRules.debugEntityHitboxes);
        applyDebugEntry(DebugScreenEntries.VISUALIZE_COLLISION_BOXES, WorldOverlaysRules.debugCollisionBoxes);
        applyDebugEntry(DebugScreenEntries.VISUALIZE_ENTITY_SUPPORTING_BLOCKS, WorldOverlaysRules.debugSupportingBlocks);
        applyDebugEntry(DebugScreenEntries.VISUALIZE_BLOCK_LIGHT_LEVELS, WorldOverlaysRules.debugBlockLight);
        applyDebugEntry(DebugScreenEntries.VISUALIZE_SKY_LIGHT_LEVELS, WorldOverlaysRules.debugSkyLight);
        applyDebugEntry(DebugScreenEntries.VISUALIZE_SKY_LIGHT_SECTIONS, WorldOverlaysRules.debugSkyLightSections);
        applyDebugEntry(DebugScreenEntries.VISUALIZE_HEIGHTMAP, WorldOverlaysRules.debugHeightmap);
        applyDebugEntry(DebugScreenEntries.VISUALIZE_WATER_LEVELS, WorldOverlaysRules.debugWaterLevels);
        applyDebugEntry(DebugScreenEntries.VISUALIZE_SOLID_FACES, WorldOverlaysRules.debugSolidFaces);
        applyDebugEntry(DebugScreenEntries.VISUALIZE_CHUNKS_ON_SERVER, WorldOverlaysRules.debugServerChunks);
        applyDebugEntry(DebugScreenEntries.CHUNK_SECTION_OCTREE, WorldOverlaysRules.debugChunkOctree);
    }

    private static void applyDebugEntry(ResourceKey<DebugScreenEntry> entry, boolean enabled) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.debugEntries == null) {
            return;
        }
        if (enabled) {
            MANAGED_ENABLED.add(entry);
            if (mc.debugEntries.getStatus(entry) != DebugScreenEntryStatus.ALWAYS_ON) {
                mc.debugEntries.setStatus(entry, DebugScreenEntryStatus.ALWAYS_ON);
            }
        } else if (MANAGED_ENABLED.remove(entry)) {
            if (mc.debugEntries.getStatus(entry) != DebugScreenEntryStatus.NEVER) {
                mc.debugEntries.setStatus(entry, DebugScreenEntryStatus.NEVER);
            }
        }
    }

    /**
     * Registers WorldOverlays' delegating debug renderer and 3D billboard text emitter
     * on NeoForge's {@link RegisterDebugRenderersEvent}.
     */
    public static void onRegisterDebugRenderers(@NotNull RegisterDebugRenderersEvent event) {
        event.register(DelegatingDebugRenderer::new);
    }

    private static final class DelegatingDebugRenderer implements DebugRenderer.SimpleDebugRenderer {
        private final PathfindingRenderer pathfinding = new PathfindingRenderer();
        private final BrainDebugRenderer brain;
        private final PoiDebugRenderer poi;
        private final VillageSectionsDebugRenderer villageSections = new VillageSectionsDebugRenderer();
        private final RaidDebugRenderer raids;
        private final BeeDebugRenderer bees;
        private final BreezeDebugRenderer breeze;
        private final GoalSelectorDebugRenderer goalSelector;
        private final StructureRenderer structures = new StructureRenderer();
        private final NeighborsUpdateRenderer neighborsUpdate = new NeighborsUpdateRenderer();
        private final GameEventListenerRenderer gameEventListeners = new GameEventListenerRenderer();
        private final EntityBlockIntersectionDebugRenderer entityBlockIntersection = new EntityBlockIntersectionDebugRenderer();

        private DelegatingDebugRenderer(Minecraft minecraft) {
            this.brain = new BrainDebugRenderer(minecraft);
            this.poi = new PoiDebugRenderer(this.brain);
            this.raids = new RaidDebugRenderer(minecraft);
            this.bees = new BeeDebugRenderer(minecraft);
            this.breeze = new BreezeDebugRenderer(minecraft);
            this.goalSelector = new GoalSelectorDebugRenderer(minecraft);
        }

        @Override
        public void emitGizmos(
            double camX,
            double camY,
            double camZ,
            DebugValueAccess debugValues,
            Frustum frustum,
            float partialTicks
        ) {
            // 1. Emit 3D billboard labels collected by WorldOverlays (Light Level numbers, Villager Info, Structures)
            for (OverlayBillboardCache.Label label : OverlayBillboardCache.getLabels()) {
                Gizmos.billboardText(
                    label.text(),
                    label.pos(),
                    TextGizmo.Style.forColorAndCentered(label.argb()).withScale(label.scale())
                ).setAlwaysOnTop();
            }

            // 2. Emit enabled vanilla debug renderers (zero Mixins!)
            if (WorldOverlaysRules.debugPathfinding) {
                this.pathfinding.emitGizmos(camX, camY, camZ, debugValues, frustum, partialTicks);
            }
            if (WorldOverlaysRules.debugPoi) {
                this.poi.emitGizmos(camX, camY, camZ, debugValues, frustum, partialTicks);
            }
            if (WorldOverlaysRules.debugBrain) {
                this.brain.emitGizmos(camX, camY, camZ, debugValues, frustum, partialTicks);
            }
            if (WorldOverlaysRules.debugVillageSections) {
                this.villageSections.emitGizmos(camX, camY, camZ, debugValues, frustum, partialTicks);
            }
            if (WorldOverlaysRules.debugRaids) {
                this.raids.emitGizmos(camX, camY, camZ, debugValues, frustum, partialTicks);
            }
            if (WorldOverlaysRules.debugBees) {
                this.bees.emitGizmos(camX, camY, camZ, debugValues, frustum, partialTicks);
            }
            if (WorldOverlaysRules.debugBreeze) {
                this.breeze.emitGizmos(camX, camY, camZ, debugValues, frustum, partialTicks);
            }
            if (WorldOverlaysRules.debugGoalSelector) {
                this.goalSelector.emitGizmos(camX, camY, camZ, debugValues, frustum, partialTicks);
            }
            if (WorldOverlaysRules.debugStructures) {
                this.structures.emitGizmos(camX, camY, camZ, debugValues, frustum, partialTicks);
            }
            if (WorldOverlaysRules.debugNeighborsUpdate) {
                this.neighborsUpdate.emitGizmos(camX, camY, camZ, debugValues, frustum, partialTicks);
            }
            if (WorldOverlaysRules.debugGameEventListeners) {
                this.gameEventListeners.emitGizmos(camX, camY, camZ, debugValues, frustum, partialTicks);
            }
            if (WorldOverlaysRules.debugEntityBlockIntersection) {
                this.entityBlockIntersection.emitGizmos(camX, camY, camZ, debugValues, frustum, partialTicks);
            }
        }
    }
}
