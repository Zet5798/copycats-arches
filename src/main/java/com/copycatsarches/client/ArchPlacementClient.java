package com.copycatsarches.client;

import com.copycatsarches.CopycatsArches;
import com.copycatsarches.arch.ArchPlacementState;
import com.copycatsarches.arch.ArchSpan;
import com.copycatsarches.content.arch.AbstractCopycatArchBlock;
import com.copycatsarches.content.arch.ArchBlockItem;
import com.copycatsarches.network.ArchSelectionPacket;
import com.copycatsarches.network.CyclePlacedArchEdgePacket;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

@EventBusSubscriber(modid = CopycatsArches.MODID, value = Dist.CLIENT)
public final class ArchPlacementClient {

    private static final int PREVIEW_COLOR = 0x76E6C6;

    private ArchPlacementClient() {
    }

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.screen != null) {
            return;
        }
        if (!(player.getMainHandItem().getItem() instanceof ArchBlockItem)) {
            return;
        }
        double delta = event.getScrollDeltaY();
        if (delta == 0) {
            return;
        }
        int step = delta > 0 ? 1 : -1;
        if (player.isShiftKeyDown()) {
            ArchPlacementState.Selection next = ArchPlacementState.getClientSelection().cycleSpan(step);
            applyAndSyncSelection(player, next, false);
            event.setCanceled(true);
        } else if (Screen.hasControlDown()) {
            ArchPlacementState.Selection next = ArchPlacementState.getClientSelection().cycleEdge(step);
            applyAndSyncSelection(player, next, true);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        Level level = mc.level;
        if (player == null || level == null || mc.screen != null) {
            return;
        }

        boolean holdingArch = isHoldingArchItem(player);
        while (ArchKeys.CYCLE_SPAN.consumeClick()) {
            if (holdingArch) {
                applyAndSyncSelection(player, ArchPlacementState.getClientSelection().cycleSpan(1), false);
            }
        }
        while (ArchKeys.CYCLE_SEGMENT.consumeClick()) {
            if (holdingArch) {
                applyAndSyncSelection(player, ArchPlacementState.getClientSelection().cycleSegment(), false);
            }
        }
        while (ArchKeys.CYCLE_EDGE.consumeClick()) {
            if (holdingArch) {
                applyAndSyncSelection(player, ArchPlacementState.getClientSelection().cycleEdge(1), true);
            } else if (player.getMainHandItem().isEmpty()
                    && mc.hitResult instanceof BlockHitResult blockHit
                    && blockHit.getType() == HitResult.Type.BLOCK
                    && level.getBlockState(blockHit.getBlockPos()).getBlock() instanceof AbstractCopycatArchBlock) {
                PacketDistributor.sendToServer(new CyclePlacedArchEdgePacket(blockHit.getBlockPos(), Screen.hasShiftDown()));
            }
        }

        renderSpanPreview(mc, player, level);
    }

    private static void renderSpanPreview(Minecraft mc, Player player, Level level) {
        ArchPlacementState.Selection selection = ArchPlacementState.getClientSelection();
        if (selection.span() == ArchSpan.SPAN_1X1 && selection.edgeLayers() == 0) {
            return;
        }

        InteractionHand activeHand = null;
        if (player.getMainHandItem().getItem() instanceof ArchBlockItem) {
            activeHand = InteractionHand.MAIN_HAND;
        } else if (player.getOffhandItem().getItem() instanceof ArchBlockItem) {
            activeHand = InteractionHand.OFF_HAND;
        }
        if (activeHand == null) {
            return;
        }

        if (!(mc.hitResult instanceof BlockHitResult hitResult) || hitResult.getType() != HitResult.Type.BLOCK) {
            return;
        }

        ItemStack stack = player.getItemInHand(activeHand);
        if (!(stack.getItem() instanceof ArchBlockItem archItem) || !(archItem.getBlock() instanceof AbstractCopycatArchBlock archBlock)) {
            return;
        }

        BlockPlaceContext placeContext = new BlockPlaceContext(player, activeHand, stack, hitResult);
        BlockPos anchorPos = placeContext.getClickedPos();
        if (level.getBlockState(anchorPos).is(archBlock)) {
            return;
        }
        if (!level.getBlockState(anchorPos).canBeReplaced(placeContext)) {
            return;
        }

        BlockState previewState = archBlock.getStateForPlacement(placeContext);
        if (previewState == null) {
            return;
        }

        List<ArchSpan.PlacementTarget> targets = archBlock.getSpanTargets(anchorPos, previewState, selection);
        for (int i = 0; i < targets.size(); i++) {
            ArchSpan.PlacementTarget target = targets.get(i);
            BlockPos targetPos = target.pos();
            BlockPlaceContext subContext = BlockPlaceContext.at(placeContext, targetPos, hitResult.getDirection());
            if (!level.isInWorldBounds(targetPos) || !level.getBlockState(targetPos).canBeReplaced(subContext)) {
                continue;
            }
            BlockState targetState = previewState.setValue(com.copycatsarches.arch.ModBlockStateProperties.ARCH_PART, target.part());
            AABB bounds = targetState.getShape(level, targetPos).bounds().move(targetPos);
            Outliner.getInstance()
                    .showAABB("copycatsarches_preview_" + i, bounds)
                    .lineWidth(1.0f / 32.0f)
                    .colored(PREVIEW_COLOR);
        }
    }

    private static boolean isHoldingArchItem(Player player) {
        return player.getMainHandItem().getItem() instanceof ArchBlockItem
                || player.getOffhandItem().getItem() instanceof ArchBlockItem;
    }

    private static boolean isHoldingPixelArch(Player player) {
        if (player.getMainHandItem().getItem() instanceof ArchBlockItem mainItem
                && mainItem.getBlock() instanceof AbstractCopycatArchBlock mainArch) {
            return mainArch.isPixelArch();
        }
        return player.getOffhandItem().getItem() instanceof ArchBlockItem offItem
                && offItem.getBlock() instanceof AbstractCopycatArchBlock offArch
                && offArch.isPixelArch();
    }

    private static void applyAndSyncSelection(Player player, ArchPlacementState.Selection selection, boolean showEdge) {
        ArchPlacementState.setClientSelection(selection);
        PacketDistributor.sendToServer(new ArchSelectionPacket(selection));

        int edgePx = selection.edgeLayers() * 2;
        boolean displayEdge = showEdge || edgePx > 0;
        Component edgeLabel = edgePx == 8
                ? Component.translatable("message." + CopycatsArches.MODID + ".edge_slab")
                : Component.translatable("message." + CopycatsArches.MODID + ".edge_px", edgePx);

        Component message;
        if (selection.isFullSpanMode()) {
            message = (displayEdge
                    ? Component.translatable("message." + CopycatsArches.MODID + ".span_full_edge", selection.span().label(), edgeLabel)
                    : Component.translatable("message." + CopycatsArches.MODID + ".span_full", selection.span().label()))
                    .withStyle(ChatFormatting.AQUA);
        } else {
            int count = selection.span().partsForEdge(selection.edgeVoxels(), isHoldingPixelArch(player)).length;
            int shownIndex = Math.min(selection.segmentIndex() + 1, Math.max(1, count));
            message = (displayEdge
                    ? Component.translatable("message." + CopycatsArches.MODID + ".span_segment_edge", selection.span().label(), shownIndex, count, edgeLabel)
                    : Component.translatable("message." + CopycatsArches.MODID + ".span_segment", selection.span().label(), shownIndex, count))
                    .withStyle(ChatFormatting.GOLD);
        }
        player.displayClientMessage(message, true);
    }
}
