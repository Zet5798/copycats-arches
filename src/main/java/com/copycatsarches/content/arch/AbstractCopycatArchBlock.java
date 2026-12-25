package com.copycatsarches.content.arch;

import com.copycatsarches.arch.ArchPart;
import com.copycatsarches.arch.ArchPlacementState;
import com.copycatsarches.arch.ArchSpan;
import com.copycatsarches.arch.CurveCTBlockGetter;
import com.copycatsarches.registry.ModBlockEntities;
import com.copycatsplus.copycats.foundation.copycat.CCCopycatBlockEntity;
import com.copycatsplus.copycats.foundation.copycat.CCWaterloggedCopycatBlock;
import com.copycatsplus.copycats.foundation.copycat.CopycatExternalContext;
import com.copycatsplus.copycats.foundation.copycat.ICopycatBlock;
import com.copycatsplus.copycats.foundation.copycat.ICopycatBlockEntity;
import com.copycatsplus.copycats.foundation.copycat.ICustomCTBlocking;
import com.copycatsplus.copycats.foundation.copycat.IStateType;
import com.copycatsplus.copycats.foundation.copycat.model.FilteredBlockAndTintGetter;
import com.copycatsplus.copycats.foundation.copycat.model.ScaledBlockAndTintGetter;
import com.copycatsplus.copycats.utility.BlockFaceUtils;
import com.copycatsplus.copycats.utility.InteractionUtils;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllTags;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.createmod.catnip.data.Iterate;
import net.createmod.catnip.data.Pair;
import net.createmod.catnip.placement.IPlacementHelper;
import net.createmod.catnip.placement.PlacementHelpers;
import net.createmod.catnip.placement.PlacementOffset;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

