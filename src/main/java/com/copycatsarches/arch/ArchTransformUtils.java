package com.copycatsarches.arch;

import com.copycatsarches.content.arch.AbstractCopycatArchBlock;
import com.copycatsarches.registry.ModBlocks;
import com.copycatsplus.copycats.CCBlockStateProperties.Side;
import com.copycatsplus.copycats.utility.BlockUtils;
import com.simibubi.create.content.contraptions.StructureTransform;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import org.jetbrains.annotations.Nullable;

import static com.copycatsarches.arch.ModBlockStateProperties.*;

/**
 * Unified 3D basis-vector {@link StructureTransform} handler for all arch and arch-layer blocks.
 */
public final class ArchTransformUtils {

    private ArchTransformUtils() {
    }

    public static Direction transformDirection(StructureTransform transform, Direction dir) {
        if (transform.mirror != null && transform.mirror != Mirror.NONE) {
            dir = transform.mirrorFacing(dir);
        }
        if (transform.rotationAxis != null) {
            dir = transform.rotateFacing(dir);
        }
        return dir;
    }

    public static BlockState transformArch(BlockState state, StructureTransform transform, boolean isLayer) {
        Direction oldFacing = state.getValue(FACING);
        ArchPart oldPart = state.getValue(ARCH_PART);
        boolean isPixel = state.getBlock() instanceof AbstractCopycatArchBlock arch && arch.isPixelArch();
        boolean isVertical = !state.hasProperty(HALF) || state.hasProperty(HALF) && isVerticalBlock(state.getBlock());

        Direction uBack;
        Direction uBase;
        @Nullable Direction hugDir = null;

        if (isVertical) {
            uBack = oldFacing;
            uBase = oldFacing.getCounterClockWise();
            if (isLayer) {
                hugDir = state.getValue(HALF) == Half.TOP ? Direction.UP : Direction.DOWN;
            }
        } else {
            uBack = oldFacing;
            uBase = state.getValue(HALF) == Half.BOTTOM ? Direction.DOWN : Direction.UP;
            if (isLayer) {
                hugDir = state.getValue(SIDE) == Side.RIGHT
                        ? oldFacing.getCounterClockWise()
                        : oldFacing.getClockWise();
            }
        }

        Direction newBack = transformDirection(transform, uBack);
        Direction newBase = transformDirection(transform, uBase);
        Direction newHug = hugDir != null ? transformDirection(transform, hugDir) : null;

        if (newBack.getAxis().isVertical() || newBase.getAxis().isVertical()) {
            // Target is Horizontal Arch / Arch Layer
            Direction targetFacing;
            Half targetHalf;
            ArchPart targetPart;
            if (newBase.getAxis().isVertical()) {
                targetFacing = newBack;
                targetHalf = newBase == Direction.DOWN ? Half.BOTTOM : Half.TOP;
                targetPart = oldPart;
            } else {
                targetFacing = newBase;
                targetHalf = newBack == Direction.DOWN ? Half.BOTTOM : Half.TOP;
                targetPart = oldPart.transpose();
            }

            BlockState baseTarget = isPixel
                    ? (isLayer ? ModBlocks.COPYCAT_PIXEL_ARCH_LAYER.getDefaultState() : ModBlocks.COPYCAT_PIXEL_ARCH.getDefaultState())
                    : (isLayer ? ModBlocks.COPYCAT_ARCH_LAYER.getDefaultState() : ModBlocks.COPYCAT_ARCH.getDefaultState());
            BlockState result = BlockUtils.tryCopyProperties(state, baseTarget)
                    .setValue(FACING, targetFacing)
                    .setValue(HALF, targetHalf)
                    .setValue(ARCH_PART, targetPart);

            if (isLayer && newHug != null) {
                Side targetSide = newHug == targetFacing.getCounterClockWise() ? Side.RIGHT : Side.LEFT;
                result = result.setValue(SIDE, targetSide);
            }
            return result;
        } else {
            // Target is Vertical Arch / Vertical Arch Layer
            Direction targetFacing;
            ArchPart targetPart;
            if (newBase == newBack.getCounterClockWise()) {
                targetFacing = newBack;
                targetPart = oldPart;
            } else {
                targetFacing = newBase;
                targetPart = oldPart.transpose();
            }

            BlockState baseTarget = isPixel
                    ? (isLayer ? ModBlocks.COPYCAT_PIXEL_VERTICAL_ARCH_LAYER.getDefaultState() : ModBlocks.COPYCAT_PIXEL_VERTICAL_ARCH.getDefaultState())
                    : (isLayer ? ModBlocks.COPYCAT_VERTICAL_ARCH_LAYER.getDefaultState() : ModBlocks.COPYCAT_VERTICAL_ARCH.getDefaultState());
            BlockState result = BlockUtils.tryCopyProperties(state, baseTarget)
                    .setValue(FACING, targetFacing)
                    .setValue(ARCH_PART, targetPart);

            if (isLayer && newHug != null) {
                Half targetHalf = newHug == Direction.UP ? Half.TOP : Half.BOTTOM;
                result = result.setValue(HALF, targetHalf);
            }
            return result;
        }
    }

    private static boolean isVerticalBlock(Block block) {
        return block == ModBlocks.COPYCAT_VERTICAL_ARCH.get()
                || block == ModBlocks.COPYCAT_VERTICAL_ARCH_LAYER.get()
                || block == ModBlocks.COPYCAT_PIXEL_VERTICAL_ARCH.get()
                || block == ModBlocks.COPYCAT_PIXEL_VERTICAL_ARCH_LAYER.get();
    }
}
