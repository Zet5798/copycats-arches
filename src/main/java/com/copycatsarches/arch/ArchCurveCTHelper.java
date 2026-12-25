package com.copycatsarches.arch;

import com.copycatsarches.content.arch.AbstractCopycatArchBlock;
import com.copycatsplus.copycats.foundation.copycat.ICopycatBlockEntity;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.AssemblyTransform;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.MutableVec3;
import com.copycatsplus.copycats.utility.BlockFaceUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Pure block/geometry logic for computing connected-texture tangent neighbors along multi-block arch curves
 * and pixel step risers. Kept free of client rendering classes so it runs cleanly on any distribution.
 */
public final class ArchCurveCTHelper {

    private ArchCurveCTHelper() {
    }

    public static Direction transformFace(AssemblyTransform transform, Direction canonDir) {
        MutableVec3 v = new MutableVec3(
                0.5 + canonDir.getStepX(),
                0.5 + canonDir.getStepY(),
                0.5 + canonDir.getStepZ()
        );
        transform.apply(v);
        return Direction.getNearest(v.x - 0.5, v.y - 0.5, v.z - 0.5);
    }

    public static Set<BlockPos> collectTreadTangentPositions(BlockAndTintGetter world,
                                                             BlockPos pos,
                                                             BlockState state,
                                                             AssemblyTransform xform,
                                                             ArchPart part,
                                                             double edgeVoxels,
                                                             boolean pixel,
                                                             BlockState material) {
        Direction latNegDir = transformFace(xform, Direction.WEST);
        Direction latPosDir = transformFace(xform, Direction.EAST);
        Direction curveStartDir = transformFace(xform, Direction.NORTH);
        Direction curveEndDir = transformFace(xform, Direction.SOUTH);

        ArchPart prevPart = pixel
                ? (part.col() > 0 ? part.step(-1, 0, edgeVoxels, true) : null)
                : part.curvePrev(edgeVoxels, false);
        if (pixel && prevPart != null && prevPart.isPureSolid(edgeVoxels, true)) {
            prevPart = null;
        }

        ArchPart nextPart = pixel
                ? (part.col() < part.widthBlocks() - 1 ? part.step(1, 0, edgeVoxels, true) : null)
                : part.curveNext(edgeVoxels, false);
        if (pixel && nextPart != null && nextPart.isPureSolid(edgeVoxels, true)) {
            nextPart = null;
        }

        boolean connStart = isCurvePartConnected(world, pos, state, prevPart, material);
        boolean connEnd = isCurvePartConnected(world, pos, state, nextPart, material);
        boolean connLatNeg = isLateralConnected(world, pos, state, latNegDir, material);
        boolean connLatPos = isLateralConnected(world, pos, state, latPosDir, material);

        if (!connStart && !connEnd && !connLatNeg && !connLatPos) {
            return Set.of();
        }
        return buildTangentSet(
                world, pos, state, material,
                curveStartDir, connStart, prevPart,
                curveEndDir, connEnd, nextPart,
                latNegDir, connLatNeg,
                latPosDir, connLatPos
        );
    }

    public static Set<BlockPos> collectRiserTangentPositions(BlockAndTintGetter world,
                                                             BlockPos pos,
                                                             BlockState state,
                                                             AssemblyTransform xform,
                                                             ArchPart part,
                                                             double edgeVoxels,
                                                             BlockState material) {
        ArchPart rowPrev = part.row() > 0 ? part.step(0, -1, edgeVoxels, true) : null;
        if (rowPrev != null && rowPrev.isPureSolid(edgeVoxels, true)) {
            rowPrev = null;
        }
        ArchPart rowNext = part.row() < part.heightBlocks() - 1 ? part.step(0, 1, edgeVoxels, true) : null;
        if (rowNext != null && rowNext.isPureSolid(edgeVoxels, true)) {
            rowNext = null;
        }

        boolean connDown = isCurvePartConnected(world, pos, state, rowPrev, material);
        boolean connUp = isCurvePartConnected(world, pos, state, rowNext, material);
        if (!connDown && !connUp) {
            return Set.of();
        }
        Direction latNegDir = transformFace(xform, Direction.WEST);
        Direction latPosDir = transformFace(xform, Direction.EAST);
        boolean connLatNeg = isLateralConnected(world, pos, state, latNegDir, material);
        boolean connLatPos = isLateralConnected(world, pos, state, latPosDir, material);

        Direction riserDownDir = transformFace(xform, Direction.DOWN);
        Direction riserUpDir = transformFace(xform, Direction.UP);
        return buildTangentSet(
                world, pos, state, material,
                riserDownDir, connDown, rowPrev,
                riserUpDir, connUp, rowNext,
                latNegDir, connLatNeg,
                latPosDir, connLatPos
        );
    }

    public static CurveCTWorld createVirtualCTWorld(BlockAndTintGetter realWorld,
                                                    BlockPos selfPos,
                                                    BlockState selfState,
                                                    BlockEntity selfBE,
                                                    Set<BlockPos> connectedPositions) {
        return new CurveCTWorld(realWorld, selfPos, selfState, selfBE, connectedPositions);
    }

    private static boolean hasMatchingMaterialAndCT(BlockAndTintGetter world,
                                                    BlockPos targetPos,
                                                    BlockState targetState,
                                                    BlockState selfMaterial) {
        if (!(targetState.getBlock() instanceof AbstractCopycatArchBlock otherArch)) {
            return false;
        }
        if (!otherArch.isCTEnabled(targetState, world, targetPos)) {
            return false;
        }
        BlockEntity be = world.getBlockEntity(targetPos);
        if (!(be instanceof ICopycatBlockEntity otherBE)) {
            return false;
        }
        return Objects.equals(otherBE.getMaterial(), selfMaterial);
    }