import static com.copycatsarches.arch.ModBlockStateProperties.ARCH_PART;
import static com.copycatsarches.arch.ModBlockStateProperties.FACING;
import static com.copycatsarches.arch.ModBlockStateProperties.HALF;
import static com.copycatsarches.arch.ModBlockStateProperties.LAYERS;
import static com.copycatsarches.arch.ModBlockStateProperties.SIDE;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public abstract class AbstractCopycatArchBlock extends CCWaterloggedCopycatBlock implements IStateType, ICustomCTBlocking {

    private static final Map<Pair<Integer, Integer>, Direction> VERTICAL_POSITION_MAP = new HashMap<>();
    private static final Map<Pair<Direction, Integer>, Direction> HORIZONTAL_POSITION_MAP = new HashMap<>();

    static {
        for (Direction main : Iterate.horizontalDirections) {
            Direction cross = main.getCounterClockWise();

            int mainOffset = main.getAxisDirection().getStep();
            int crossOffset = cross.getAxisDirection().getStep();

            if (main.getAxis() == Axis.X) {
                VERTICAL_POSITION_MAP.put(Pair.of(mainOffset, crossOffset), main);
            } else {
                VERTICAL_POSITION_MAP.put(Pair.of(crossOffset, mainOffset), main);
            }

            HORIZONTAL_POSITION_MAP.put(Pair.of(main.getOpposite(), crossOffset), main);
            HORIZONTAL_POSITION_MAP.put(Pair.of(cross.getOpposite(), mainOffset), main);
        }
    }

    private final boolean pixelStyle;

    protected AbstractCopycatArchBlock(Properties properties) {
        this(properties, false);
    }

    protected AbstractCopycatArchBlock(Properties properties, boolean pixelStyle) {
        super(properties);
        this.pixelStyle = pixelStyle;
    }

    public boolean isPixelArch() {
        return pixelStyle;
    }

    protected int getPlacementHelperId() {
        return -1;
    }

    public abstract double getEdgeVoxels(BlockState state);

    public abstract List<ArchSpan.PlacementTarget> getSpanTargets(BlockPos anchorPos, BlockState anchorState, ArchPlacementState.Selection selection);

    @Override
    public BlockEntityType<? extends CCCopycatBlockEntity> getBlockEntityType() {
        return ModBlockEntities.ARCH_COPYCAT.get();
    }

    @Override
    @Nullable
    public BlockState getAcceptedBlockState(Level level, BlockPos pos, ItemStack item, Direction face) {
        if (!(item.getItem() instanceof BlockItem bi)) {
            return null;
        }
        Block block = bi.getBlock();
        if (block instanceof ICopycatBlock
                || block instanceof com.simibubi.create.content.decoration.copycat.CopycatBlock
                || AllBlocks.COPYCAT_BASE.has(block.defaultBlockState())) {
            return null;
        }
        BlockState accepted = super.getAcceptedBlockState(level, pos, item, face);
        if (accepted == null) {
            return null;
        }
        if (level != null && !isFullCopycatMaterial(accepted, level, pos)) {
            return null;
        }
        return accepted;
    }

    public static boolean isFullCopycatMaterial(BlockState accepted, BlockGetter level, BlockPos pos) {
        if (AllTags.AllBlockTags.COPYCAT_ALLOW.matches(accepted.getBlock())) {
            return true;
        }
        return Block.isShapeFullBlock(accepted.getShape(level, pos));
    }

    @Override
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        int helperId = getPlacementHelperId();
        if (helperId >= 0) {
            return InteractionUtils.sequentialItem(
                    () -> tryUsePlacementHelper(helperId, stack, state, level, pos, player, hand, hitResult),
                    () -> super.useItemOn(stack, state, level, pos, player, hand, hitResult)
            );
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    protected static ItemInteractionResult tryUsePlacementHelper(int placementHelperId,
                                                                 ItemStack heldItem,
                                                                 BlockState state,
                                                                 Level world,
                                                                 BlockPos pos,
                                                                 Player player,
                                                                 InteractionHand hand,
                                                                 BlockHitResult ray) {
        if (!player.isShiftKeyDown() && player.mayBuild()) {
            IPlacementHelper placementHelper = PlacementHelpers.get(placementHelperId);
            if (placementHelper.matchesItem(heldItem)) {
                PlacementOffset offset = placementHelper.getOffset(player, world, state, pos, ray);
                if (offset.isSuccessful()) {
                    offset.placeInWorld(world, (BlockItem) heldItem.getItem(), player, hand, ray);
                    return ItemInteractionResult.SUCCESS;
                }
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!player.isShiftKeyDown()) {
            ICopycatBlockEntity copycatBE = getCopycatBlockEntity(level, pos);
            if (copycatBE != null && !copycatBE.hasCustomMaterial()) {
                if (!level.isClientSide()) {
                    double edgeVoxels = getEdgeVoxels(state);
                    boolean pixel = isPixelArch();
                    ArchPart next = state.getValue(ARCH_PART).cycleAll();
                    for (int guard = 0; guard < ArchPart.values().length && !next.isNonEmpty(edgeVoxels, pixel); guard++) {
                        next = next.cycleAll();
                    }
                    level.setBlock(pos, state.setValue(ARCH_PART, next), Block.UPDATE_ALL);
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
        }
        return super.useWithoutItem(state, level, pos, player, hitResult);
    }

    protected InteractionResult sneakWrenchLayer(BlockState state, UseOnContext context, IntegerProperty layersProp) {
        if (state.getValue(layersProp) <= 1) {
            return super.onSneakWrenched(state, context);
        }

        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (world instanceof ServerLevel serverLevel) {
            if (player != null && !player.isCreative()) {
                List<ItemStack> drops = Block.getDrops(state.setValue(layersProp, 1), serverLevel, pos, world.getBlockEntity(pos), player, context.getItemInHand());
                for (ItemStack drop : drops) {
                    player.getInventory().placeItemBackInInventory(drop);
                }
            }
            BlockPos up = pos.relative(Direction.UP);
            world.setBlockAndUpdate(pos, state.setValue(layersProp, state.getValue(layersProp) - 1).updateShape(Direction.UP, world.getBlockState(up), world, pos, up));
            IWrenchable.playRemoveSound(world, pos);
        }
        return InteractionResult.SUCCESS;
    }

    @Nullable
    private static CurveCTBlockGetter unwrapCurveCTGetter(@Nullable BlockAndTintGetter reader) {
        int depth = 0;
        while (reader != null && depth++ < 8) {
            if (reader instanceof CurveCTBlockGetter cw) {
                return cw;
            }
            if (reader instanceof FilteredBlockAndTintGetter filtered) {
                reader = filtered.wrapped;
            } else if (reader instanceof ScaledBlockAndTintGetter scaled) {
                reader = scaled.getWrapped();
            } else {
                break;
            }
        }
        return null;
    }

    @Override
    public Optional<Boolean> isCTBlocked(BlockAndTintGetter reader, BlockState state, BlockPos pos, BlockPos connectingPos, BlockPos blockingPos, Direction face) {
        if (unwrapCurveCTGetter(reader) != null) {
            return Optional.of(false);
        }
        if (reader.getBlockState(blockingPos).getBlock() instanceof AbstractCopycatArchBlock) {
            return Optional.of(false);
        }
        return Optional.empty();
    }

    @Override
    public Optional<Boolean> blockCTTowards(BlockAndTintGetter reader, BlockState state, BlockPos pos, BlockPos ctPos, BlockPos connectingPos, Direction face) {
        if (unwrapCurveCTGetter(reader) != null) {
            return Optional.of(false);
        }
        if (reader.getBlockState(ctPos).getBlock() instanceof AbstractCopycatArchBlock) {
            return Optional.of(false);
        }
        return Optional.empty();
    }

    @Override
    public boolean canConnectTexturesToward(BlockAndTintGetter reader, BlockPos fromPos, BlockPos toPos, BlockState state) {
        CurveCTBlockGetter cw = unwrapCurveCTGetter(reader);
        if (cw != null) {
            return cw.shouldConnectCurveCT(toPos);
        }
        return super.canConnectTexturesToward(reader, fromPos, toPos, state);
    }

    @Override
    public boolean isIgnoredConnectivitySide(BlockAndTintGetter reader, BlockState fromState, Direction face,
                                             BlockPos fromPos, @Nullable BlockPos toPos, @Nullable BlockState toState) {
        if (CopycatExternalContext.isForBlockingLogic()) {
            return false;
        }
        if (toPos == null) {
            return true;
        }
        CurveCTBlockGetter cw = unwrapCurveCTGetter(reader);
        if (cw != null) {
            return !cw.shouldConnectCurveCT(fromPos);
        }
        if (!super.isIgnoredConnectivitySide(reader, fromState, face, fromPos, toPos, toState)) {
            return false;
        }
        BlockState selfState = reader.getBlockState(toPos);
        return !canConnectCoplanarArchFace(reader, selfState, toPos, fromState, fromPos, face);
    }

    /**
     * Checks whether two arch blocks belong to the same arch type, orientation, layer configuration, and edge collar.
     */
    public static boolean areArchBlocksConnectable(BlockState a, BlockState b) {
        if (a.getBlock() != b.getBlock() || !(a.getBlock() instanceof AbstractCopycatArchBlock arch)) {
            return false;
        }
        if (a.getValue(FACING) != b.getValue(FACING)) {
            return false;
        }
        if (Math.abs(arch.getEdgeVoxels(a) - arch.getEdgeVoxels(b)) > 1.0E-4) {
            return false;
        }
        if (a.hasProperty(HALF) && a.getValue(HALF) != b.getValue(HALF)) {
            return false;
        }
        if (a.hasProperty(SIDE) && a.getValue(SIDE) != b.getValue(SIDE)) {
            return false;
        }
        return !a.hasProperty(LAYERS) || a.getValue(LAYERS).intValue() == b.getValue(LAYERS).intValue();
    }

    /**
     * Resolves the world position of {@code targetPart} within the same span relative to {@code pos} ({@code state}).
     */
    public static BlockPos offsetPartPos(BlockPos pos, BlockState state, ArchPart targetPart) {
        Direction facing = state.getValue(FACING);
        ArchPart current = state.getValue(ARCH_PART);
        boolean isHorizontal = state.getBlock() instanceof CopycatArchBlock
                || state.getBlock() instanceof CopycatArchLayerBlock;
        BlockPos deltaCur;
        BlockPos deltaTarget;
        if (isHorizontal) {
            Half half = state.getValue(HALF);
            deltaCur = ArchSpan.offsetHorizontalArch(BlockPos.ZERO, facing, half, current);
            deltaTarget = ArchSpan.offsetHorizontalArch(BlockPos.ZERO, facing, half, targetPart);
        } else {
            deltaCur = ArchSpan.offsetVerticalArch(BlockPos.ZERO, facing, current);
            deltaTarget = ArchSpan.offsetVerticalArch(BlockPos.ZERO, facing, targetPart);
        }
        return pos.offset(deltaTarget.subtract(deltaCur));
    }

    public static boolean isSameArchSpanNeighbor(BlockState stateA, BlockPos posA, BlockState stateB, BlockPos posB) {
        if (!areArchBlocksConnectable(stateA, stateB)) {
            return false;
        }
        ArchPart partA = stateA.getValue(ARCH_PART);
        ArchPart partB = stateB.getValue(ARCH_PART);
        return partA.span() == partB.span() && posB.equals(offsetPartPos(posA, stateA, partB));
    }

    private static boolean canConnectCoplanarArchFace(BlockAndTintGetter reader,
                                                      BlockState selfState,
                                                      BlockPos selfPos,
                                                      BlockState neighborState,
                                                      BlockPos neighborPos,
                                                      Direction face) {
        Vec3i diff = neighborPos.subtract(selfPos);
        if (diff.equals(Vec3i.ZERO)) {
            return true;
        }
        Direction cardinal = Direction.fromDelta(diff.getX(), diff.getY(), diff.getZ());
        if (cardinal != null) {
            return canConnectArchCardinal(reader, selfState, selfPos, neighborState, neighborPos, cardinal, face);
        }
        if (diff.getX() != 0 && diff.getY() != 0 && diff.getZ() != 0) {
            return false;
        }
        for (Axis axis : Iterate.axes) {
            int step = diff.get(axis);
            if (step == 0) {
                continue;
            }
            BlockPos midPos = selfPos.relative(axis, step);
            BlockState midState = reader.getBlockState(midPos);
            Vec3i rem = neighborPos.subtract(midPos);
            Direction remDir = Direction.fromDelta(rem.getX(), rem.getY(), rem.getZ());
            if (remDir == null
                    || !canConnectArchCardinal(reader, midState, midPos, neighborState, neighborPos, remDir, face)) {
                return false;
            }
        }
        return true;
    }

    private static boolean canConnectArchCardinal(BlockAndTintGetter reader,
                                                  BlockState stateA,
                                                  BlockPos posA,
                                                  BlockState stateB,
                                                  BlockPos posB,
                                                  Direction dirAToB,
                                                  Direction face) {
        if (BlockFaceUtils.faceMatch(reader, stateA, posA, stateB, posB, dirAToB)) {
            return true;
        }
        if (!isSameArchSpanNeighbor(stateA, posA, stateB, posB)) {
            return false;
        }
        if (face.getAxis() == dirAToB.getAxis()) {
            return false;
        }
        return !stateA.getFaceOcclusionShape(reader, posA, face).isEmpty()
                && !stateB.getFaceOcclusionShape(reader, posB, face).isEmpty();
    }

    @SuppressWarnings("deprecation")
    @Override
    public boolean isPathfindable(@NotNull BlockState state, @NotNull PathComputationType type) {
        return false;
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    public boolean supportsExternalFaceHiding(BlockState state) {
        return true;
    }

    public boolean hidesNeighborFace(BlockGetter level, BlockPos pos, BlockState state, BlockState neighborState, Direction dir) {
        return ICopycatBlock.hidesNeighborFace(level, pos, state, neighborState, dir);
    }

    protected static Half computeHorizontalHalf(BlockPlaceContext context) {
        Direction clickedFace = context.getClickedFace();
        if (clickedFace == Direction.DOWN) {
            return Half.TOP;
        }
        if (clickedFace == Direction.UP) {
            return Half.BOTTOM;
        }
        return context.getClickLocation().y - context.getClickedPos().getY() > 0.5 ? Half.TOP : Half.BOTTOM;
    }

    protected static Direction computeVerticalFacing(BlockPlaceContext context) {
        int xOffset = context.getClickLocation().x - context.getClickedPos().getX() > 0.5 ? 1 : -1;
        int zOffset = context.getClickLocation().z - context.getClickedPos().getZ() > 0.5 ? 1 : -1;
        Direction clickedFace = context.getClickedFace();
        if (clickedFace.getAxis() == Axis.Y) {
            return VERTICAL_POSITION_MAP.getOrDefault(Pair.of(xOffset, zOffset), context.getHorizontalDirection());
        }
        return HORIZONTAL_POSITION_MAP.getOrDefault(
                Pair.of(clickedFace, clickedFace.getAxis() == Axis.X ? zOffset : xOffset),
                context.getHorizontalDirection()
        );
    }

    protected static ArchPart getInitialArchPart(ArchPlacementState.Selection selection, double edgeVoxels, boolean pixel) {
        ArchPart[] activeParts = selection.span().partsForEdge(edgeVoxels, pixel);
        if (selection.segmentIndex() >= 0 && selection.segmentIndex() < activeParts.length) {
            return activeParts[selection.segmentIndex()];
        }
        return activeParts.length > 0 ? activeParts[0] : selection.span().anchorPart();
    }

    protected static boolean canStackLayer(BlockPlaceContext context, Direction growthFace) {
        return canStackLayerHit(growthFace, context.getClickedFace(), context.getClickedPos(), context.getClickLocation());
    }

    public static boolean canStackLayerHit(Direction growthFace, Direction clickedFace, BlockPos clickedPos, Vec3 clickLocation) {
        if (clickedFace == growthFace) {
            return true;
        }
        Vec3 localHit = clickLocation.subtract(Vec3.atLowerCornerOf(clickedPos));
        return localHit.x > 0.001 && localHit.x < 0.999
                && localHit.y > 0.001 && localHit.y < 0.999
                && localHit.z > 0.001 && localHit.z < 0.999;
    }

    @Nullable
    protected static ArchPart stepHorizontalCurve(ArchPart part, Direction facing, Half half, Direction clicked, double edgeVoxels, boolean pixel) {
        if (clicked == facing.getOpposite()) return part.step(-1, 0, edgeVoxels, pixel);
        if (clicked == facing) return part.step(1, 0, edgeVoxels, pixel);
        if (clicked == (half == Half.TOP ? Direction.DOWN : Direction.UP)) return part.step(0, 1, edgeVoxels, pixel);
        if (clicked == (half == Half.TOP ? Direction.UP : Direction.DOWN)) return part.step(0, -1, edgeVoxels, pixel);
        return null;
    }

    @Nullable
    protected static ArchPart stepVerticalCurve(ArchPart part, Direction facing, Direction clicked, double edgeVoxels, boolean pixel) {
        if (clicked == facing.getOpposite()) return part.step(-1, 0, edgeVoxels, pixel);
        if (clicked == facing) return part.step(1, 0, edgeVoxels, pixel);
        if (clicked == facing.getClockWise()) return part.step(0, 1, edgeVoxels, pixel);
        if (clicked == facing.getCounterClockWise()) return part.step(0, -1, edgeVoxels, pixel);
        return null;
    }

    @Nullable
    protected static Direction nearestValidDirectionAlongAxis(BlockPos pos, Vec3 hit, Axis axis, Predicate<Direction> valid) {
        Direction positive = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
        Direction negative = positive.getOpposite();
        Vec3 center = Vec3.atCenterOf(pos);
        double offset = switch (axis) {
            case X -> hit.x - center.x;
            case Y -> hit.y - center.y;
            case Z -> hit.z - center.z;
        };
        Direction first = offset >= 0 ? positive : negative;
        Direction second = first.getOpposite();
        if (valid.test(first)) return first;
        if (valid.test(second)) return second;
        return null;
    }
}
