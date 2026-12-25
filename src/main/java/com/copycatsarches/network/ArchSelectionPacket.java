package com.copycatsarches.network;

import com.copycatsarches.CopycatsArches;
import com.copycatsarches.arch.ArchPlacementState;
import com.copycatsarches.arch.ArchSpan;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

/**
 * Syncs client arch span, segment, and edge thickness selection to the server.
 */
public record ArchSelectionPacket(int spanOrdinal, int segmentIndex, int edgeLayers) implements CustomPacketPayload {

    public static final Type<ArchSelectionPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CopycatsArches.MODID, "arch_selection"));

    public static final StreamCodec<ByteBuf, ArchSelectionPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ArchSelectionPacket::spanOrdinal,
            ByteBufCodecs.VAR_INT, ArchSelectionPacket::segmentIndex,
            ByteBufCodecs.VAR_INT, ArchSelectionPacket::edgeLayers,
            ArchSelectionPacket::new
    );

    public ArchSelectionPacket(ArchPlacementState.Selection selection) {
        this(selection.span().ordinal(), selection.segmentIndex(), selection.edgeLayers());
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ArchSelectionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ArchSpan span = ArchSpan.byOrdinal(packet.spanOrdinal());
            ArchPlacementState.Selection selection = new ArchPlacementState.Selection(
                    span, packet.segmentIndex(), packet.edgeLayers()
            ).normalized();
            ArchPlacementState.setServerSelection(context.player(), selection);
        });
    }
}