    private static boolean isCurvePartConnected(BlockAndTintGetter world,
                                                BlockPos selfPos,
                                                BlockState selfState,
                                                @Nullable ArchPart targetPart,
                                                BlockState selfMaterial) {
        if (targetPart == null) {
            return false;
        }
        BlockPos targetPos = AbstractCopycatArchBlock.offsetPartPos(selfPos, selfState, targetPart);
        BlockState targetState = world.getBlockState(targetPos);
        return AbstractCopycatArchBlock.areArchBlocksConnectable(selfState, targetState)
                && targetState.getValue(ModBlockStateProperties.ARCH_PART) == targetPart
                && hasMatchingMaterialAndCT(world, targetPos, targetState, selfMaterial);
    }

    private static boolean isLateralConnected(BlockAndTintGetter world,
                                              BlockPos selfPos,
                                              BlockState selfState,
                                              Direction latDir,
                                              BlockState selfMaterial) {
        BlockPos neighborPos = selfPos.relative(latDir);
        BlockState neighborState = world.getBlockState(neighborPos);
        return hasMatchingMaterialAndCT(world, neighborPos, neighborState, selfMaterial)
                && BlockFaceUtils.faceMatch(world, selfState, selfPos, neighborState, neighborPos, latDir);
    }

    private static Set<BlockPos> buildTangentSet(BlockAndTintGetter world,
                                               BlockPos selfPos,
                                               BlockState selfState,
                                               BlockState selfMaterial,
                                               Direction dirA, boolean connA, @Nullable ArchPart partA,
                                               Direction dirB, boolean connB, @Nullable ArchPart partB,
                                               Direction latNeg, boolean connLatNeg,
                                               Direction latPos, boolean connLatPos) {
        Set<BlockPos> set = new HashSet<>();
        if (connA) {
            set.add(selfPos.relative(dirA));
            BlockPos realA = AbstractCopycatArchBlock.offsetPartPos(selfPos, selfState, partA);
            if (connLatNeg && isLateralConnected(world, realA, world.getBlockState(realA), latNeg, selfMaterial)) {
                set.add(selfPos.relative(dirA).relative(latNeg));
            }
            if (connLatPos && isLateralConnected(world, realA, world.getBlockState(realA), latPos, selfMaterial)) {
                set.add(selfPos.relative(dirA).relative(latPos));
            }
        }
        if (connB) {
            set.add(selfPos.relative(dirB));
            BlockPos realB = AbstractCopycatArchBlock.offsetPartPos(selfPos, selfState, partB);
            if (connLatNeg && isLateralConnected(world, realB, world.getBlockState(realB), latNeg, selfMaterial)) {
                set.add(selfPos.relative(dirB).relative(latNeg));
            }
            if (connLatPos && isLateralConnected(world, realB, world.getBlockState(realB), latPos, selfMaterial)) {
                set.add(selfPos.relative(dirB).relative(latPos));
            }
        }
        if (connLatNeg) {
            set.add(selfPos.relative(latNeg));
        }
        if (connLatPos) {
            set.add(selfPos.relative(latPos));
        }
        return set;
    }

    /**
     * Lightweight {@link BlockAndTintGetter} exposing virtual tangent arch neighbors so Create's CTM computes
     * continuous curved/stepped sprite connections without modifying outer face CTM or occlusion.
     */
    public static final class CurveCTWorld implements CurveCTBlockGetter {

        private final BlockAndTintGetter realWorld;
        private final BlockPos selfPos;
        private final BlockState selfState;
        private final BlockEntity selfBE;
        private final Set<BlockPos> connectedPositions;

        private CurveCTWorld(BlockAndTintGetter realWorld,
                             BlockPos selfPos,
                             BlockState selfState,
                             BlockEntity selfBE,
                             Set<BlockPos> connectedPositions) {
            this.realWorld = realWorld;
            this.selfPos = selfPos;
            this.selfState = selfState;
            this.selfBE = selfBE;
            this.connectedPositions = connectedPositions;
        }

        @Override
        public boolean shouldConnectCurveCT(BlockPos pos) {
            return pos.equals(selfPos) || connectedPositions.contains(pos);
        }

        @Override
        @Nullable
        public BlockEntity getBlockEntity(@NotNull BlockPos pos) {
            return shouldConnectCurveCT(pos) ? selfBE : null;
        }

        @Override
        @NotNull
        public BlockState getBlockState(@NotNull BlockPos pos) {
            return shouldConnectCurveCT(pos) ? selfState : Blocks.AIR.defaultBlockState();
        }

        @Override
        @NotNull
        public FluidState getFluidState(@NotNull BlockPos pos) {
            return Fluids.EMPTY.defaultFluidState();
        }

        @Override
        public float getShade(@NotNull Direction direction, boolean shade) {
            return realWorld.getShade(direction, shade);
        }

        @Override
        @NotNull
        public LevelLightEngine getLightEngine() {
            return realWorld.getLightEngine();
        }

        @Override
        public int getBlockTint(@NotNull BlockPos pos, @NotNull ColorResolver colorResolver) {
            return realWorld.getBlockTint(pos, colorResolver);
        }

        @Override
        public int getHeight() {
            return realWorld.getHeight();
        }

        @Override
        public int getMinBuildHeight() {
            return realWorld.getMinBuildHeight();
        }
    }
}
