package com.copycatsarches.arch;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ArchCurveMathTest {

    @Test
    void allActiveArchPartsAcrossAllEdgeThicknessesProduceValidProfiles() {
        for (int edgeLayers = 0; edgeLayers <= ArchCurveMath.MAX_EDGE_LAYERS; edgeLayers++) {
            double edgeVoxels = edgeLayers * 2.0;
            for (ArchSpan span : ArchSpan.values()) {
                ArchPart[] activeParts = span.partsForEdge(edgeVoxels);
                assertTrue(activeParts.length >= 1, span + " must have at least one active part at edge=" + edgeLayers);

                for (ArchPart part : activeParts) {
                    ArchCurveMath.CellProfile profile = part.profile(edgeVoxels);
                    assertTrue(profile.isNonEmpty(), part + " must be non-empty at edge=" + edgeLayers);

                    if (profile.hasCurve()) {
                        assertTrue(profile.zEnter() >= 0.0 && profile.zEnter() < profile.zExit(), part + " zEnter < zExit");
                        assertTrue(profile.zExit() <= 16.0, part + " zExit <= 16");
                        assertTrue(profile.yEnter() >= 0.0 && profile.yEnter() < profile.yExit(), part + " yEnter < yExit");
                        assertTrue(profile.yExit() <= 16.0, part + " yExit <= 16");

                        for (int steps : new int[]{ArchCurveMath.SIMPLE_CURVE_STEPS, ArchCurveMath.ENHANCED_CURVE_STEPS}) {
                            List<ArchCurveMath.CurveSlice> slices = ArchCurveMath.buildCurveSlices(profile, steps);
                            assertFalse(slices.isEmpty(), part + " slice count at edge=" + edgeLayers);

                            double prevZ = profile.zEnter();
                            double prevY = profile.yEnter();
                            double firstV = slices.get(0).v0();
                            double prevV = firstV;
                            double totalChord = 0.0;
                            assertTrue(firstV >= -1e-6 && firstV <= 8.0 + 1e-6);
                            for (ArchCurveMath.CurveSlice slice : slices) {
                                assertEquals(prevZ, slice.z0(), 1e-6);
                                assertEquals(prevY, slice.y0(), 1e-6);
                                assertEquals(prevV, slice.v0(), 1e-6);
                                assertTrue(slice.z1() > slice.z0());
                                assertTrue(slice.y1() > slice.y0());
                                assertTrue(slice.v1() > slice.v0());
                                assertTrue(slice.chordLength() > 0.0);
                                prevZ = slice.z1();
                                prevY = slice.y1();
                                prevV = slice.v1();
                                totalChord += slice.chordLength();
                            }
                            assertEquals(profile.zExit(), prevZ, 1e-6);
                            assertEquals(profile.yExit(), prevY, 1e-6);
                            assertTrue(prevV <= 16.0 + 1e-6);
                            assertEquals(Math.min(16.0, totalChord), prevV - firstV, 1e-6);
                        }
                    } else {
                        assertTrue(profile.hasSolidTail(), part + " without curve must be full solid at edge=" + edgeLayers);
                    }

                    List<ArchCurveMath.VoxelBox> boxes = ArchCurveMath.buildCollisionBoxes(profile, ArchCurveMath.SHAPE_SUBDIVISIONS);
                    assertFalse(boxes.isEmpty());
                    for (ArchCurveMath.VoxelBox box : boxes) {
                        assertTrue(box.minZ() >= 0.0 && box.maxZ() <= 16.0 && box.minZ() < box.maxZ());
                        assertTrue(box.minY() >= 0.0 && box.maxY() <= 16.0 && box.minY() < box.maxY());
                    }
                }
            }
        }
    }

    @Test
    void slabEdgeThicknessMatchesEightVoxelBorder() {
        ArchCurveMath.CellProfile slab1x1 = ArchPart.ARCH_1X1.profile(8.0);
        assertTrue(slab1x1.hasCurve());
        assertTrue(slab1x1.hasSolidTail());
        assertEquals(0.0, slab1x1.zEnter(), 1e-6);
        assertEquals(8.0, slab1x1.zExit(), 1e-6);
        assertEquals(8.0, slab1x1.yEnter(), 1e-6);
        assertEquals(16.0, slab1x1.yExit(), 1e-6);

        assertFalse(ArchPart.ARCH_2X2_INNER.profile(0.0).isNonEmpty());
        assertFalse(ArchPart.ARCH_2X2_INNER.profile(8.0).isNonEmpty());
        assertTrue(ArchPart.ARCH_2X2_INNER.profile(10.0).isNonEmpty());
        assertFalse(ArchPart.ARCH_3X3_INNER.profile(0.0).isNonEmpty());
        assertTrue(ArchPart.ARCH_3X3_INNER.profile(8.0).isNonEmpty());
        assertTrue(ArchPart.ARCH_3X3_CORNER.profile(14.0).hasSolidTail());
    }

    @Test
    void adjacentCellsShareExactBoundaryCoordinates() {
        // 2x2: TIP (0,0) -> MID (1,0) -> LEG (1,1)
        ArchCurveMath.CellProfile tip2 = ArchPart.ARCH_2X2_TIP.profile();
        ArchCurveMath.CellProfile mid2 = ArchPart.ARCH_2X2_MID.profile();
        ArchCurveMath.CellProfile leg2 = ArchPart.ARCH_2X2_LEG.profile();

        assertEquals(16.0, tip2.zExit(), 1e-6);
        assertEquals(0.0, mid2.zEnter(), 1e-6);
        assertEquals(tip2.yExit(), mid2.yEnter(), 1e-6);

        assertEquals(16.0, mid2.yExit(), 1e-6);
        assertEquals(0.0, leg2.yEnter(), 1e-6);
        assertEquals(mid2.zExit(), leg2.zEnter(), 1e-6);

        // 3x3: TIP -> CROWN -> CORNER -> SHOULDER -> LEG
        ArchCurveMath.CellProfile tip3 = ArchPart.ARCH_3X3_TIP.profile();
        ArchCurveMath.CellProfile crown3 = ArchPart.ARCH_3X3_CROWN.profile();
        ArchCurveMath.CellProfile corner3 = ArchPart.ARCH_3X3_CORNER.profile();
        ArchCurveMath.CellProfile shoulder3 = ArchPart.ARCH_3X3_SHOULDER.profile();
        ArchCurveMath.CellProfile leg3 = ArchPart.ARCH_3X3_LEG.profile();

        assertEquals(tip3.yExit(), crown3.yEnter(), 1e-6);
        assertEquals(crown3.yExit(), corner3.yEnter(), 1e-6);
        assertEquals(corner3.zExit(), shoulder3.zEnter(), 1e-6);
        assertEquals(shoulder3.zExit(), leg3.zEnter(), 1e-6);

        // 1x2: CROWN -> LEG
        ArchCurveMath.CellProfile crown12 = ArchPart.ARCH_1X2_CROWN.profile();
        ArchCurveMath.CellProfile leg12 = ArchPart.ARCH_1X2_LEG.profile();
        assertEquals(crown12.zExit(), leg12.zEnter(), 1e-6);
        assertEquals(16.0, crown12.yExit(), 1e-6);
        assertEquals(0.0, leg12.yEnter(), 1e-6);

        // 2x1: TIP -> BASE
        ArchCurveMath.CellProfile tip21 = ArchPart.ARCH_2X1_TIP.profile();
        ArchCurveMath.CellProfile base21 = ArchPart.ARCH_2X1_BASE.profile();
        assertEquals(tip21.yExit(), base21.yEnter(), 1e-6);
        assertEquals(16.0, tip21.zExit(), 1e-6);
        assertEquals(0.0, base21.zEnter(), 1e-6);
    }

    @Test
    void transposeIsAnInvolutionForAllParts() {
        for (ArchPart part : ArchPart.values()) {
            ArchPart transposed = part.transpose();
            assertEquals(part, transposed.transpose(), "Double transpose failed for " + part);
        }
        assertEquals(ArchPart.ARCH_2X1_BASE, ArchPart.ARCH_1X2_CROWN.transpose());
        assertEquals(ArchPart.ARCH_2X1_TIP, ArchPart.ARCH_1X2_LEG.transpose());
        assertEquals(ArchPart.ARCH_2X2_LEG, ArchPart.ARCH_2X2_TIP.transpose());
        assertEquals(ArchPart.ARCH_2X2_MID, ArchPart.ARCH_2X2_MID.transpose());
    }

    @Test
    void pixelStripsAndCollisionBoxesAreStepQuantizedAndValidAcrossAllSpansAndEdges() {
        for (int edgeLayers = 0; edgeLayers <= ArchCurveMath.MAX_EDGE_LAYERS; edgeLayers++) {
            double edgeVoxels = edgeLayers * 2.0;
            for (ArchSpan span : ArchSpan.values()) {
                ArchPart[] activeParts = span.partsForEdge(edgeVoxels, true);
                assertTrue(activeParts.length >= 1, span + " must have at least one active pixel part at edge=" + edgeLayers);

                for (ArchPart part : activeParts) {
                    List<ArchCurveMath.PixelStrip> strips = part.pixelStrips(edgeVoxels);
                    assertFalse(strips.isEmpty(), part + " pixel strips must be non-empty at edge=" + edgeLayers);

                    double prevZ = strips.get(0).z0();
                    double prevY = 0.0;
                    assertTrue(prevZ >= 0.0 && prevZ < 16.0);
                    for (ArchCurveMath.PixelStrip strip : strips) {
                        assertEquals(prevZ, strip.z0(), 1e-6);
                        assertEquals(prevY, strip.yPrev(), 1e-6);
                        assertTrue(strip.z1() > strip.z0());
                        assertTrue(strip.yTop() > strip.yPrev());
                        assertTrue(strip.yTop() <= 16.0 + 1e-6);
                        assertEquals(Math.round(strip.z0() / ArchCurveMath.PIXEL_GRID_VOXELS) * ArchCurveMath.PIXEL_GRID_VOXELS, strip.z0(), 1e-6);
                        assertEquals(Math.round(strip.z1() / ArchCurveMath.PIXEL_GRID_VOXELS) * ArchCurveMath.PIXEL_GRID_VOXELS, strip.z1(), 1e-6);
                        assertEquals(Math.round(strip.yTop() / ArchCurveMath.PIXEL_GRID_VOXELS) * ArchCurveMath.PIXEL_GRID_VOXELS, strip.yTop(), 1e-6);
                        prevZ = strip.z1();
                        prevY = strip.yTop();
                    }
                    assertEquals(16.0, prevZ, 1e-6, part + " pixel strips must reach z=16");

                    List<ArchCurveMath.VoxelBox> boxes = ArchCurveMath.buildPixelCollisionBoxes(
                            part.widthBlocks(), part.heightBlocks(), part.col(), part.row(), edgeVoxels);
                    assertEquals(strips.size(), boxes.size());
                    for (ArchCurveMath.VoxelBox box : boxes) {
                        assertTrue(box.minZ() >= 0.0 && box.maxZ() <= 16.0 && box.minZ() < box.maxZ());
                        assertTrue(box.minY() >= 0.0 && box.maxY() <= 16.0 && box.minY() < box.maxY());
                    }
                }
            }
        }

        List<ArchCurveMath.PixelStrip> slab1x1Pixel = ArchPart.ARCH_1X1.pixelStrips(8.0);
        assertEquals(0.0, slab1x1Pixel.get(0).z0(), 1e-6);
        assertEquals(8.0, slab1x1Pixel.get(0).yTop(), 1e-6);
    }
}
