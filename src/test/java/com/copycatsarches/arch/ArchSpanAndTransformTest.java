package com.copycatsarches.arch;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.Half;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ArchSpanAndTransformTest {

    @Test
    void spanTargetsHaveUniquePositionsAndMatchDimensions() {
        BlockPos anchor = new BlockPos(10, 20, 30);
        for (ArchSpan span : ArchSpan.values()) {
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                for (Half half : Half.values()) {
                    List<ArchSpan.PlacementTarget> horiz = span.getHorizontalTargets(anchor, facing, half, -1);
                    assertEquals(span.parts().length, horiz.size());
                    Set<BlockPos> seen = new HashSet<>();
                    for (ArchSpan.PlacementTarget target : horiz) {
                        assertTrue(seen.add(target.pos()), "Duplicate horizontal offset in " + span);
                        if (target.part() == span.anchorPart()) {
                            assertEquals(anchor, target.pos());
                        }
                    }
                }

                List<ArchSpan.PlacementTarget> vert = span.getVerticalTargets(anchor, facing, -1);
                assertEquals(span.parts().length, vert.size());
                Set<BlockPos> seenVert = new HashSet<>();
                for (ArchSpan.PlacementTarget target : vert) {
                    assertTrue(seenVert.add(target.pos()), "Duplicate vertical offset in " + span);
                    assertEquals(anchor.getY(), target.pos().getY());
                    if (target.part() == span.anchorPart()) {
                        assertEquals(anchor, target.pos());
                    }
                }
            }
        }
    }

    @Test
    void singleSegmentModeTargetsOnlyAnchorPos() {
        BlockPos anchor = new BlockPos(0, 64, 0);
        ArchPlacementState.Selection sel = new ArchPlacementState.Selection(ArchSpan.SPAN_3X3, 2);
        List<ArchSpan.PlacementTarget> targets = sel.span().getHorizontalTargets(anchor, Direction.NORTH, Half.TOP, sel.segmentIndex());
        assertEquals(1, targets.size());
        assertEquals(anchor, targets.get(0).pos());
        assertEquals(ArchSpan.SPAN_3X3.parts()[2], targets.get(0).part());
    }

    @Test
    void slabEdgeActivatesInnerSpanPartsAndSelectionCyclesCleanly() {
        List<ArchSpan.PlacementTarget> targets3x3 = ArchSpan.SPAN_3X3.getHorizontalTargets(
                BlockPos.ZERO, Direction.SOUTH, Half.TOP, -1, 8.0
        );
        assertEquals(6, targets3x3.size());
        assertTrue(targets3x3.stream().anyMatch(t -> t.part() == ArchPart.ARCH_3X3_INNER));

        List<ArchSpan.PlacementTarget> targets2x2 = ArchSpan.SPAN_2X2.getHorizontalTargets(
                BlockPos.ZERO, Direction.SOUTH, Half.TOP, -1, 10.0
        );
        assertEquals(4, targets2x2.size());
        assertTrue(targets2x2.stream().anyMatch(t -> t.part() == ArchPart.ARCH_2X2_INNER));

        ArchPlacementState.Selection sel = new ArchPlacementState.Selection(ArchSpan.SPAN_1X1, -1, 4).normalized();
        assertEquals(8.0, sel.edgeVoxels());
        assertEquals(5, sel.cycleEdge(1).edgeLayers());
        assertEquals(3, sel.cycleEdge(-1).edgeLayers());
        assertEquals(0, new ArchPlacementState.Selection(ArchSpan.SPAN_1X1, -1, 7).cycleEdge(1).edgeLayers());
    }
}
