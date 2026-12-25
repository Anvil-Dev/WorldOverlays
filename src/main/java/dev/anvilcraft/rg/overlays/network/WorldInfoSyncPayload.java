package dev.anvilcraft.rg.overlays.network;

import dev.anvilcraft.rg.overlays.WorldOverlays;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * Server-to-client packet syncing world seed and spawn position for slime/spawn chunk overlays.
 */
public record WorldInfoSyncPayload(
    long seed,
    @NotNull BlockPos spawnPos,
    @NotNull ResourceKey<Level> dimension
) implements CustomPacketPayload {
    public static final Type<WorldInfoSyncPayload> TYPE = new Type<>(WorldOverlays.id("world_info_sync"));

    public static final StreamCodec<ByteBuf, WorldInfoSyncPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_LONG,
        WorldInfoSyncPayload::seed,
        BlockPos.STREAM_CODEC,
        WorldInfoSyncPayload::spawnPos,
        ResourceKey.streamCodec(Registries.DIMENSION),
        WorldInfoSyncPayload::dimension,
        WorldInfoSyncPayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
