package com.copycatsarches.content.arch;

import com.copycatsarches.arch.ArchPart;
import com.copycatsarches.arch.ArchPlacementState;
import com.copycatsarches.arch.ArchSpan;
import com.copycatsarches.arch.ArchTransformUtils;
import com.copycatsarches.registry.ModShapes;
import com.copycatsplus.copycats.CCBlockStateProperties.Side;
import com.copycatsplus.copycats.foundation.copycat.ICopycatBlock;
import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.List;

import static com.copycatsarches.arch.ModBlockStateProperties.*;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class CopycatArchLayerBlock extends AbstractCopycatArchBlock implements SpecialBlockItemRequirement {

    public CopycatArchLayerBlock(Properties properties) {
        this(properties, false);
    }

    public CopycatArchLayerBlock(Properties properties, boolean pixelStyle) {
        super(properties, pixelStyle);
        registerDefaultState(defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(HALF, Half.TOP)
                .setValue(SIDE, Side.LEFT)
                .setValue(LAYERS, 1)
                .setValue(EDGE_PROFILE, EdgeProfile.SHARP)
                .setValue(ARCH_PART, ArchPart.ARCH_1X1)
        );
    }

    @Override
    public double getEdgeVoxels(BlockState state) {
        return state.getValue(EDGE_PROFILE).edgeVoxels();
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
        super.createBlockStateDefinition(builder.add(FACING, HALF, SIDE, LAYERS, EDGE_PROFILE, ARCH_PART));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState stateForPlacement = super.getStateForPlacement(context);
        if (stateForPlacement == null) {
            return null;
        }
        BlockPos pos = context.getClickedPos();
        BlockState existing = context.getLevel().getBlockState(pos);
        if (existing.is(this)) {
            return existing.getValue(LAYERS) < 8 ? existing.cycle(LAYERS) : existing;
        }

        Player player = context.getPlayer();
        ArchPlacementState.Selection selection = ArchPlacementState.getSelection(player);
        EdgeProfile edgeProfile = EdgeProfile.nearestFromLayers(selection.edgeLayers());
        ArchPart part = getInitialArchPart(selection, edgeProfile.edgeVoxels(), isPixelArch());

        Direction facing = context.getHorizontalDirection();
        return stateForPlacement
                .setValue(FACING, facing)
                .setValue(HALF, computeHorizontalHalf(context))
                .setValue(SIDE, computeSide(context, facing))
                .setValue(EDGE_PROFILE, edgeProfile)
                .setValue(ARCH_PART, part);
    }

    private static Side computeSide(BlockPlaceContext context, Direction facing) {
        Direction clickedFace = context.getClickedFace();
        if (clickedFace == facing.getCounterClockWise()) {
            return Side.LEFT;
        }
        if (clickedFace == facing.getClockWise()) {
            return Side.RIGHT;
        }
        Direction towardRight = facing.getCounterClockWise();
        Vec3 local = context.getClickLocation().subtract(Vec3.atLowerCornerOf(context.getClickedPos()));
        double proj = local.x * towardRight.getStepX() + local.z * towardRight.getStepZ();
        if (towardRight.getAxisDirection() == Direction.AxisDirection.NEGATIVE) {
            proj += 1.0;
        }
        return proj > 0.5 ? Side.RIGHT : Side.LEFT;
    }

    @SuppressWarnings("deprecation")
    @Override
    public boolean canBeReplaced(@NotNull BlockState state, BlockPlaceContext context) {
        ItemStack itemstack = context.getItemInHand();
        if (!itemstack.is(this.asItem()) || state.getValue(LAYERS) >= 8) {
            return false;
        }
        return canStackLayer(context, getLayerGrowthFace(state));
    }

    private static Direction getLayerGrowthFace(BlockState state) {
        Direction facing = state.getValue(FACING);
        return state.getValue(SIDE) == Side.LEFT
                ? facing.getCounterClockWise()
                : facing.getClockWise();
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        return sneakWrenchLayer(state, context, LAYERS);
    }

    @Override
    public ItemRequirement getRequiredItems(BlockState state, BlockEntity blockEntity) {
        return ICopycatBlock.getRequiredItemsForLayer(state, LAYERS);
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return ModShapes.getArchLayer(
                state.getValue(FACING),
                state.getValue(HALF),
                state.getValue(SIDE),
                state.getValue(LAYERS),
                state.getValue(EDGE_PROFILE),
                state.getValue(ARCH_PART),
                isPixelArch()
        );
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(LAYERS) == 8 ? 0.2f : 1.0f;
    }

    @Override
    public BlockState transform(BlockState state, StructureTransform transform) {
        return ArchTransformUtils.transformArch(state, transform, true);
    }
}
