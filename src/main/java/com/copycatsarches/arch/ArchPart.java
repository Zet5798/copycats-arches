package com.copycatsarches.arch;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Individual block segments belonging to supported {@link ArchSpan} arch sizes.
 * <p>
 * Coordinates {@code (col, row)} follow canonical orientation (FACING = SOUTH, HALF = BOTTOM):
 * {@code col = 0} is the thin arch opening tip (NORTH), {@code col = width - 1} is the solid back wall (SOUTH);
 * {@code row = 0} is the bottom base row, {@code row = height - 1} is the top leg row.
 */
public enum ArchPart implements StringRepresentable {
    ARCH_1X1(1, 1, 0, 0),

    ARCH_2X2_MID(2, 2, 1, 0),
    ARCH_2X2_TIP(2, 2, 0, 0),
    ARCH_2X2_LEG(2, 2, 1, 1),
    ARCH_2X2_INNER(2, 2, 0, 1),

    ARCH_3X3_CORNER(3, 3, 2, 0),
    ARCH_3X3_CROWN(3, 3, 1, 0),
    ARCH_3X3_TIP(3, 3, 0, 0),
    ARCH_3X3_SHOULDER(3, 3, 2, 1),
    ARCH_3X3_LEG(3, 3, 2, 2),
    ARCH_3X3_INNER(3, 3, 1, 1),
    ARCH_3X3_INNER_LOW(3, 3, 0, 1),
    ARCH_3X3_INNER_HIGH(3, 3, 1, 2),

    ARCH_1X2_CROWN(1, 2, 0, 0),
    ARCH_1X2_LEG(1, 2, 0, 1),

    ARCH_2X1_BASE(2, 1, 1, 0),
    ARCH_2X1_TIP(2, 1, 0, 0);

    private final int widthBlocks;
    private final int heightBlocks;
    private final int col;
    private final int row;
    private final ArchCurveMath.CellProfile defaultProfile;

    ArchPart(int widthBlocks, int heightBlocks, int col, int row) {
        this.widthBlocks = widthBlocks;
        this.heightBlocks = heightBlocks;
        this.col = col;
        this.row = row;
        this.defaultProfile = ArchCurveMath.computeCellProfile(widthBlocks, heightBlocks, col, row, 0.0);
    }

    public int widthBlocks() {
        return widthBlocks;
    }

    public int heightBlocks() {
        return heightBlocks;
    }

    public int col() {
        return col;
    }

    public int row() {
        return row;
    }

    public ArchCurveMath.CellProfile profile() {
        return defaultProfile;
    }

    public ArchCurveMath.CellProfile profile(double edgeVoxels) {
        if (edgeVoxels <= 1.0E-5) {
            return defaultProfile;
        }
        return ArchCurveMath.computeCellProfile(widthBlocks, heightBlocks, col, row, edgeVoxels);
    }

    public List<ArchCurveMath.PixelStrip> pixelStrips(double edgeVoxels) {
        return ArchCurveMath.buildPixelStrips(widthBlocks, heightBlocks, col, row, edgeVoxels);
    }

    public boolean isNonEmpty(double edgeVoxels, boolean pixel) {
        return pixel ? !pixelStrips(edgeVoxels).isEmpty() : profile(edgeVoxels).isNonEmpty();
    }

    /**
     * Returns true when this part occupies the entire 16x16x16 block with no curved or stepped surface.
     */
    public boolean isPureSolid(double edgeVoxels, boolean pixel) {
        if (!pixel) {
            ArchCurveMath.CellProfile profile = profile(edgeVoxels);
            return !profile.hasCurve() && profile.hasSolidTail();
        }
        List<ArchCurveMath.PixelStrip> strips = pixelStrips(edgeVoxels);
        if (strips.size() != 1) {
            return false;
        }
        ArchCurveMath.PixelStrip only = strips.get(0);
        return only.z0() <= 1.0E-4
                && only.z1() >= ArchCurveMath.VOXELS_PER_BLOCK - 1.0E-4
                && only.yTop() >= ArchCurveMath.VOXELS_PER_BLOCK - 1.0E-4;
    }

