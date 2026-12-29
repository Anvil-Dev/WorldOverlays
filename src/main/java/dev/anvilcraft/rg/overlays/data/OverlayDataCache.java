package dev.anvilcraft.rg.overlays.data;

import dev.anvilcraft.rg.overlays.WorldOverlaysRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;

/**
 * Client-side cache for world metadata (seed, spawn position, fixed random-tick anchor),
 * structure bounding boxes, and villager server-side brain details.
 */
public final class OverlayDataCache {
    private static @Nullable Long syncedSeed = null;
    private static @Nullable BlockPos syncedSpawnPos = null;
    private static @Nullable ResourceKey<Level> syncedDimension = null;
    private static @Nullable Vec3 fixedRandomTickAnchor = null;
    private static @Nullable ResourceKey<Level> fixedRandomTickDimension = null;

    private static volatile List<StructureBoxData> structures = List.of();
    private static volatile Map<UUID, VillagerExtraInfo> villagerInfoMap = Map.of();

    private static int tickCounter = 0;

    private OverlayDataCache() {
    }

    public static void clear() {
        syncedSeed = null;
        syncedSpawnPos = null;
        syncedDimension = null;
        fixedRandomTickAnchor = null;
        fixedRandomTickDimension = null;
        structures = List.of();
        villagerInfoMap = Map.of();
        tickCounter = 0;
    }

    public static void setSyncedWorldInfo(long seed, @NotNull BlockPos spawnPos, @NotNull ResourceKey<Level> dimension) {
        syncedSeed = seed != 0L ? seed : null;
        syncedSpawnPos = spawnPos.immutable();
        syncedDimension = dimension;
    }

    public static void setSyncedStructures(@NotNull List<StructureBoxData> boxes) {
        structures = List.copyOf(boxes);
    }

    public static @NotNull List<StructureBoxData> getStructures() {
        return structures;
    }

    public static @Nullable VillagerExtraInfo getVillagerExtra(@NotNull UUID uuid) {
        return villagerInfoMap.get(uuid);
    }

    public static @Nullable Vec3 getFixedRandomTickAnchor() {
        return fixedRandomTickAnchor;
    }

    public static @Nullable Vec3 getFixedRandomTickAnchor(@NotNull ResourceKey<Level> dimension) {
        if (fixedRandomTickAnchor != null && dimension.equals(fixedRandomTickDimension)) {
            return fixedRandomTickAnchor;
        }
        return null;
    }

    public static void setFixedRandomTickAnchor(@Nullable Vec3 pos, @Nullable ResourceKey<Level> dimension) {
        fixedRandomTickAnchor = pos;
        fixedRandomTickDimension = pos != null ? dimension : null;
    }

    /**
     * Resolves the world seed to use for slime chunk calculations:
     * 1. Manual override in {@link WorldOverlaysRules#slimeChunkSeed} if numeric.
     * 2. Synced server seed (from WorldOverlays server packet).
     * 3. Integrated singleplayer server seed.
     */
    public static @NotNull OptionalLong resolveWorldSeed() {
        String configured = WorldOverlaysRules.slimeChunkSeed;
        if (configured != null && !configured.isBlank() && !"auto".equalsIgnoreCase(configured.trim())) {
            try {
                return OptionalLong.of(Long.parseLong(configured.trim()));
            } catch (NumberFormatException ignored) {
                return OptionalLong.of(configured.trim().hashCode());
            }
        }
        if (syncedSeed != null) {
            return OptionalLong.of(syncedSeed);
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            return OptionalLong.of(server.overworld().getSeed());
        }
        return OptionalLong.empty();
    }

    /**
     * Resolves the world spawn position from synced server data or the client level's respawn data.
     */
    public static @NotNull BlockPos resolveWorldSpawnPos(@NotNull ClientLevel level) {
        if (syncedSpawnPos != null && level.dimension().equals(syncedDimension)) {
            return syncedSpawnPos;
        }
        return level.getLevelData().getRespawnData().pos();
    }

