package dev.anvilcraft.rg.overlays.network;

import dev.anvilcraft.rg.overlays.data.OverlayDataCache;
import dev.anvilcraft.rg.overlays.data.StructureBoxData;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Optional client-server networking for WorldOverlays (safe when installed client-only).
 */
public final class WorldOverlaysNetwork {
    private static final String NETWORK_VERSION = "1";

    private WorldOverlaysNetwork() {
    }

    public static void registerPayloadHandlers(@NotNull RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(NETWORK_VERSION).optional();
        registrar.playToServer(
            WorldInfoRequestPayload.TYPE,
            WorldInfoRequestPayload.STREAM_CODEC,
            WorldOverlaysNetwork::handleWorldInfoRequest
        );
        registrar.playToClient(
            WorldInfoSyncPayload.TYPE,
            WorldInfoSyncPayload.STREAM_CODEC,
            WorldOverlaysNetwork::handleWorldInfoSync
        );
        registrar.playToClient(
            StructureSyncPayload.TYPE,
            StructureSyncPayload.STREAM_CODEC,
            WorldOverlaysNetwork::handleStructureSync
        );
    }

    private static void handleWorldInfoRequest(@NotNull WorldInfoRequestPayload payload, @NotNull IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = player.level();
        sendWorldInfo(player, level);
        if (payload.includeStructures()) {
            int clampedRange = Math.clamp(payload.structureRange(), 32, 384);
            List<StructureBoxData> boxes = OverlayDataCache.collectStructuresInRange(level, player.blockPosition(), clampedRange);
            PacketDistributor.sendToPlayer(player, new StructureSyncPayload(boxes));
        }
    }

    private static void handleWorldInfoSync(@NotNull WorldInfoSyncPayload payload, @NotNull IPayloadContext context) {
        context.enqueueWork(() -> OverlayDataCache.setSyncedWorldInfo(payload.seed(), payload.spawnPos(), payload.dimension()));
    }

    private static void handleStructureSync(@NotNull StructureSyncPayload payload, @NotNull IPayloadContext context) {
        context.enqueueWork(() -> OverlayDataCache.setSyncedStructures(payload.structures()));
    }

    public static void onPlayerLoggedIn(@NotNull PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.connection.hasChannel(WorldInfoSyncPayload.TYPE)) {
            sendWorldInfo(player, player.level());
        }
    }

    public static void onPlayerChangedDimension(@NotNull PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.connection.hasChannel(WorldInfoSyncPayload.TYPE)) {
            sendWorldInfo(player, player.level());
        }
    }

    private static void sendWorldInfo(@NotNull ServerPlayer player, @NotNull ServerLevel level) {
        boolean canReceiveSeed = !level.getServer().isDedicatedServer()
            || CommandPermissionLevels.LEVEL_GAMEMASTERS.check(player.permissions());
        long seed = canReceiveSeed ? level.getSeed() : 0L;
        BlockPos spawnPos = level.getLevelData().getRespawnData().pos();
        PacketDistributor.sendToPlayer(player, new WorldInfoSyncPayload(seed, spawnPos, level.dimension()));
    }
}
