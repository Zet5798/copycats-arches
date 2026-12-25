package com.copycatsarches.network;

import com.copycatsarches.CopycatsArches;
import com.copycatsarches.arch.ArchCurveMath;
import com.copycatsarches.arch.ArchPart;
import com.copycatsarches.arch.ModBlockStateProperties;
import com.copycatsarches.content.arch.AbstractCopycatArchBlock;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

/**
 * Cycles the edge collar thickness of an already-placed {@link AbstractCopycatArchBlock} in world
 * while preserving its Copycat material and Connected Textures.
 */
public record CyclePlacedArchEdgePacket(BlockPos pos, boolean reverse) implements CustomPacketPayload {

    public static final Type<CyclePlacedArchEdgePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CopycatsArches.MODID, "cycle_placed_arch_edge"));

    public static final StreamCodec<ByteBuf, CyclePlacedArchEdgePacket> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, CyclePlacedArchEdgePacket::pos,
            ByteBufCodecs.BOOL, CyclePlacedArchEdgePacket::reverse,
            CyclePlacedArchEdgePacket::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CyclePlacedArchEdgePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            Level level = player.level();
            BlockPos pos = packet.pos();
            if (!level.isLoaded(pos) || !player.mayBuild() || player.distanceToSqr(Vec3.atCenterOf(pos)) > 64.0) {
                return;
            }

            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof AbstractCopycatArchBlock)) {
                return;
            }

            BlockState updated = cycleEdgeState(state, packet.reverse());
            if (updated == state) {
                return;
            }

            level.setBlock(pos, updated, Block.UPDATE_ALL);

            int edgePx = (int) Math.round(((AbstractCopycatArchBlock) updated.getBlock()).getEdgeVoxels(updated));
            Component feedback = edgePx == 8
                    ? Component.translatable("message." + CopycatsArches.MODID + ".placed_edge_slab").withStyle(ChatFormatting.AQUA)
                    : Component.translatable("message." + CopycatsArches.MODID + ".placed_edge", edgePx).withStyle(ChatFormatting.GREEN);
            player.displayClientMessage(feedback, true);
        });
    }

    /**
     * Computes the next valid edge-thickness state for {@code state}, skipping thicknesses where the
     * current {@link ArchPart} (such as inner span segments) would become empty.
     */
    public static BlockState cycleEdgeState(BlockState state, boolean reverse) {
        if (!state.hasProperty(ModBlockStateProperties.ARCH_PART)) {
            return state;
        }
        ArchPart part = state.getValue(ModBlockStateProperties.ARCH_PART);
        boolean pixel = state.getBlock() instanceof AbstractCopycatArchBlock arch && arch.isPixelArch();
        int delta = reverse ? -1 : 1;

        if (state.hasProperty(ModBlockStateProperties.EDGE_LAYERS)) {
            int current = state.getValue(ModBlockStateProperties.EDGE_LAYERS);
            int count = ArchCurveMath.MAX_EDGE_LAYERS + 1;
            for (int step = 1; step <= count; step++) {
                int candidate = Math.floorMod(current + step * delta, count);
                if (part.isNonEmpty(candidate * 2.0, pixel)) {
                    return candidate == current ? state : state.setValue(ModBlockStateProperties.EDGE_LAYERS, candidate);
                }
            }
            return state;
        }

        if (state.hasProperty(ModBlockStateProperties.EDGE_PROFILE)) {
            ModBlockStateProperties.EdgeProfile[] values = ModBlockStateProperties.EdgeProfile.values();
            int current = state.getValue(ModBlockStateProperties.EDGE_PROFILE).ordinal();
            for (int step = 1; step <= values.length; step++) {
                ModBlockStateProperties.EdgeProfile candidate = values[Math.floorMod(current + step * delta, values.length)];
                if (part.isNonEmpty(candidate.edgeVoxels(), pixel)) {
                    return candidate.ordinal() == current ? state : state.setValue(ModBlockStateProperties.EDGE_PROFILE, candidate);
                }
            }
        }

        return state;
    }
}
