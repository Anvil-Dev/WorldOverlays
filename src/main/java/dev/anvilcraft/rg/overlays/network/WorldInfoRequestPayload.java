package dev.anvilcraft.rg.overlays.network;

import dev.anvilcraft.rg.overlays.WorldOverlays;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.NotNull;

/**
 * Client-to-server request for world seed, spawn position, and nearby structure bounding boxes.
 */
public record WorldInfoRequestPayload(boolean includeStructures, int structureRange) implements CustomPacketPayload {
    public static final Type<WorldInfoRequestPayload> TYPE = new Type<>(WorldOverlays.id("world_info_request"));

    public static final StreamCodec<ByteBuf, WorldInfoRequestPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL,
        WorldInfoRequestPayload::includeStructures,
        ByteBufCodecs.VAR_INT,
        WorldInfoRequestPayload::structureRange,
        WorldInfoRequestPayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
