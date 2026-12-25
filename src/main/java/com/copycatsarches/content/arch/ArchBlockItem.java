package com.copycatsarches.content.arch;

import com.copycatsarches.arch.ArchPart;
import com.copycatsarches.arch.ArchPlacementState;
import com.copycatsarches.arch.ArchSpan;
import com.copycatsarches.arch.ModBlockStateProperties;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.List;

/**
 * BlockItem for arch copycats that supports multi-block span auto-placement
 * while remaining stackable and survival-safe.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class ArchBlockItem extends BlockItem {

    public ArchBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
        Level level = context.getLevel();
        BlockPos anchorPos = context.getClickedPos();
        boolean replacingExistingSame = level.getBlockState(anchorPos).is(getBlock());

        if (!super.placeBlock(context, state)) {
            return false;
        }

        if (replacingExistingSame || level.isClientSide() || !(getBlock() instanceof AbstractCopycatArchBlock archBlock)) {
            return true;
        }

        Player player = context.getPlayer();
        ArchPlacementState.Selection selection = ArchPlacementState.getSelection(player);
        if (!selection.isFullSpanMode() || selection.span() == ArchSpan.SPAN_1X1) {
            return true;
        }

        ItemStack stack = context.getItemInHand();
        List<ArchSpan.PlacementTarget> targets = archBlock.getSpanTargets(anchorPos, state, selection);
        for (ArchSpan.PlacementTarget target : targets) {
            BlockPos targetPos = target.pos();
            if (targetPos.equals(anchorPos)) {
                continue;
            }
            if (player != null && !player.isCreative() && stack.getCount() < 2) {
                break;
            }
            if (!level.isInWorldBounds(targetPos)) {
                continue;
            }
            BlockPlaceContext subContext = BlockPlaceContext.at(context, targetPos, context.getClickedFace());
            if (!level.getBlockState(targetPos).canBeReplaced(subContext)) {
                continue;
            }
            BlockState extraState = ProperWaterloggedBlock.withWater(
                    level,
                    state.setValue(ModBlockStateProperties.ARCH_PART, target.part()),
                    targetPos
            );
            if (level.setBlock(targetPos, extraState, Block.UPDATE_ALL)) {
                extraState.getBlock().setPlacedBy(level, targetPos, extraState, player, stack);
                if (player != null && !player.isCreative()) {
                    stack.shrink(1);
                }
            }
        }
        return true;
    }
}
