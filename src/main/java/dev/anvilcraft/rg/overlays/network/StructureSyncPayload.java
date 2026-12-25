package dev.anvilcraft.rg.overlays.network;

import dev.anvilcraft.rg.overlays.WorldOverlays;
import dev.anvilcraft.rg.overlays.data.StructureBoxData;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-to-client packet syncing nearby structure bounding boxes and their pieces.
 */
public record StructureSyncPayload(@NotNull List<StructureBoxData> structures) implements CustomPacketPayload {
    public static final Type<StructureSyncPayload> TYPE = new Type<>(WorldOverlays.id("structure_sync"));

    public static final StreamCodec<ByteBuf, StructureSyncPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public @NotNull StructureSyncPayload decode(@NotNull ByteBuf buf) {
            FriendlyByteBuf fbuf = new FriendlyByteBuf(buf);
            int count = fbuf.readVarInt();
            List<StructureBoxData> list = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                String id = fbuf.readUtf(256);
                BoundingBox main = readBox(fbuf);
                int pieceCount = fbuf.readVarInt();
                List<BoundingBox> pieces = new ArrayList<>(pieceCount);
                for (int p = 0; p < pieceCount; p++) {
                    pieces.add(readBox(fbuf));
                }
                list.add(new StructureBoxData(id, main, pieces));
            }
            return new StructureSyncPayload(list);
        }

        @Override
        public void encode(@NotNull ByteBuf buf, @NotNull StructureSyncPayload payload) {
            FriendlyByteBuf fbuf = new FriendlyByteBuf(buf);
            fbuf.writeVarInt(payload.structures.size());
            for (StructureBoxData data : payload.structures) {
                fbuf.writeUtf(data.structureId(), 256);
                writeBox(fbuf, data.mainBox());
                fbuf.writeVarInt(data.pieces().size());
                for (BoundingBox piece : data.pieces()) {
                    writeBox(fbuf, piece);
                }
            }
        }
    };

    private static BoundingBox readBox(FriendlyByteBuf buf) {
        return new BoundingBox(
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt()
        );
    }

    private static void writeBox(FriendlyByteBuf buf, BoundingBox box) {
        buf.writeVarInt(box.minX());
        buf.writeVarInt(box.minY());
        buf.writeVarInt(box.minZ());
        buf.writeVarInt(box.maxX());
        buf.writeVarInt(box.maxY());
        buf.writeVarInt(box.maxZ());
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