    /**
     * Refreshes integrated-server structure boxes and villager brain info periodically on client tick.
     */
    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (++tickCounter < 20) {
            return;
        }
        tickCounter = 0;

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        ResourceKey<Level> dim = mc.level.dimension();
        BlockPos playerPos = mc.player.blockPosition();
        boolean needStructures = WorldOverlaysRules.overlaysEnabled && WorldOverlaysRules.overlayStructures;
        boolean needVillagers = WorldOverlaysRules.overlaysEnabled && WorldOverlaysRules.overlayVillagerInfo;
        int structRange = WorldOverlaysRules.structureRenderRange;
        int villagerRange = WorldOverlaysRules.villagerInfoRange;

        if (!needStructures && !needVillagers) {
            return;
        }

        server.execute(() -> {
            ServerLevel serverLevel = server.getLevel(dim);
            if (serverLevel == null) {
                return;
            }
            if (needStructures) {
                structures = collectStructuresInRange(serverLevel, playerPos, structRange);
            }
            if (needVillagers) {
                villagerInfoMap = collectVillagerExtraInfo(serverLevel, playerPos, villagerRange);
            }
        });
    }

    public static @NotNull List<StructureBoxData> collectStructuresInRange(
        @NotNull ServerLevel serverLevel,
        @NotNull BlockPos center,
        int rangeBlocks
    ) {
        int chunkRadius = Math.clamp((rangeBlocks + 15) / 16, 1, 24);
        int centerCx = center.getX() >> 4;
        int centerCz = center.getZ() >> 4;
        Registry<Structure> structureRegistry = serverLevel.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        Set<StructureStart> seen = new HashSet<>();
        List<StructureBoxData> result = new ArrayList<>();

        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                int cx = centerCx + dx;
                int cz = centerCz + dz;
                if (!serverLevel.hasChunk(cx, cz)) {
                    continue;
                }
                LevelChunk chunk = serverLevel.getChunk(cx, cz);
                for (Map.Entry<Structure, StructureStart> entry : chunk.getAllStarts().entrySet()) {
                    StructureStart start = entry.getValue();
                    if (start == null || start.getPieces().isEmpty() || !seen.add(start)) {
                        continue;
                    }
                    BoundingBox mainBox = start.getBoundingBox();
                    Identifier key = structureRegistry.getKey(entry.getKey());
                    String name = key != null ? key.toString() : "unknown";
                    List<BoundingBox> pieces = new ArrayList<>();
                    for (StructurePiece piece : start.getPieces()) {
                        pieces.add(piece.getBoundingBox());
                    }
                    result.add(new StructureBoxData(name, mainBox, Collections.unmodifiableList(pieces)));
                }
            }
        }
        return result;
    }

    private static @NotNull Map<UUID, VillagerExtraInfo> collectVillagerExtraInfo(
        @NotNull ServerLevel serverLevel,
        @NotNull BlockPos center,
        int rangeBlocks
    ) {
        AABB box = new AABB(center).inflate(rangeBlocks);
        List<Villager> villagers = serverLevel.getEntitiesOfClass(Villager.class, box);
        if (villagers.isEmpty()) {
            return Map.of();
        }
        Map<UUID, VillagerExtraInfo> map = new HashMap<>();
        for (Villager villager : villagers) {
            BlockPos homePos = villager.getBrain().getMemory(MemoryModuleType.HOME)
                .filter(gp -> gp.dimension().equals(serverLevel.dimension()))
                .map(GlobalPos::pos)
                .orElse(null);
            BlockPos jobPos = villager.getBrain().getMemory(MemoryModuleType.JOB_SITE)
                .filter(gp -> gp.dimension().equals(serverLevel.dimension()))
                .map(GlobalPos::pos)
                .orElse(null);
            int xp = villager.getVillagerXp();
            map.put(villager.getUUID(), new VillagerExtraInfo(homePos, jobPos, xp));
        }
        return map;
    }

    public record VillagerExtraInfo(
        @Nullable BlockPos homeBedPos,
        @Nullable BlockPos jobSitePos,
        int villagerXp
    ) {
    }
}
