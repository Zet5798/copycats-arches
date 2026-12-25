package com.copycatsarches.content.arch;

import com.copycatsarches.arch.ArchPart;
import com.copycatsarches.arch.ArchPlacementState;
import com.copycatsarches.arch.ArchSpan;
import com.copycatsarches.arch.ArchTransformUtils;
import com.copycatsarches.registry.ModShapes;
import com.simibubi.create.content.contraptions.StructureTransform;
import net.createmod.catnip.placement.IPlacementHelper;
import net.createmod.catnip.placement.PlacementHelpers;
import net.createmod.catnip.placement.PlacementOffset;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.List;
import java.util.function.Predicate;

import static com.copycatsarches.arch.ModBlockStateProperties.*;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class CopycatArchBlock extends AbstractCopycatArchBlock {

    private static final int SMOOTH_PLACEMENT_HELPER_ID = PlacementHelpers.register(new PlacementHelper(false));
    private static final int PIXEL_PLACEMENT_HELPER_ID = PlacementHelpers.register(new PlacementHelper(true));

    public CopycatArchBlock(Properties properties) {
        this(properties, false);
    }

    public CopycatArchBlock(Properties properties, boolean pixelStyle) {
        super(properties, pixelStyle);
        registerDefaultState(defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(HALF, Half.TOP)
                .setValue(EDGE_LAYERS, 0)
                .setValue(ARCH_PART, ArchPart.ARCH_1X1)
        );
    }

    @Override
    protected int getPlacementHelperId() {
        return isPixelArch() ? PIXEL_PLACEMENT_HELPER_ID : SMOOTH_PLACEMENT_HELPER_ID;
    }

    @Override
    public double getEdgeVoxels(BlockState state) {
        return state.getValue(EDGE_LAYERS) * 2.0;
    }

    @Override
    public List<ArchSpan.PlacementTarget> getSpanTargets(BlockPos anchorPos, BlockState anchorState, ArchPlacementState.Selection selection) {
        return selection.span().getHorizontalTargets(
                anchorPos,
                anchorState.getValue(FACING),
                anchorState.getValue(HALF),
                selection.segmentIndex(),
                getEdgeVoxels(anchorState),
                isPixelArch()
        );
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACING, HALF, EDGE_LAYERS, ARCH_PART));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState stateForPlacement = super.getStateForPlacement(context);
        if (stateForPlacement == null) {
            return null;
        }
        ArchPlacementState.Selection selection = ArchPlacementState.getSelection(context.getPlayer());
        return stateForPlacement
                .setValue(FACING, context.getHorizontalDirection())
                .setValue(HALF, computeHorizontalHalf(context))
                .setValue(EDGE_LAYERS, selection.edgeLayers())
                .setValue(ARCH_PART, getInitialArchPart(selection, selection.edgeVoxels(), isPixelArch()));
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return ModShapes.getArch(state.getValue(FACING), state.getValue(HALF), state.getValue(EDGE_LAYERS), state.getValue(ARCH_PART), isPixelArch());
    }

    @Override
    public BlockState transform(BlockState state, StructureTransform transform) {
        return ArchTransformUtils.transformArch(state, transform, false);
    }

    @MethodsReturnNonnullByDefault
    private static class PlacementHelper implements IPlacementHelper {
        private final boolean pixelStyle;

        PlacementHelper(boolean pixelStyle) {
            this.pixelStyle = pixelStyle;
        }

        @Override
        public Predicate<ItemStack> getItemPredicate() {
            return i -> i.getItem() instanceof BlockItem bi
                    && bi.getBlock() instanceof CopycatArchBlock arch
                    && arch.isPixelArch() == pixelStyle;
        }

        @Override
        public Predicate<BlockState> getStatePredicate() {
            return s -> s.getBlock() instanceof CopycatArchBlock arch && arch.isPixelArch() == pixelStyle;
        }

        @Override
        public PlacementOffset getOffset(Player player, Level world, BlockState state, BlockPos pos, BlockHitResult ray) {
            Direction facing = state.getValue(FACING);
            Half half = state.getValue(HALF);
            int edgeLayers = state.getValue(EDGE_LAYERS);
            ArchPart part = state.getValue(ARCH_PART);
            Direction clicked = ray.getDirection();

            ArchPart nextPart = stepHorizontalCurve(part, facing, half, clicked, edgeLayers * 2.0, pixelStyle);
            if (nextPart != null) {
                BlockPos nextPos = pos.relative(clicked);
                if (world.getBlockState(nextPos).canBeReplaced()) {
                    return PlacementOffset.success(nextPos, s -> s
                            .setValue(FACING, facing)
                            .setValue(HALF, half)
                            .setValue(EDGE_LAYERS, edgeLayers)
                            .setValue(ARCH_PART, nextPart));
                }
            }

            Direction dir = nearestValidDirectionAlongAxis(
                    pos, ray.getLocation(), facing.getClockWise().getAxis(),
                    d -> world.getBlockState(pos.relative(d)).canBeReplaced()
            );
            if (dir == null) {
                return PlacementOffset.fail();
            }
            return PlacementOffset.success(pos.relative(dir), s -> s
                    .setValue(FACING, facing)
                    .setValue(HALF, half)
                    .setValue(EDGE_LAYERS, edgeLayers)
                    .setValue(ARCH_PART, part));
        }
    }
}
