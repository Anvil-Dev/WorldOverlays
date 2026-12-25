package dev.anvilcraft.rg.overlays;

import dev.anvilcraft.rg.api.RGEnvironment;
import dev.anvilcraft.rg.api.Rule;
import dev.anvilcraft.rg.api.client.RGClientRules;

@RGClientRules(WorldOverlays.MODID)
public class WorldOverlaysRules {
    // =========================================================================
    // Category: overlays (Master & Individual 3D Overlay Toggles)
    // =========================================================================

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlaysEnabled = true;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlayLightLevel = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlaySlimeChunks = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlaySpawnChunksReal = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlaySpawnChunksPlayer = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlayRandomTickFixed = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlayRandomTickPlayer = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlayRegionFile = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlayChunkGrid = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlaySubchunkGrid = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlayBlockGrid = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlayBiomeBorder = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlaySpawnableColumnHeights = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlayBeaconRange = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlayConduitRange = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlayLightningRodRange = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlayStructures = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlays"})
    public static boolean overlayVillagerInfo = false;

    // =========================================================================
    // Category: overlay_settings (Ranges, Thresholds, Seed, Render Options)
    // =========================================================================

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"}, min = "4", max = "48")
    public static int lightLevelRange = 16;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"}, min = "0", max = "15")
    public static int lightLevelBlockThreshold = 0;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"}, min = "0", max = "15")
    public static int lightLevelSkyThreshold = 7;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"})
    public static boolean lightLevelShowSafe = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"})
    public static boolean lightLevelShowNumbers = true;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"})
    public static String slimeChunkSeed = "auto";

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"}, min = "2", max = "24")
    public static int slimeChunkRange = 8;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"}, min = "-64", max = "320")
    public static int slimeChunkMinY = -64;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"}, min = "-64", max = "320")
    public static int slimeChunkMaxY = 40;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"}, min = "1", max = "16")
    public static int spawnChunkRadius = 2;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"}, min = "1", max = "4")
    public static int regionFileRange = 1;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"}, min = "1", max = "12")
    public static int chunkGridRange = 4;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"}, min = "4", max = "32")
    public static int blockGridRange = 12;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"}, min = "8", max = "64")
    public static int biomeBorderRange = 24;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"}, min = "4", max = "48")
    public static int spawnableColumnRange = 16;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"}, min = "16", max = "160")
    public static int rangeOverlayScanRadius = 96;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"}, min = "32", max = "512")
    public static int structureRenderRange = 192;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"}, min = "8", max = "96")
    public static int villagerInfoRange = 32;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"}, min = "1.0", max = "6.0")
    public static float overlayLineWidth = 2.0F;

    @Rule(env = RGEnvironment.CLIENT, categories = {"overlay_settings"})
    public static boolean overlayRenderFilledFaces = true;

    // =========================================================================
    // Category: colors (ARGB Hex Colors)
    // =========================================================================

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorLightAlwaysSpawn = "#E0FF3333";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorLightNightSpawn = "#E0FFCC22";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorLightSafe = "#B033EE66";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorSlimeChunk = "#CC44EE66";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorSpawnChunksReal = "#CC33CCFF";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorSpawnChunksPlayer = "#CCFF8833";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorRandomTickFixed = "#CCEE44EE";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorRandomTickPlayer = "#CC55FFAA";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorRegionFile = "#CCFF5533";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorChunkGrid = "#AA44AAFF";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorBlockGrid = "#88FFFFFF";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorBiomeBorder = "#CCFFDD44";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorSpawnableColumn = "#CCAA66FF";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorBeaconRange = "#CC44FFEE";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorConduitRange = "#CC3399FF";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorLightningRodRange = "#CCFFEE33";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorStructureMain = "#DDFF7722";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorStructurePiece = "#AA44DDFF";

    @Rule(env = RGEnvironment.CLIENT, categories = {"colors"})
    public static String colorVillagerInfo = "#CC66FF88";

    // =========================================================================
    // Category: shapes (3D Shape Renderer Settings)
    // =========================================================================

    @Rule(env = RGEnvironment.CLIENT, categories = {"shapes"})
    public static boolean shapesEnabled = true;

    @Rule(env = RGEnvironment.CLIENT, categories = {"shapes"}, min = "1.0", max = "6.0")
    public static float shapeLineWidth = 2.0F;

    @Rule(env = RGEnvironment.CLIENT, categories = {"shapes"})
    public static boolean shapeRenderFilled = true;

    // =========================================================================
    // Category: debug_renderers (Vanilla Debug Visualization Toggles)
    // =========================================================================

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugChunkBorders = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugEntityHitboxes = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugCollisionBoxes = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugSupportingBlocks = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugBlockLight = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugSkyLight = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugSkyLightSections = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugHeightmap = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugWaterLevels = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugSolidFaces = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugServerChunks = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugChunkOctree = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugPathfinding = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugPoi = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugBrain = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugVillageSections = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugRaids = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugBees = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugBreeze = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugGoalSelector = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugStructures = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugNeighborsUpdate = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugGameEventListeners = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"debug_renderers"})
    public static boolean debugEntityBlockIntersection = false;
}
