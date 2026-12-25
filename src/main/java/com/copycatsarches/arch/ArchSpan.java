package com.copycatsarches.arch;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.Half;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * High-level span presets that a player cycles between when placing arches.
 */
public enum ArchSpan {
    SPAN_1X1("1x1", 1, 1),
    SPAN_2X2("2x2", 2, 2),
    SPAN_3X3("3x3", 3, 3),
    SPAN_1X2("1x2", 1, 2),
    SPAN_2X1("2x1", 2, 1);

    private final String label;
    private final int widthBlocks;
    private final int heightBlocks;

    ArchSpan(String label, int widthBlocks, int heightBlocks) {
        this.label = label;
        this.widthBlocks = widthBlocks;
        this.heightBlocks = heightBlocks;
    }

    public String label() {
        return label;
    }

    public int widthBlocks() {
        return widthBlocks;
    }

    public int heightBlocks() {
        return heightBlocks;
    }

    /**
     * All candidate parts in this span (including inner cells that only become solid when edge collar thickness >= 2 px).
     */
    public ArchPart[] allCandidateParts() {
        return switch (this) {
            case SPAN_1X1 -> new ArchPart[]{ArchPart.ARCH_1X1};
            case SPAN_2X2 -> new ArchPart[]{
                    ArchPart.ARCH_2X2_MID, ArchPart.ARCH_2X2_TIP, ArchPart.ARCH_2X2_LEG, ArchPart.ARCH_2X2_INNER
            };
            case SPAN_3X3 -> new ArchPart[]{
                    ArchPart.ARCH_3X3_CORNER, ArchPart.ARCH_3X3_CROWN, ArchPart.ARCH_3X3_TIP,
                    ArchPart.ARCH_3X3_SHOULDER, ArchPart.ARCH_3X3_LEG,
                    ArchPart.ARCH_3X3_INNER, ArchPart.ARCH_3X3_INNER_LOW, ArchPart.ARCH_3X3_INNER_HIGH
            };
            case SPAN_1X2 -> new ArchPart[]{ArchPart.ARCH_1X2_CROWN, ArchPart.ARCH_1X2_LEG};
            case SPAN_2X1 -> new ArchPart[]{ArchPart.ARCH_2X1_BASE, ArchPart.ARCH_2X1_TIP};
        };
    }

    /**
     * Default sharp-edge (0 px collar) parts.
     */
    public ArchPart[] parts() {
        return partsForEdge(0.0);
    }

    /**
     * Returns only the non-empty parts for this span at the given edge collar thickness in voxels.
     */
    public ArchPart[] partsForEdge(double edgeVoxels) {
        return partsForEdge(edgeVoxels, false);
    }

    public ArchPart[] partsForEdge(double edgeVoxels, boolean pixel) {
        List<ArchPart> active = new ArrayList<>();
        for (ArchPart part : allCandidateParts()) {
            if (part.isNonEmpty(edgeVoxels, pixel)) {
                active.add(part);
            }
        }
        return active.toArray(ArchPart[]::new);
    }

    public ArchPart anchorPart() {
        return allCandidateParts()[0];
    }

    public ArchSpan next() {
        ArchSpan[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public ArchSpan previous() {
        ArchSpan[] values = values();
        return values[(ordinal() - 1 + values.length) % values.length];
    }

    public static ArchSpan fromDimensions(int widthBlocks, int heightBlocks) {
        for (ArchSpan span : values()) {
            if (span.widthBlocks == widthBlocks && span.heightBlocks == heightBlocks) {
                return span;
            }
        }
        return SPAN_1X1;
    }

    public static ArchSpan byOrdinal(int ordinal) {
        ArchSpan[] values = values();
        return values[Math.floorMod(ordinal, values.length)];
    }

    public static BlockPos offsetHorizontalArch(BlockPos anchorPos, Direction facing, Half half, ArchPart part) {
        int awayFromWall = -part.deltaColFromAnchor();
        int verticalStep = part.deltaRowFromAnchor() * (half == Half.TOP ? -1 : 1);
        return anchorPos.relative(facing.getOpposite(), awayFromWall).offset(0, verticalStep, 0);
    }

    public static BlockPos offsetVerticalArch(BlockPos anchorPos, Direction facing, ArchPart part) {
        int awayFromFacing = -part.deltaColFromAnchor();
        int clockwiseStep = part.deltaRowFromAnchor();
        return anchorPos.relative(facing.getOpposite(), awayFromFacing)
                .relative(facing.getClockWise(), clockwiseStep);
    }

    public List<PlacementTarget> getHorizontalTargets(BlockPos anchorPos, Direction facing, Half half, int segmentIndex) {
        return getHorizontalTargets(anchorPos, facing, half, segmentIndex, 0.0);
    }

    public List<PlacementTarget> getHorizontalTargets(BlockPos anchorPos, Direction facing, Half half, int segmentIndex, double edgeVoxels) {
        return getHorizontalTargets(anchorPos, facing, half, segmentIndex, edgeVoxels, false);
    }

    public List<PlacementTarget> getHorizontalTargets(BlockPos anchorPos, Direction facing, Half half, int segmentIndex, double edgeVoxels, boolean pixel) {
        ArchPart[] all = partsForEdge(edgeVoxels, pixel);
        if (segmentIndex >= 0 && segmentIndex < all.length) {
            return List.of(new PlacementTarget(anchorPos, all[segmentIndex]));
        }
        return Arrays.stream(all)
                .map(p -> new PlacementTarget(offsetHorizontalArch(anchorPos, facing, half, p), p))
                .toList();
    }

    public List<PlacementTarget> getVerticalTargets(BlockPos anchorPos, Direction facing, int segmentIndex) {
        return getVerticalTargets(anchorPos, facing, segmentIndex, 0.0, false);
    }

    public List<PlacementTarget> getVerticalTargets(BlockPos anchorPos, Direction facing, int segmentIndex, double edgeVoxels) {
        return getVerticalTargets(anchorPos, facing, segmentIndex, edgeVoxels, false);
    }

    public List<PlacementTarget> getVerticalTargets(BlockPos anchorPos, Direction facing, int segmentIndex, double edgeVoxels, boolean pixel) {
        ArchPart[] all = partsForEdge(edgeVoxels, pixel);
        if (segmentIndex >= 0 && segmentIndex < all.length) {
            return List.of(new PlacementTarget(anchorPos, all[segmentIndex]));
        }
        return Arrays.stream(all)
                .map(p -> new PlacementTarget(offsetVerticalArch(anchorPos, facing, p), p))
                .toList();
    }

    public record PlacementTarget(BlockPos pos, ArchPart part) {
    }
}
