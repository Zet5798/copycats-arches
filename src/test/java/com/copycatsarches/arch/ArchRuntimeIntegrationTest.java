package com.copycatsarches.arch;

import com.copycatsarches.arch.ArchCurveCTHelper;
import com.copycatsarches.content.arch.AbstractCopycatArchBlock;
import com.copycatsarches.content.arch.ArchModelHelper;
import com.copycatsarches.content.arch.CopycatArchModelCore;
import com.copycatsarches.content.arch.CopycatVerticalArchModelCore;
import com.copycatsarches.network.CyclePlacedArchEdgePacket;
import com.copycatsarches.registry.ModBlockEntities;
import com.copycatsarches.registry.ModBlocks;
import com.copycatsplus.copycats.CCBlockStateProperties.Side;
import com.copycatsplus.copycats.CCBlocks;
import com.copycatsplus.copycats.foundation.copycat.CCCopycatBlockEntity;
import com.copycatsplus.copycats.foundation.copycat.ICopycatBlock;
import com.copycatsplus.copycats.foundation.copycat.ICopycatBlockEntity;
import com.copycatsplus.copycats.foundation.copycat.model.FilteredBlockAndTintGetter;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.AssemblyTransform;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.CopycatRenderContext;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.MutableAABB;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.MutableCullFace;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.MutableQuad;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.MutableUV;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.MutableVec3;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.MutableVertex;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.quad.QuadAutoCull;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.quad.QuadTransform;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.quad.QuadUVUpdate;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;
import com.simibubi.create.foundation.block.connected.SimpleCTBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.copycatsarches.arch.ModBlockStateProperties.*;
import static org.junit.jupiter.api.Assertions.*;

class ArchRuntimeIntegrationTest {