    /**
     * Returns the adjacent {@link ArchPart} feeding the start of this cell's curve, or null at the arch start.
     */
    @Nullable
    public ArchPart curvePrev(double edgeVoxels, boolean pixel) {
        if (isPureSolid(edgeVoxels, pixel)) {
            return null;
        }
        if (!pixel) {
            ArchCurveMath.CellProfile profile = profile(edgeVoxels);
            if (!profile.hasCurve()) {
                return null;
            }
            if (profile.zEnter() <= 1.0E-4 && col > 0) {
                ArchPart prevCol = step(-1, 0, edgeVoxels, false);
                if (prevCol != null && prevCol.profile(edgeVoxels).hasCurve()) {
                    return prevCol;
                }
            }
            if (profile.yEnter() <= 1.0E-4 && row > 0) {
                ArchPart prevRow = step(0, -1, edgeVoxels, false);
                if (prevRow != null && prevRow.profile(edgeVoxels).hasCurve()) {
                    return prevRow;
                }
            }
            return null;
        }
        List<ArchCurveMath.PixelStrip> strips = pixelStrips(edgeVoxels);
        if (strips.isEmpty()) {
            return null;
        }
        if (strips.get(0).z0() <= 1.0E-4 && col > 0) {
            ArchPart prevCol = step(-1, 0, edgeVoxels, true);
            if (prevCol != null && !prevCol.isPureSolid(edgeVoxels, true)) {
                return prevCol;
            }
        }
        if (row > 0) {
            ArchPart prevRow = step(0, -1, edgeVoxels, true);
            if (prevRow != null && !prevRow.isPureSolid(edgeVoxels, true)) {
                return prevRow;
            }
        }
        return null;
    }

    /**
     * Returns the adjacent {@link ArchPart} continuing from the end of this cell's curve, or null at the arch end.
     */
    @Nullable
    public ArchPart curveNext(double edgeVoxels, boolean pixel) {
        if (isPureSolid(edgeVoxels, pixel)) {
            return null;
        }
        if (!pixel) {
            ArchCurveMath.CellProfile profile = profile(edgeVoxels);
            if (!profile.hasCurve()) {
                return null;
            }
            if (!profile.hasSolidTail() && profile.zExit() >= ArchCurveMath.VOXELS_PER_BLOCK - 1.0E-4 && col < widthBlocks - 1) {
                ArchPart nextCol = step(1, 0, edgeVoxels, false);
                if (nextCol != null && nextCol.profile(edgeVoxels).hasCurve()) {
                    return nextCol;
                }
            }
            if (profile.yExit() >= ArchCurveMath.VOXELS_PER_BLOCK - 1.0E-4 && row < heightBlocks - 1) {
                ArchPart nextRow = step(0, 1, edgeVoxels, false);
                if (nextRow != null && nextRow.profile(edgeVoxels).hasCurve()) {
                    return nextRow;
                }
            }
            return null;
        }
        List<ArchCurveMath.PixelStrip> strips = pixelStrips(edgeVoxels);
        if (strips.isEmpty()) {
            return null;
        }
        ArchCurveMath.PixelStrip last = strips.get(strips.size() - 1);
        if (last.yTop() >= ArchCurveMath.VOXELS_PER_BLOCK - 1.0E-4 && row < heightBlocks - 1) {
            ArchPart nextRow = step(0, 1, edgeVoxels, true);
            if (nextRow != null && !nextRow.isPureSolid(edgeVoxels, true)) {
                return nextRow;
            }
        }
        if (col < widthBlocks - 1) {
            ArchPart nextCol = step(1, 0, edgeVoxels, true);
            if (nextCol != null && !nextCol.isPureSolid(edgeVoxels, true)) {
                return nextCol;
            }
        }
        return null;
    }

    public ArchSpan span() {
        return ArchSpan.fromDimensions(widthBlocks, heightBlocks);
    }

    public int deltaColFromAnchor() {
        return col - (widthBlocks - 1);
    }

    public int deltaRowFromAnchor() {
        return row;
    }

    /**
     * Returns the adjacent {@link ArchPart} in the same span when stepping by {@code (dCol, dRow)}, or null if none.
     */
    public ArchPart step(int dCol, int dRow) {
        return step(dCol, dRow, 0.0, false);
    }

    public ArchPart step(int dCol, int dRow, double edgeVoxels) {
        return step(dCol, dRow, edgeVoxels, false);
    }

    public ArchPart step(int dCol, int dRow, double edgeVoxels, boolean pixel) {
        int targetCol = col + dCol;
        int targetRow = row + dRow;
        for (ArchPart part : span().partsForEdge(edgeVoxels, pixel)) {
            if (part.col == targetCol && part.row == targetRow) {
                return part;
            }
        }
        return null;
    }

    /**
     * Returns the transposed part when the two curve axes swap ({@code col' = H - 1 - row, row' = W - 1 - col}).
     */
    public ArchPart transpose() {
        int targetW = heightBlocks;
        int targetH = widthBlocks;
        int targetCol = heightBlocks - 1 - row;
        int targetRow = widthBlocks - 1 - col;
        for (ArchPart part : values()) {
            if (part.widthBlocks == targetW
                    && part.heightBlocks == targetH
                    && part.col == targetCol
                    && part.row == targetRow) {
                return part;
            }
        }
        return this;
    }

    public ArchPart cycleAll() {
        ArchPart[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    @Override
    public @NotNull String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