    @Test
    void blocksAndBlockEntitiesRegisterAndCreateValidCopycatBE() {
        assertTrue(BuiltInRegistries.BLOCK.containsKey(ModBlocks.COPYCAT_ARCH.getId()));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(ModBlocks.COPYCAT_ARCH_LAYER.getId()));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(ModBlocks.COPYCAT_VERTICAL_ARCH.getId()));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(ModBlocks.COPYCAT_VERTICAL_ARCH_LAYER.getId()));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(ModBlocks.COPYCAT_PIXEL_ARCH.getId()));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(ModBlocks.COPYCAT_PIXEL_ARCH_LAYER.getId()));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(ModBlocks.COPYCAT_PIXEL_VERTICAL_ARCH.getId()));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(ModBlocks.COPYCAT_PIXEL_VERTICAL_ARCH_LAYER.getId()));
        assertTrue(BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(ModBlockEntities.ARCH_COPYCAT.getId()));

        for (var blockEntry : List.of(
                ModBlocks.COPYCAT_ARCH,
                ModBlocks.COPYCAT_ARCH_LAYER,
                ModBlocks.COPYCAT_VERTICAL_ARCH,
                ModBlocks.COPYCAT_VERTICAL_ARCH_LAYER,
                ModBlocks.COPYCAT_PIXEL_ARCH,
                ModBlocks.COPYCAT_PIXEL_ARCH_LAYER,
                ModBlocks.COPYCAT_PIXEL_VERTICAL_ARCH,
                ModBlocks.COPYCAT_PIXEL_VERTICAL_ARCH_LAYER)) {
            BlockEntity be = blockEntry.get().newBlockEntity(BlockPos.ZERO, blockEntry.getDefaultState());
            assertNotNull(be, "Null BE for " + blockEntry.getId());
            assertInstanceOf(ICopycatBlockEntity.class, be);
            assertEquals(ModBlockEntities.ARCH_COPYCAT.get(), be.getType());
        }

        // Adjacent 2x2 MID & TIP / LEG segments have matching touching face shapes for CT & occlusion (smooth and pixel)
        for (var blockEntry : List.of(ModBlocks.COPYCAT_ARCH, ModBlocks.COPYCAT_PIXEL_ARCH)) {
            BlockState archState = blockEntry.getDefaultState()
                    .setValue(FACING, Direction.SOUTH)
                    .setValue(HALF, Half.TOP)
                    .setValue(ARCH_PART, ArchPart.ARCH_2X2_MID);
            BlockState tipState = archState.setValue(ARCH_PART, ArchPart.ARCH_2X2_TIP);
            BlockState legState = archState.setValue(ARCH_PART, ArchPart.ARCH_2X2_LEG);

            VoxelShape midNorth = archState.getFaceOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.NORTH);
            VoxelShape tipSouth = tipState.getFaceOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.SOUTH);
            assertFalse(Shapes.joinIsNotEmpty(midNorth, tipSouth, BooleanOp.NOT_SAME),
                    "MID NORTH face and TIP SOUTH face must match exactly for " + blockEntry.getId());

            VoxelShape midDown = archState.getFaceOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.DOWN);
            VoxelShape legUp = legState.getFaceOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.UP);
            assertFalse(Shapes.joinIsNotEmpty(midDown, legUp, BooleanOp.NOT_SAME),
                    "MID DOWN face and LEG UP face must match exactly for " + blockEntry.getId());
        }
    }

    @Test
    void structureTransformsRoundTripAndPreserveShapeBounds() {
        BlockState hArch = ModBlocks.COPYCAT_ARCH.getDefaultState()
                .setValue(FACING, Direction.SOUTH)
                .setValue(HALF, Half.TOP)
                .setValue(ARCH_PART, ArchPart.ARCH_1X2_CROWN);

        StructureTransform yaw90 = new StructureTransform(BlockPos.ZERO, Direction.Axis.Y, Rotation.CLOCKWISE_90, Mirror.NONE);
        BlockState yawed = ModBlocks.COPYCAT_ARCH.get().transform(hArch, yaw90);
        assertEquals(Direction.WEST, yawed.getValue(FACING));
        assertEquals(Half.TOP, yawed.getValue(HALF));
        assertEquals(ArchPart.ARCH_1X2_CROWN, yawed.getValue(ARCH_PART));

        StructureTransform rollZ90 = new StructureTransform(BlockPos.ZERO, Direction.Axis.Z, Rotation.CLOCKWISE_90, Mirror.NONE);
        BlockState rolledToVert = ModBlocks.COPYCAT_ARCH.get().transform(hArch, rollZ90);
        assertEquals(ModBlocks.COPYCAT_VERTICAL_ARCH.get(), rolledToVert.getBlock());
        assertEquals(ArchPart.ARCH_1X2_CROWN, rolledToVert.getValue(ARCH_PART));

        StructureTransform pitchX90 = new StructureTransform(BlockPos.ZERO, Direction.Axis.X, Rotation.CLOCKWISE_90, Mirror.NONE);
        BlockState pitched = ModBlocks.COPYCAT_ARCH.get().transform(hArch, pitchX90);
        assertEquals(ModBlocks.COPYCAT_ARCH.get(), pitched.getBlock());
        assertEquals(ArchPart.ARCH_2X1_BASE, pitched.getValue(ARCH_PART));

        BlockState vLayer = ModBlocks.COPYCAT_VERTICAL_ARCH_LAYER.getDefaultState()
                .setValue(FACING, Direction.SOUTH)
                .setValue(HALF, Half.TOP)
                .setValue(LAYERS, 3)
                .setValue(ARCH_PART, ArchPart.ARCH_2X2_TIP);
        BlockState hLayer = ModBlocks.COPYCAT_VERTICAL_ARCH_LAYER.get().transform(vLayer, rollZ90);
        assertEquals(ModBlocks.COPYCAT_ARCH_LAYER.get(), hLayer.getBlock());
        assertEquals(3, hLayer.getValue(LAYERS));
        assertEquals(Side.RIGHT, hLayer.getValue(SIDE));

        BlockState pixelH = ModBlocks.COPYCAT_PIXEL_ARCH.getDefaultState()
                .setValue(FACING, Direction.SOUTH)
                .setValue(HALF, Half.TOP)
                .setValue(ARCH_PART, ArchPart.ARCH_1X2_CROWN);
        BlockState pixelV = ModBlocks.COPYCAT_PIXEL_ARCH.get().transform(pixelH, rollZ90);
        assertEquals(ModBlocks.COPYCAT_PIXEL_VERTICAL_ARCH.get(), pixelV.getBlock());
        assertEquals(ArchPart.ARCH_1X2_CROWN, pixelV.getValue(ARCH_PART));

        BlockState pixelVLayer = ModBlocks.COPYCAT_PIXEL_VERTICAL_ARCH_LAYER.getDefaultState()
                .setValue(FACING, Direction.SOUTH)
                .setValue(HALF, Half.TOP)
                .setValue(LAYERS, 3)
                .setValue(ARCH_PART, ArchPart.ARCH_2X2_TIP);
        BlockState pixelHLayer = ModBlocks.COPYCAT_PIXEL_VERTICAL_ARCH_LAYER.get().transform(pixelVLayer, rollZ90);
        assertEquals(ModBlocks.COPYCAT_PIXEL_ARCH_LAYER.get(), pixelHLayer.getBlock());
        assertEquals(3, pixelHLayer.getValue(LAYERS));
        assertEquals(Side.RIGHT, pixelHLayer.getValue(SIDE));
    }

    @Test
    void modelAssemblyProducesValidBoundedPiecesForAllPartsAndLayers() {
        List<RecordedPiece> recorded = new ArrayList<>();
        CopycatRenderContext mockContext = new CopycatRenderContext() {
            @Override
            public void assemblePiece(@NotNull AssemblyTransform assemblyTransform, MutableVec3 offset, MutableAABB select, MutableCullFace cull) {
                assemblePiece(assemblyTransform, offset, select, cull, new QuadTransform[0]);
            }

            @Override
            public void assemblePiece(@NotNull AssemblyTransform assemblyTransform, MutableVec3 offset, MutableAABB select, MutableCullFace cull, QuadTransform... transforms) {
                assemblyTransform.apply(select);
                assemblyTransform.apply(offset);
                assemblyTransform.apply(cull);
                recorded.add(new RecordedPiece(select.toAABB(), offset.toVec3()));
            }

            @Override
            public void assembleAll() {
            }

            @Override
            public void assembleRaw(AABB crop, Vec3 move) {
            }

            @Override
            public void assembleRaw(AABB crop, Vec3 move, QuadTransform... transforms) {
            }
        };

        for (boolean pixel : new boolean[]{false, true}) {
            for (int edgeLayers : new int[]{0, 2, 4, 7}) {
                double edgeVoxels = edgeLayers * 2.0;
                for (ArchSpan span : ArchSpan.values()) {
                    for (ArchPart part : span.partsForEdge(edgeVoxels, pixel)) {
                        for (int layers : new int[]{1, 4, 8}) {
                            for (boolean enhanced : new boolean[]{false, true}) {
                                recorded.clear();
                                ArchModelHelper.assembleArch(mockContext, t -> t.flipY(true).rotateY(90), part, layers, edgeVoxels, pixel, enhanced);
                                assertFalse(recorded.isEmpty(), "No pieces assembled for " + part + " layers=" + layers + " edge=" + edgeLayers + " pixel=" + pixel);
                                for (RecordedPiece piece : recorded) {
                                    assertTrue(piece.select().minX >= -1e-6 && piece.select().maxX <= 1.0 + 1e-6, "select X out of [0,1]: " + piece.select());
                                    assertTrue(piece.select().minY >= -1e-6 && piece.select().maxY <= 1.0 + 1e-6, "select Y out of [0,1]: " + piece.select());
                                    assertTrue(piece.select().minZ >= -1e-6 && piece.select().maxZ <= 1.0 + 1e-6, "select Z out of [0,1]: " + piece.select());
                                    assertTrue(Double.isFinite(piece.offset().x) && Double.isFinite(piece.offset().y) && Double.isFinite(piece.offset().z));
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    void slabEdgeThicknessMatchesAdjacentSlabHalfFace() {
        for (var blockEntry : List.of(ModBlocks.COPYCAT_ARCH, ModBlocks.COPYCAT_PIXEL_ARCH)) {
            BlockState topSlabArch = blockEntry.getDefaultState()
                    .setValue(FACING, Direction.SOUTH)
                    .setValue(HALF, Half.TOP)
                    .setValue(EDGE_LAYERS, 4)
                    .setValue(ARCH_PART, ArchPart.ARCH_1X1);

            VoxelShape topArchNorth = topSlabArch.getFaceOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.NORTH);
            VoxelShape topSlabNorth = Shapes.box(0.0, 0.5, 0.0, 1.0, 1.0, 1.0).getFaceShape(Direction.NORTH);
            assertFalse(Shapes.joinIsNotEmpty(topArchNorth, topSlabNorth, BooleanOp.NOT_SAME),
                    "8px top arch tip face must match a top slab face for " + blockEntry.getId());

            BlockState bottomSlabArch = topSlabArch.setValue(HALF, Half.BOTTOM);
            VoxelShape bottomArchNorth = bottomSlabArch.getFaceOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.NORTH);
            VoxelShape bottomSlabNorth = Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0).getFaceShape(Direction.NORTH);
            assertFalse(Shapes.joinIsNotEmpty(bottomArchNorth, bottomSlabNorth, BooleanOp.NOT_SAME),
                    "8px bottom arch tip face must match a bottom slab face for " + blockEntry.getId());
        }
    }

    @Test
    void fullBlockFilterRejectsNonFullAndCopycatItems() {
        var arch = ModBlocks.COPYCAT_ARCH.get();
        var layer = ModBlocks.COPYCAT_ARCH_LAYER.get();

        assertNotNull(arch.getAcceptedBlockState(null, BlockPos.ZERO, new ItemStack(Blocks.STONE), Direction.NORTH));
        assertNotNull(layer.getAcceptedBlockState(null, BlockPos.ZERO, new ItemStack(Blocks.OAK_PLANKS), Direction.UP));

        assertNull(arch.getAcceptedBlockState(null, BlockPos.ZERO, ModBlocks.COPYCAT_ARCH.asStack(), Direction.NORTH));
        assertNull(layer.getAcceptedBlockState(null, BlockPos.ZERO, ModBlocks.COPYCAT_ARCH_LAYER.asStack(), Direction.NORTH));
        assertNull(layer.getAcceptedBlockState(null, BlockPos.ZERO, CCBlocks.COPYCAT_SLAB.asStack(), Direction.NORTH));
        assertNull(arch.getAcceptedBlockState(null, BlockPos.ZERO, AllBlocks.COPYCAT_PANEL.asStack(), Direction.NORTH));
        assertNull(arch.getAcceptedBlockState(null, BlockPos.ZERO, AllBlocks.COPYCAT_BASE.asStack(), Direction.NORTH));
        assertNull(arch.getAcceptedBlockState(null, BlockPos.ZERO, new ItemStack(Items.STICK), Direction.NORTH));

        assertTrue(AbstractCopycatArchBlock.isFullCopycatMaterial(Blocks.STONE.defaultBlockState(), EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
        assertFalse(AbstractCopycatArchBlock.isFullCopycatMaterial(Blocks.OAK_SLAB.defaultBlockState(), EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
        assertFalse(AbstractCopycatArchBlock.isFullCopycatMaterial(Blocks.STONE_STAIRS.defaultBlockState(), EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
        assertFalse(AbstractCopycatArchBlock.isFullCopycatMaterial(Blocks.HOPPER.defaultBlockState(), EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
    }

    @Test
    void archLayerStacksFromInnerFaceAndCurvedHitsWhileRespectingOuterFaces() {
        // SIDE=LEFT with FACING=SOUTH grows toward CCW = EAST
        assertTrue(AbstractCopycatArchBlock.canStackLayerHit(
                Direction.EAST, Direction.EAST, BlockPos.ZERO, new Vec3(0.25, 0.5, 0.5)));

        // Hitting a curved inner step (UP face strictly inside block bounds) still stacks a layer
        assertTrue(AbstractCopycatArchBlock.canStackLayerHit(
                Direction.EAST, Direction.UP, BlockPos.ZERO, new Vec3(0.125, 0.45, 0.65)));

        // Hitting outer SOUTH wall (z = 1.0) places behind rather than falsely stacking a layer
        assertFalse(AbstractCopycatArchBlock.canStackLayerHit(
                Direction.EAST, Direction.SOUTH, BlockPos.ZERO, new Vec3(0.125, 0.5, 1.0)));

        // Vertical arch layer growing UP accepts both UP growth face and curved inner NORTH hits inside (0,1)^3
        assertTrue(AbstractCopycatArchBlock.canStackLayerHit(
                Direction.UP, Direction.UP, BlockPos.ZERO, new Vec3(0.5, 0.25, 0.5)));
        assertTrue(AbstractCopycatArchBlock.canStackLayerHit(
                Direction.UP, Direction.NORTH, BlockPos.ZERO, new Vec3(0.5, 0.125, 0.4)));
        assertFalse(AbstractCopycatArchBlock.canStackLayerHit(
                Direction.UP, Direction.SOUTH, BlockPos.ZERO, new Vec3(0.5, 0.125, 1.0)));
    }

    @Test
    void placedEdgeCyclingSkipsEmptyInnerStatesAndPreservesValidParts() {
        BlockState arch = ModBlocks.COPYCAT_ARCH.getDefaultState()
                .setValue(EDGE_LAYERS, 0)
                .setValue(ARCH_PART, ArchPart.ARCH_1X1);
        assertEquals(1, CyclePlacedArchEdgePacket.cycleEdgeState(arch, false).getValue(EDGE_LAYERS));
        assertEquals(7, CyclePlacedArchEdgePacket.cycleEdgeState(arch, true).getValue(EDGE_LAYERS));

        BlockState inner = ModBlocks.COPYCAT_ARCH.getDefaultState()
                .setValue(EDGE_LAYERS, 7)
                .setValue(ARCH_PART, ArchPart.ARCH_3X3_INNER);
        // Skipping 0 and 1 (where 3x3_inner is empty) jumps cleanly from 7 -> 2
        assertEquals(2, CyclePlacedArchEdgePacket.cycleEdgeState(inner, false).getValue(EDGE_LAYERS));

        BlockState layerInner = ModBlocks.COPYCAT_ARCH_LAYER.getDefaultState()
                .setValue(EDGE_PROFILE, EdgeProfile.QUARTER)
                .setValue(ARCH_PART, ArchPart.ARCH_3X3_INNER);
        assertEquals(EdgeProfile.SLAB, CyclePlacedArchEdgePacket.cycleEdgeState(layerInner, false).getValue(EDGE_PROFILE));
        // Cycling backward from QUARTER skips SHARP (0px) and wraps to SLAB
        assertEquals(EdgeProfile.SLAB, CyclePlacedArchEdgePacket.cycleEdgeState(layerInner, true).getValue(EDGE_PROFILE));

        BlockState pixelInner = ModBlocks.COPYCAT_PIXEL_ARCH.getDefaultState()
                .setValue(EDGE_LAYERS, 7)
                .setValue(ARCH_PART, ArchPart.ARCH_3X3_INNER);
        BlockState nextPixelInner = CyclePlacedArchEdgePacket.cycleEdgeState(pixelInner, false);
        assertTrue(ArchPart.ARCH_3X3_INNER.isNonEmpty(nextPixelInner.getValue(EDGE_LAYERS) * 2.0, true));
    }

    @Test
    void verticalArchCornerHasContinuousQuadsAndOneToOneTexelScale() {
        List<ArchCurveMath.CurveSlice> cornerSlices = ArchCurveMath.buildCurveSlices(
                ArchPart.ARCH_3X3_CORNER.profile(0.0), ArchCurveMath.ENHANCED_CURVE_STEPS);
        assertEquals(8, cornerSlices.size());
        for (ArchCurveMath.CurveSlice slice : cornerSlices) {
            assertEquals(slice.chordLength(), slice.v1() - slice.v0(), 1e-6,
                    "Short corner segments should keep 1:1 texel scale rather than squishing 16px");
        }

        for (ArchPart part : List.of(ArchPart.ARCH_3X3_CROWN, ArchPart.ARCH_3X3_CORNER, ArchPart.ARCH_3X3_SHOULDER)) {
            CopycatRenderContext checkCtx = new CopycatRenderContext() {
                @Override
                public void assemblePiece(@NotNull AssemblyTransform assemblyTransform, MutableVec3 offset, MutableAABB select, MutableCullFace cull) {
                    assemblePiece(assemblyTransform, offset, select, cull, new QuadTransform[0]);
                }

                @Override
                public void assemblePiece(@NotNull AssemblyTransform assemblyTransform, MutableVec3 offset, MutableAABB select, MutableCullFace cull, QuadTransform... transforms) {
                    assemblyTransform.apply(select);
                    assemblyTransform.apply(offset);
                    assemblyTransform.apply(cull);
                    for (Direction face : Direction.values()) {
                        if (cull.isCulled(face)) continue;
                        MutableQuad quad = makeFaceQuad(select, offset, face);
                        assemblyTransform.apply(quad);
                        quad.undoMutate();
                        for (QuadTransform tr : transforms) {
                            if (tr instanceof QuadUVUpdate u) {
                                for (QuadTransform inner : u.transforms()) {
                                    inner.transformQuad(quad, null);
                                }
                            } else {
                                tr.transformQuad(quad, null);
                            }
                        }
                        QuadAutoCull.BLOCK.transformQuad(quad, null);
                        quad.mutate();
                        for (MutableVertex vertex : quad.vertices) {
                            assertTrue(vertex.xyz.x >= -1e-5 && vertex.xyz.x <= 1.0 + 1e-5, part + " X OOB: " + vertex.xyz.x);
                            assertTrue(vertex.xyz.y >= -1e-5 && vertex.xyz.y <= 1.0 + 1e-5, part + " Y OOB: " + vertex.xyz.y);
                            assertTrue(vertex.xyz.z >= -1e-5 && vertex.xyz.z <= 1.0 + 1e-5, part + " Z OOB: " + vertex.xyz.z);
                        }
                    }
                }

                @Override public void assembleAll() {}
                @Override public void assembleRaw(AABB crop, Vec3 move) {}
                @Override public void assembleRaw(AABB crop, Vec3 move, QuadTransform... transforms) {}
            };
            ArchModelHelper.assembleArch(checkCtx, t -> t.rotateZ(-90), part, 8, 0.0, true);
            ArchModelHelper.assembleArch(checkCtx, t -> t.rotateZ(-90), part, 8, 0.0, true, false);
        }
    }

    @Test
    void threeByThreePixelArchesConnectCoplanarFacesWhileRejectingBackToBackArches() {
        BlockState casing = AllBlocks.ANDESITE_CASING.getDefaultState();
        SimpleCTBehaviour ct = new SimpleCTBehaviour(AllSpriteShifts.ANDESITE_CASING);
        var fullReq = ConnectedTextureBehaviour.ContextRequirement.builder().all().build();

        // 3x3 vertical pixel arch (FACING = SOUTH) on UP face must connect across all 5 parts
        List<ArchSpan.PlacementTarget> vertTargets = ArchSpan.SPAN_3X3.getVerticalTargets(BlockPos.ZERO, Direction.SOUTH, -1, 0.0, true);
        TestArchWorld vertWorld = new TestArchWorld();
        for (var t : vertTargets) {
            BlockState st = ModBlocks.COPYCAT_PIXEL_VERTICAL_ARCH.getDefaultState()
                    .setValue(FACING, Direction.SOUTH)
                    .setValue(ARCH_PART, t.part());
            vertWorld.put(t.pos(), st, casing);
        }

        for (var t : vertTargets) {
            var ctx = ct.buildContext(vertWorld.filteredFor(t.pos()), t.pos(), casing, Direction.UP, fullReq);
            switch (t.part()) {
                case ARCH_3X3_TIP -> assertTrue(ctx.down && !ctx.up && !ctx.left && !ctx.right, "TIP UP CT mismatch");
                case ARCH_3X3_CROWN -> assertTrue(ctx.up && ctx.down && !ctx.left && !ctx.right, "CROWN UP CT mismatch");
                case ARCH_3X3_CORNER -> {
                    assertTrue(ctx.up && ctx.left && !ctx.down && !ctx.right, "CORNER UP CT mismatch");
                    assertFalse(ctx.topLeft, "Empty INNER corner should preserve inner concave corner vertex");
                }
                case ARCH_3X3_SHOULDER -> assertTrue(ctx.left && ctx.right && !ctx.up && !ctx.down, "SHOULDER UP CT mismatch");
                case ARCH_3X3_LEG -> assertTrue(ctx.right && !ctx.left && !ctx.up && !ctx.down, "LEG UP CT mismatch");
                default -> fail("Unexpected 3x3 edge=0 part: " + t.part());
            }
        }

        // 3x3 horizontal pixel arch (FACING = WEST, HALF = TOP) on SOUTH outer side face must connect across all 5 parts
        List<ArchSpan.PlacementTarget> horizTargets = ArchSpan.SPAN_3X3.getHorizontalTargets(BlockPos.ZERO, Direction.WEST, Half.TOP, -1, 0.0, true);
        TestArchWorld horizWorld = new TestArchWorld();
        for (var t : horizTargets) {
            BlockState st = ModBlocks.COPYCAT_PIXEL_ARCH.getDefaultState()
                    .setValue(FACING, Direction.WEST)
                    .setValue(HALF, Half.TOP)
                    .setValue(ARCH_PART, t.part());
            horizWorld.put(t.pos(), st, casing);
        }
        for (var t : horizTargets) {
            var ctx = ct.buildContext(horizWorld.filteredFor(t.pos()), t.pos(), casing, Direction.SOUTH, fullReq);
            assertTrue(ctx.up || ctx.down || ctx.left || ctx.right, t.part() + " must connect on side wall");
        }

        // Two separate 1x1 arches placed back-to-back must NOT falsely connect along opposing 16px vs 2px ends
        TestArchWorld backToBackWorld = new TestArchWorld();
        BlockState oneByOne = ModBlocks.COPYCAT_PIXEL_ARCH.getDefaultState().setValue(FACING, Direction.SOUTH).setValue(HALF, Half.BOTTOM);
        backToBackWorld.put(BlockPos.ZERO, oneByOne, casing);
        backToBackWorld.put(BlockPos.ZERO.south(), oneByOne, casing);
        assertTrue(ModBlocks.COPYCAT_PIXEL_ARCH.get().isIgnoredConnectivitySide(
                backToBackWorld, oneByOne, Direction.WEST, BlockPos.ZERO.south(), BlockPos.ZERO, casing));
    }

    @Test
    void curveVirtualCTConnectsMultiBlockInnerCurvesAndPixelRisersContinuously() {
        BlockState casing = AllBlocks.ANDESITE_CASING.getDefaultState();
        SimpleCTBehaviour ct = new SimpleCTBehaviour(AllSpriteShifts.ANDESITE_CASING);
        var req = ConnectedTextureBehaviour.ContextRequirement.builder().horizontal().vertical().build();

        // Smooth 3x3 horizontal (HALF=BOTTOM and HALF=TOP) & vertical: every curved segment connects continuously
        CopycatArchModelCore horizCore = new CopycatArchModelCore();
        for (Half half : Half.values()) {
            List<ArchSpan.PlacementTarget> targets = ArchSpan.SPAN_3X3.getHorizontalTargets(BlockPos.ZERO, Direction.NORTH, half, -1, 0.0, false);
            TestArchWorld world = new TestArchWorld();
            for (var t : targets) {
                BlockState st = ModBlocks.COPYCAT_ARCH.getDefaultState()
                        .setValue(FACING, Direction.NORTH).setValue(HALF, half).setValue(ARCH_PART, t.part());
                world.put(t.pos(), st, casing);
            }
            for (var t : targets) {
                BlockState st = world.getBlockState(t.pos());
                AssemblyTransform xform = horizCore.archTransform(st);
                var set = ArchCurveCTHelper.collectTreadTangentPositions(world, t.pos(), st, xform, t.part(), 0.0, false, casing);
                var cw = TestArchWorld.filteredVirtualFor(world, t.pos(), st, set);
                Direction treadFace = ArchCurveCTHelper.transformFace(xform, Direction.UP);
                var ctx = ct.buildContext(cw, t.pos(), casing, treadFace, req);
                switch (t.part()) {
                    case ARCH_3X3_TIP, ARCH_3X3_LEG -> assertTrue(ctx.up ^ ctx.down, half + " end segment should connect on 1 curve edge: " + t.part());
                    case ARCH_3X3_CROWN, ARCH_3X3_CORNER, ARCH_3X3_SHOULDER -> assertTrue(ctx.up && ctx.down, half + " middle curve segment must connect both ends: " + t.part());
                    default -> fail("Unexpected part: " + t.part());
                }
            }
        }

        CopycatVerticalArchModelCore vertCore = new CopycatVerticalArchModelCore();
        List<ArchSpan.PlacementTarget> vertSmooth = ArchSpan.SPAN_3X3.getVerticalTargets(BlockPos.ZERO, Direction.EAST, -1, 0.0, false);
        TestArchWorld vertSmoothWorld = new TestArchWorld();
        for (var t : vertSmooth) {
            vertSmoothWorld.put(t.pos(), ModBlocks.COPYCAT_VERTICAL_ARCH.getDefaultState()
                    .setValue(FACING, Direction.EAST).setValue(ARCH_PART, t.part()), casing);
        }
        for (var t : vertSmooth) {
            BlockState st = vertSmoothWorld.getBlockState(t.pos());
            AssemblyTransform xform = vertCore.archTransform(st);
            var set = ArchCurveCTHelper.collectTreadTangentPositions(vertSmoothWorld, t.pos(), st, xform, t.part(), 0.0, false, casing);
            var cw = TestArchWorld.filteredVirtualFor(vertSmoothWorld, t.pos(), st, set);
            Direction curveFace = ArchCurveCTHelper.transformFace(xform, Direction.UP);
            var ctx = ct.buildContext(cw, t.pos(), casing, curveFace, req);
            switch (t.part()) {
                case ARCH_3X3_TIP, ARCH_3X3_LEG -> assertTrue(ctx.left ^ ctx.right, "Vertical end segment connects on 1 horizontal edge: " + t.part());
                case ARCH_3X3_CROWN, ARCH_3X3_CORNER, ARCH_3X3_SHOULDER -> assertTrue(ctx.left && ctx.right, "Vertical middle segment connects both curve ends: " + t.part());
                default -> fail("Unexpected part: " + t.part());
            }
        }

        // Smooth 1x2 and 2x1 horizontal & vertical: adjacent curve blocks connect across the joint
        for (ArchSpan twoSpan : new ArchSpan[]{ArchSpan.SPAN_1X2, ArchSpan.SPAN_2X1}) {
            List<ArchSpan.PlacementTarget> hTargets = twoSpan.getHorizontalTargets(BlockPos.ZERO, Direction.SOUTH, Half.BOTTOM, -1, 0.0, false);
            TestArchWorld hw = new TestArchWorld();
            for (var t : hTargets) {
                hw.put(t.pos(), ModBlocks.COPYCAT_ARCH.getDefaultState()
                        .setValue(FACING, Direction.SOUTH).setValue(HALF, Half.BOTTOM).setValue(ARCH_PART, t.part()), casing);
            }
            for (var t : hTargets) {
                BlockState st = hw.getBlockState(t.pos());
                AssemblyTransform xform = horizCore.archTransform(st);
                var set = ArchCurveCTHelper.collectTreadTangentPositions(hw, t.pos(), st, xform, t.part(), 0.0, false, casing);
                var cw = TestArchWorld.filteredVirtualFor(hw, t.pos(), st, set);
                var ctx = ct.buildContext(cw, t.pos(), casing, ArchCurveCTHelper.transformFace(xform, Direction.UP), req);
                assertTrue(ctx.up ^ ctx.down, twoSpan + " horizontal curve end must connect across seam: " + t.part());
            }
        }

        // Pixel 3x3 horizontal: treads connect along col (TIP<->CROWN<->CORNER) and risers connect vertically (CORNER<->SHOULDER<->LEG)
        List<ArchSpan.PlacementTarget> pixelHoriz = ArchSpan.SPAN_3X3.getHorizontalTargets(BlockPos.ZERO, Direction.SOUTH, Half.BOTTOM, -1, 0.0, true);
        TestArchWorld pixelWorld = new TestArchWorld();
        for (var t : pixelHoriz) {
            pixelWorld.put(t.pos(), ModBlocks.COPYCAT_PIXEL_ARCH.getDefaultState()
                    .setValue(FACING, Direction.SOUTH).setValue(HALF, Half.BOTTOM).setValue(ARCH_PART, t.part()), casing);
        }
        for (var t : pixelHoriz) {
            BlockState st = pixelWorld.getBlockState(t.pos());
            AssemblyTransform xform = horizCore.archTransform(st);
            var treadSet = ArchCurveCTHelper.collectTreadTangentPositions(pixelWorld, t.pos(), st, xform, t.part(), 0.0, true, casing);
            var riserSet = ArchCurveCTHelper.collectRiserTangentPositions(pixelWorld, t.pos(), st, xform, t.part(), 0.0, casing);
            if (t.part() == ArchPart.ARCH_3X3_CROWN) {
                var cw = TestArchWorld.filteredVirtualFor(pixelWorld, t.pos(), st, treadSet);
                var ctx = ct.buildContext(cw, t.pos(), casing, Direction.UP, req);
                assertTrue(ctx.up && ctx.down, "Pixel CROWN UP treads must connect both TIP and CORNER");
            } else if (t.part() == ArchPart.ARCH_3X3_SHOULDER) {
                var cw = TestArchWorld.filteredVirtualFor(pixelWorld, t.pos(), st, riserSet);
                var ctx = ct.buildContext(cw, t.pos(), casing, Direction.NORTH, req);
                assertTrue(ctx.up && ctx.down, "Pixel SHOULDER NORTH risers must connect both LEG and CORNER");
            }
        }
    }

    @Test
    void renderPassesPartitionAllQuadsExactlyWithoutOverlapsOrGaps() {
        record PieceSig(AABB select, Vec3 offset, int cullMask) {}
        for (boolean pixel : new boolean[]{false, true}) {
            for (int edgeLayers : new int[]{0, 2, 4}) {
                double edgeVoxels = edgeLayers * 2.0;
                for (ArchSpan span : ArchSpan.values()) {
                    for (ArchPart part : span.partsForEdge(edgeVoxels, pixel)) {
                        for (int layers : new int[]{1, 4, 8}) {
                            List<PieceSig> allPieces = new ArrayList<>();
                            List<PieceSig> splitPieces = new ArrayList<>();
                            for (ArchModelHelper.ArchRenderPass pass : ArchModelHelper.ArchRenderPass.values()) {
                                List<PieceSig> target = pass == ArchModelHelper.ArchRenderPass.ALL ? allPieces : splitPieces;
                                CopycatRenderContext rec = new CopycatRenderContext() {
                                    @Override
                                    public void assemblePiece(@NotNull AssemblyTransform at, MutableVec3 off, MutableAABB sel, MutableCullFace cull) {
                                        assemblePiece(at, off, sel, cull, new QuadTransform[0]);
                                    }

                                    @Override
                                    public void assemblePiece(@NotNull AssemblyTransform at, MutableVec3 off, MutableAABB sel, MutableCullFace cull, QuadTransform... tr) {
                                        int mask = 0;
                                        for (Direction d : Direction.values()) {
                                            if (cull.isCulled(d)) mask |= 1 << d.ordinal();
                                        }
                                        target.add(new PieceSig(sel.toAABB(), off.toVec3(), mask));
                                    }

                                    @Override public void assembleAll() {}
                                    @Override public void assembleRaw(AABB crop, Vec3 move) {}
                                    @Override public void assembleRaw(AABB crop, Vec3 move, QuadTransform... tr) {}
                                };
                                ArchModelHelper.assembleArch(rec, AssemblyTransform.IDENTITY, part, layers, edgeVoxels, pixel, true, pass);
                            }

                            if (!pixel) {
                                java.util.Map<PieceSig, Integer> allCounts = new java.util.HashMap<>();
                                for (PieceSig p : allPieces) allCounts.merge(p, 1, Integer::sum);
                                java.util.Map<PieceSig, Integer> splitCounts = new java.util.HashMap<>();
                                for (PieceSig p : splitPieces) splitCounts.merge(p, 1, Integer::sum);
                                assertEquals(allCounts, splitCounts, "Smooth passes mismatch for " + part + " layers=" + layers + " edge=" + edgeLayers);
                            } else {
                                // Every exposed face emitted by ALL must appear with identical face coverage across FLAT_ONLY + CURVE_TREADS + CURVE_RISERS
                                int allFaceCount = 0;
                                for (PieceSig p : allPieces) allFaceCount += 6 - Integer.bitCount(p.cullMask());
                                int splitFaceCount = 0;
                                for (PieceSig p : splitPieces) splitFaceCount += 6 - Integer.bitCount(p.cullMask());
                                assertEquals(allFaceCount, splitFaceCount, "Pixel exposed face count mismatch for " + part + " layers=" + layers);
                            }
                        }
                    }
                }
            }
        }
    }

    private static final class TestArchWorld implements net.minecraft.world.level.BlockAndTintGetter {
        private final java.util.Map<BlockPos, BlockState> states = new java.util.HashMap<>();
        private final java.util.Map<BlockPos, CCCopycatBlockEntity> bes = new java.util.HashMap<>();

        void put(BlockPos pos, BlockState state, BlockState mat) {
            states.put(pos, state);
            CCCopycatBlockEntity be = new CCCopycatBlockEntity(ModBlockEntities.ARCH_COPYCAT.get(), pos, state);
            be.setMaterialInternal(mat);
            bes.put(pos, be);
        }

        FilteredBlockAndTintGetter filteredFor(BlockPos pos) {
            BlockState st = getBlockState(pos);
            ICopycatBlock cb = (ICopycatBlock) st.getBlock();
            return new FilteredBlockAndTintGetter(this, targetPos -> cb.canConnectTexturesToward(this, pos, targetPos, st));
        }

        static FilteredBlockAndTintGetter filteredVirtualFor(net.minecraft.world.level.BlockAndTintGetter realWorld,
                                                                 BlockPos pos,
                                                                 BlockState st,
                                                                 java.util.Set<BlockPos> set) {
            var cw = ArchCurveCTHelper.createVirtualCTWorld(realWorld, pos, st, realWorld.getBlockEntity(pos), set);
            ICopycatBlock cb = (ICopycatBlock) st.getBlock();
            return new FilteredBlockAndTintGetter(cw, targetPos -> cb.canConnectTexturesToward(cw, pos, targetPos, st));
        }

        @Override public float getShade(Direction dir, boolean shade) { return 1.0f; }
        @Override public net.minecraft.world.level.lighting.LevelLightEngine getLightEngine() { return null; }
        @Override public int getBlockTint(BlockPos pos, net.minecraft.world.level.ColorResolver resolver) { return 0; }
        @Override public BlockEntity getBlockEntity(BlockPos pos) { return bes.get(pos); }
        @Override public BlockState getBlockState(BlockPos pos) { return states.getOrDefault(pos, Blocks.AIR.defaultBlockState()); }
        @Override public net.minecraft.world.level.material.FluidState getFluidState(BlockPos pos) { return net.minecraft.world.level.material.Fluids.EMPTY.defaultFluidState(); }
        @Override public int getHeight() { return 256; }
        @Override public int getMinBuildHeight() { return 0; }
    }

    private static MutableQuad makeFaceQuad(MutableAABB sel, MutableVec3 off, Direction face) {
        AABB box = sel.toAABB();
        double dx = off.x - sel.minX, dy = off.y - sel.minY, dz = off.z - sel.minZ;
        double x0 = box.minX + dx, x1 = box.maxX + dx;
        double y0 = box.minY + dy, y1 = box.maxY + dy;
        double z0 = box.minZ + dz, z1 = box.maxZ + dz;
        List<MutableVertex> v = switch (face) {
            case UP -> List.of(
                    new MutableVertex(new MutableVec3(x0, y1, z0), new MutableUV(0, 0)),
                    new MutableVertex(new MutableVec3(x0, y1, z1), new MutableUV(0, 1)),
                    new MutableVertex(new MutableVec3(x1, y1, z1), new MutableUV(1, 1)),
                    new MutableVertex(new MutableVec3(x1, y1, z0), new MutableUV(1, 0))
            );
            case DOWN -> List.of(
                    new MutableVertex(new MutableVec3(x0, y0, z1), new MutableUV(0, 0)),
                    new MutableVertex(new MutableVec3(x0, y0, z0), new MutableUV(0, 1)),
                    new MutableVertex(new MutableVec3(x1, y0, z0), new MutableUV(1, 1)),
                    new MutableVertex(new MutableVec3(x1, y0, z1), new MutableUV(1, 0))
            );
            case NORTH -> List.of(
                    new MutableVertex(new MutableVec3(x1, y1, z0), new MutableUV(0, 0)),
                    new MutableVertex(new MutableVec3(x1, y0, z0), new MutableUV(0, 1)),
                    new MutableVertex(new MutableVec3(x0, y0, z0), new MutableUV(1, 1)),
                    new MutableVertex(new MutableVec3(x0, y1, z0), new MutableUV(1, 0))
            );
            case SOUTH -> List.of(
                    new MutableVertex(new MutableVec3(x0, y1, z1), new MutableUV(0, 0)),
                    new MutableVertex(new MutableVec3(x0, y0, z1), new MutableUV(0, 1)),
                    new MutableVertex(new MutableVec3(x1, y0, z1), new MutableUV(1, 1)),
                    new MutableVertex(new MutableVec3(x1, y1, z1), new MutableUV(1, 0))
            );
            case WEST -> List.of(
                    new MutableVertex(new MutableVec3(x0, y1, z0), new MutableUV(0, 0)),
                    new MutableVertex(new MutableVec3(x0, y0, z0), new MutableUV(0, 1)),
                    new MutableVertex(new MutableVec3(x0, y0, z1), new MutableUV(1, 1)),
                    new MutableVertex(new MutableVec3(x0, y1, z1), new MutableUV(1, 0))
            );
            case EAST -> List.of(
                    new MutableVertex(new MutableVec3(x1, y1, z1), new MutableUV(0, 0)),
                    new MutableVertex(new MutableVec3(x1, y0, z1), new MutableUV(0, 1)),
                    new MutableVertex(new MutableVec3(x1, y0, z0), new MutableUV(1, 1)),
                    new MutableVertex(new MutableVec3(x1, y1, z0), new MutableUV(1, 0))
            );
        };
        return new MutableQuad(v, face);
    }

    private record RecordedPiece(AABB select, Vec3 offset) {
    }
}
