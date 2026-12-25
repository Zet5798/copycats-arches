package com.copycatsarches.arch;

import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure mathematical solver for quarter-ellipse concave arches across multi-block spans
 * with optional edge collar thickness {@code edgeVoxels} (0..14 px, where 8 px = 1 slab).
 * <p>
 * Canonical coordinates (FACING = SOUTH, HALF = BOTTOM):
 * <ul>
 *     <li>Global span Z goes from 0 (tip / arch opening edge) to {@code widthBlocks * 16} (solid back wall).</li>
 *     <li>Global span Y goes from 0 (bottom) to {@code heightBlocks * 16} (top).</li>
 *     <li>Curve boundary for {@code Z in [0, W_vox - T]}:
 *         {@code Y(Z) = T + (H_vox - T) * (1 - sqrt(1 - (Z / (W_vox - T))^2))}</li>
 *     <li>For {@code Z >= W_vox - T}: {@code Y(Z) = H_vox} (solid collar wall of thickness {@code T}).</li>
 * </ul>
 */
public final class ArchCurveMath {

    public static final double VOXELS_PER_BLOCK = 16.0;
    public static final int ENHANCED_CURVE_STEPS = 8;
    public static final int SIMPLE_CURVE_STEPS = 4;
    public static final int SHAPE_SUBDIVISIONS = 8;
    public static final int MAX_EDGE_LAYERS = 7;
    public static final double PIXEL_GRID_VOXELS = 2.0;
    public static final int PIXEL_CELLS_PER_BLOCK = 8;

    private ArchCurveMath() {
    }

    /**
     * Global curve height Y (in voxels, 0..H*16) for a given global Z (in voxels, 0..W*16).
     */
    public static double curveYVoxels(int widthBlocks, int heightBlocks, double edgeVoxels, double zVoxels) {
        double wVox = widthBlocks * VOXELS_PER_BLOCK;
        double hVox = heightBlocks * VOXELS_PER_BLOCK;
        double t = Mth.clamp(edgeVoxels, 0.0, Math.min(wVox, hVox) - 2.0);
        double wCurve = wVox - t;
        double hCurve = hVox - t;
        if (zVoxels >= wCurve) {
            return hVox;
        }
        double u = Mth.clamp(zVoxels / wCurve, 0.0, 1.0);
        return t + hCurve * (1.0 - Math.sqrt(Math.max(0.0, 1.0 - u * u)));
    }

    /**
     * Inverse curve position Z (in voxels, 0..W_curve) for a given global Y (in voxels, T..H*16).
     */
    public static double curveZVoxels(int widthBlocks, int heightBlocks, double edgeVoxels, double yVoxels) {
        double wVox = widthBlocks * VOXELS_PER_BLOCK;
        double hVox = heightBlocks * VOXELS_PER_BLOCK;
        double t = Mth.clamp(edgeVoxels, 0.0, Math.min(wVox, hVox) - 2.0);
        double wCurve = wVox - t;
        double hCurve = hVox - t;
        if (yVoxels <= t) {
            return 0.0;
        }
        if (yVoxels >= hVox) {
            return wCurve;
        }
        double v = Mth.clamp(1.0 - (yVoxels - t) / hCurve, 0.0, 1.0);
        return wCurve * Math.sqrt(Math.max(0.0, 1.0 - v * v));
    }

    public static CellProfile computeCellProfile(int widthBlocks, int heightBlocks, int col, int row) {
        return computeCellProfile(widthBlocks, heightBlocks, col, row, 0.0);
    }

    /**
     * Computes the exact curve profile within cell {@code (col, row)} in local voxel units [0..16].
     */
    public static CellProfile computeCellProfile(int widthBlocks, int heightBlocks, int col, int row, double edgeVoxels) {
        double wVox = widthBlocks * VOXELS_PER_BLOCK;
        double hVox = heightBlocks * VOXELS_PER_BLOCK;
        double t = Mth.clamp(edgeVoxels, 0.0, Math.min(wVox, hVox) - 2.0);
        double wCurve = wVox - t;
        double hCurve = hVox - t;

        double zCellMin = col * VOXELS_PER_BLOCK;
        double zCellMax = (col + 1) * VOXELS_PER_BLOCK;
        double yCellMin = row * VOXELS_PER_BLOCK;
        double yCellMax = (row + 1) * VOXELS_PER_BLOCK;

        double zMin = yCellMin <= t ? 0.0 : curveZVoxels(widthBlocks, heightBlocks, t, yCellMin);
        double zMax = yCellMax >= hVox ? wCurve : curveZVoxels(widthBlocks, heightBlocks, t, yCellMax);

        double zActiveStart = Math.max(zCellMin, zMin);
        double zActiveEnd = Math.min(zCellMax, zMax);

        if (zActiveEnd - zActiveStart <= 1.0E-5) {
            boolean fullSolid = zMax <= zCellMin + 1.0E-5;
            return new CellProfile(
                    col, row, widthBlocks, heightBlocks, t, wCurve, hCurve,
                    false, fullSolid,
                    0, 0, 0, 0,
                    0, 0
            );
        }

        double zEnter = zActiveStart - zCellMin;
        double zExit = zActiveEnd - zCellMin;
        double yEnter = Mth.clamp(curveYVoxels(widthBlocks, heightBlocks, t, zActiveStart) - yCellMin, 0.0, VOXELS_PER_BLOCK);
        double yExit = Mth.clamp(curveYVoxels(widthBlocks, heightBlocks, t, zActiveEnd) - yCellMin, 0.0, VOXELS_PER_BLOCK);

        if (Math.abs(zEnter) < 1.0E-5) zEnter = 0.0;
        if (Math.abs(zExit - VOXELS_PER_BLOCK) < 1.0E-5) zExit = VOXELS_PER_BLOCK;
        if (Math.abs(yEnter) < 1.0E-5) yEnter = 0.0;
        if (Math.abs(yExit - VOXELS_PER_BLOCK) < 1.0E-5) yExit = VOXELS_PER_BLOCK;

        double thetaStart = Math.asin(Mth.clamp(zActiveStart / wCurve, 0.0, 1.0));
        double thetaEnd = Math.asin(Mth.clamp(zActiveEnd / wCurve, 0.0, 1.0));

        return new CellProfile(
                col, row, widthBlocks, heightBlocks, t, wCurve, hCurve,
                true, zExit < VOXELS_PER_BLOCK - 1.0E-4,
                zEnter, zExit, yEnter, yExit,
                thetaStart, thetaEnd
        );
    }

    /**
     * Generates smooth chord slices in local voxel space [0..16] using uniform angular steps.
     */
    public static List<CurveSlice> buildCurveSlices(CellProfile profile, int steps) {
        List<CurveSlice> slices = new ArrayList<>(steps);
        if (!profile.hasCurve() || steps <= 0) {
            return slices;
        }

        double[] zs = new double[steps + 1];
        double[] ys = new double[steps + 1];
        double[] cumLen = new double[steps + 1];

        double zCellMin = profile.col() * VOXELS_PER_BLOCK;
        double yCellMin = profile.row() * VOXELS_PER_BLOCK;

        for (int i = 0; i <= steps; i++) {
            double frac = i / (double) steps;
            double theta = profile.thetaStart() + (profile.thetaEnd() - profile.thetaStart()) * frac;
            double z = profile.wCurve() * Math.sin(theta) - zCellMin;
            double y = profile.edgeVoxels() + profile.hCurve() * (1.0 - Math.cos(theta)) - yCellMin;

            if (i == 0) {
                z = profile.zEnter();
                y = profile.yEnter();
            } else if (i == steps) {
                z = profile.zExit();
                y = profile.yExit();
            } else {
                z = Mth.clamp(z, profile.zEnter(), profile.zExit());
                y = Mth.clamp(y, profile.yEnter(), profile.yExit());
            }

            zs[i] = z;
            ys[i] = y;

            if (i > 0) {
                double dz = zs[i] - zs[i - 1];
                double dy = ys[i] - ys[i - 1];
                cumLen[i] = cumLen[i - 1] + Math.hypot(dz, dy);
            }
        }

        double totalLen = cumLen[steps];
        if (totalLen <= 1.0E-6) {
            return slices;
        }

        // Preserve 1:1 texel scale on short segments (e.g. 3x3 corner or thick-edge inner parts)
        // by centering the sampled UV band instead of squishing all 16px into a narrow chord.
        double vSpan = Math.min(VOXELS_PER_BLOCK, totalLen);
        double vOffset = (VOXELS_PER_BLOCK - vSpan) * 0.5;

        for (int i = 0; i < steps; i++) {
            double z0 = zs[i];
            double z1 = zs[i + 1];
            double y0 = ys[i];
            double y1 = ys[i + 1];
            double chordLen = Math.hypot(z1 - z0, y1 - y0);
            if (chordLen <= 1.0E-6 || z1 - z0 <= 1.0E-6) {
                continue;
            }
            double v0 = vOffset + vSpan * (cumLen[i] / totalLen);
            double v1 = vOffset + vSpan * (cumLen[i + 1] / totalLen);
            slices.add(new CurveSlice(z0, z1, y0, y1, v0, v1, chordLen));
        }

        return slices;
    }

    /**
     * Generates aligned collision & face-matching VoxelShape boxes (in voxel space [0..16]) for a cell.
     */
    public static List<VoxelBox> buildCollisionBoxes(CellProfile profile, int subdivisions) {
        List<VoxelBox> boxes = new ArrayList<>();
        if (profile.hasCurve()) {
            double dzTotal = profile.zExit() - profile.zEnter();
            double step = dzTotal / subdivisions;
            double boundarySlab = Math.min(0.25, step * 0.5);
            double zCellMin = profile.col() * VOXELS_PER_BLOCK;
            double yCellMin = profile.row() * VOXELS_PER_BLOCK;

            for (int i = 0; i < subdivisions; i++) {
                double za = profile.zEnter() + step * i;
                double zb = (i == subdivisions - 1) ? profile.zExit() : profile.zEnter() + step * (i + 1);
                double zMid = (za + zb) * 0.5;
                double yMid = Mth.clamp(
                        curveYVoxels(profile.widthBlocks(), profile.heightBlocks(), profile.edgeVoxels(), zCellMin + zMid) - yCellMin,
                        0.0, VOXELS_PER_BLOCK
                );

                if (i == 0 && profile.zEnter() <= 1.0E-6 && profile.yEnter() > 0.01) {
                    boxes.add(new VoxelBox(0.0, 0.0, profile.yEnter(), boundarySlab));
                    if (zb > boundarySlab + 1.0E-6) {
                        boxes.add(new VoxelBox(boundarySlab, 0.0, Math.max(profile.yEnter(), yMid), zb));
                    }
                    continue;
                }

                if (i == subdivisions - 1 && !profile.hasSolidTail() && profile.zExit() >= VOXELS_PER_BLOCK - 1.0E-6 && profile.yExit() > 0.01) {
                    double tailStart = Math.max(za, VOXELS_PER_BLOCK - boundarySlab);
                    if (tailStart > za + 1.0E-6) {
                        boxes.add(new VoxelBox(za, 0.0, Math.min(profile.yExit(), yMid), tailStart));
                    }
                    boxes.add(new VoxelBox(tailStart, 0.0, profile.yExit(), VOXELS_PER_BLOCK));
                    continue;
                }

                double height = Math.max(0.25, yMid);
                boxes.add(new VoxelBox(za, 0.0, height, zb));
            }
        }

        if (profile.hasSolidTail()) {
            double tailStart = profile.hasCurve() ? profile.zExit() : 0.0;
            if (VOXELS_PER_BLOCK - tailStart > 1.0E-6) {
                boxes.add(new VoxelBox(tailStart, 0.0, VOXELS_PER_BLOCK, VOXELS_PER_BLOCK));
            }
        }

        return boxes;
    }

    /**
     * Generates outline line segments in voxel space [0..16] for {@link com.copycatsplus.copycats.utility.shape.OutlinedVoxelShape}.
     */
    public static List<OutlineEdge> buildOutlineEdges(CellProfile profile, int curveEdges) {
        List<OutlineEdge> edges = new ArrayList<>();
        if (!profile.hasCurve() && !profile.hasSolidTail()) {
            return edges;
        }

        double zMin = profile.hasCurve() ? profile.zEnter() : 0.0;
        double zMax = VOXELS_PER_BLOCK;
        double yLeft = profile.hasCurve() ? profile.yEnter() : VOXELS_PER_BLOCK;
        double yRight = profile.hasSolidTail() ? VOXELS_PER_BLOCK : profile.yExit();

        edges.add(new OutlineEdge(0, 0, zMin, 16, 0, zMin));
        edges.add(new OutlineEdge(0, 0, zMax, 16, 0, zMax));
        edges.add(new OutlineEdge(0, 0, zMin, 0, 0, zMax));
        edges.add(new OutlineEdge(16, 0, zMin, 16, 0, zMax));

        if (yLeft > 0.01) {
            edges.add(new OutlineEdge(0, 0, zMin, 0, yLeft, zMin));
            edges.add(new OutlineEdge(16, 0, zMin, 16, yLeft, zMin));
            edges.add(new OutlineEdge(0, yLeft, zMin, 16, yLeft, zMin));
        }

        if (yRight > 0.01) {
            edges.add(new OutlineEdge(0, 0, zMax, 0, yRight, zMax));
            edges.add(new OutlineEdge(16, 0, zMax, 16, yRight, zMax));
            edges.add(new OutlineEdge(0, yRight, zMax, 16, yRight, zMax));
        }

        if (profile.hasSolidTail() && profile.hasCurve()) {
            edges.add(new OutlineEdge(0, 16, profile.zExit(), 16, 16, profile.zExit()));
            edges.add(new OutlineEdge(0, 16, profile.zExit(), 0, 16, 16));
            edges.add(new OutlineEdge(16, 16, profile.zExit(), 16, 16, 16));
        }

        if (profile.hasCurve()) {
            List<CurveSlice> slices = buildCurveSlices(profile, curveEdges);
            for (CurveSlice s : slices) {
                edges.add(new OutlineEdge(0, s.y0(), s.z0(), 0, s.y1(), s.z1()));
                edges.add(new OutlineEdge(16, s.y0(), s.z0(), 16, s.y1(), s.z1()));
            }
        }

        return edges;
    }

    /**
     * Evaluates whether a global {@code 2px} macro-pixel {@code (gc, gr)} is solid in the quantized pixel-circle grid.
     */
    public static boolean isPixelCellSolid(int gc, int gr, int totalCols, int totalRows, int tCells, int wCurveCells, int hCurveCells) {
        if (gr < tCells || gc >= wCurveCells) {
            return true;
        }
        double dx = (gc + 0.5) / wCurveCells;
        double dy = (totalRows - (gr + 0.5)) / hCurveCells;
        if (dx * dx + dy * dy >= 1.0 - 1.0E-9) {
            return true;
        }
        return tCells == 0 && (gr == 0 || gc == totalCols - 1);
    }

    /**
     * Computes greedy-merged horizontal pixel strips (with {@code 2px} step quantization) for a single cell.
     */
    public static List<PixelStrip> buildPixelStrips(int widthBlocks, int heightBlocks, int col, int row, double edgeVoxels) {
        int totalCols = widthBlocks * PIXEL_CELLS_PER_BLOCK;
        int totalRows = heightBlocks * PIXEL_CELLS_PER_BLOCK;
        int tCells = Mth.clamp((int) Math.round(edgeVoxels / PIXEL_GRID_VOXELS), 0, Math.min(totalCols, totalRows) - 1);
        int wCurveCells = totalCols - tCells;
        int hCurveCells = totalRows - tCells;

        int[] heights = new int[PIXEL_CELLS_PER_BLOCK];
        for (int c = 0; c < PIXEL_CELLS_PER_BLOCK; c++) {
            int gc = col * PIXEL_CELLS_PER_BLOCK + c;
            int h = 0;
            for (int lr = 0; lr < PIXEL_CELLS_PER_BLOCK; lr++) {
                int gr = row * PIXEL_CELLS_PER_BLOCK + lr;
                if (isPixelCellSolid(gc, gr, totalCols, totalRows, tCells, wCurveCells, hCurveCells)) {
                    h = lr + 1;
                }
            }
            heights[c] = h;
        }

        List<PixelStrip> strips = new ArrayList<>();
        double prevHeightVox = 0.0;
        int c = 0;
        while (c < PIXEL_CELLS_PER_BLOCK) {
            int h = heights[c];
            if (h <= 0) {
                c++;
                continue;
            }
            int end = c + 1;
            while (end < PIXEL_CELLS_PER_BLOCK && heights[end] == h) {
                end++;
            }
            double z0 = c * PIXEL_GRID_VOXELS;
            double z1 = end * PIXEL_GRID_VOXELS;
            double yTop = h * PIXEL_GRID_VOXELS;
            strips.add(new PixelStrip(z0, z1, yTop, prevHeightVox));
            prevHeightVox = yTop;
            c = end;
        }
        return strips;
    }

    public static List<VoxelBox> buildPixelCollisionBoxes(int widthBlocks, int heightBlocks, int col, int row, double edgeVoxels) {
        List<PixelStrip> strips = buildPixelStrips(widthBlocks, heightBlocks, col, row, edgeVoxels);
        List<VoxelBox> boxes = new ArrayList<>(strips.size());
        for (PixelStrip strip : strips) {
            boxes.add(new VoxelBox(strip.z0(), 0.0, strip.yTop(), strip.z1()));
        }
        return boxes;
    }

    public static List<OutlineEdge> buildPixelOutlineEdges(int widthBlocks, int heightBlocks, int col, int row, double edgeVoxels) {
        List<PixelStrip> strips = buildPixelStrips(widthBlocks, heightBlocks, col, row, edgeVoxels);
        List<OutlineEdge> edges = new ArrayList<>();
        if (strips.isEmpty()) {
            return edges;
        }

        double zMin = strips.get(0).z0();
        double zMax = VOXELS_PER_BLOCK;
        edges.add(new OutlineEdge(0, 0, zMin, 16, 0, zMin));
        edges.add(new OutlineEdge(0, 0, zMax, 16, 0, zMax));
        edges.add(new OutlineEdge(0, 0, zMin, 0, 0, zMax));
        edges.add(new OutlineEdge(16, 0, zMin, 16, 0, zMax));

        for (PixelStrip s : strips) {
            edges.add(new OutlineEdge(0, s.yPrev(), s.z0(), 0, s.yTop(), s.z0()));
            edges.add(new OutlineEdge(16, s.yPrev(), s.z0(), 16, s.yTop(), s.z0()));
            edges.add(new OutlineEdge(0, s.yTop(), s.z0(), 16, s.yTop(), s.z0()));
            edges.add(new OutlineEdge(0, s.yTop(), s.z0(), 0, s.yTop(), s.z1()));
            edges.add(new OutlineEdge(16, s.yTop(), s.z0(), 16, s.yTop(), s.z1()));
        }

        PixelStrip last = strips.get(strips.size() - 1);
        edges.add(new OutlineEdge(0, last.yTop(), zMax, 16, last.yTop(), zMax));
        edges.add(new OutlineEdge(0, 0, zMax, 0, last.yTop(), zMax));
        edges.add(new OutlineEdge(16, 0, zMax, 16, last.yTop(), zMax));

        return edges;
    }

    public record CellProfile(
            int col,
            int row,
            int widthBlocks,
            int heightBlocks,
            double edgeVoxels,
            double wCurve,
            double hCurve,
            boolean hasCurve,
            boolean hasSolidTail,
            double zEnter,
            double zExit,
            double yEnter,
            double yExit,
            double thetaStart,
            double thetaEnd
    ) {
        public boolean isNonEmpty() {
            return hasCurve || hasSolidTail;
        }
    }

    public record CurveSlice(
            double z0,
            double z1,
            double y0,
            double y1,
            double v0,
            double v1,
            double chordLength
    ) {
    }

    public record PixelStrip(double z0, double z1, double yTop, double yPrev) {
    }

    public record VoxelBox(double minZ, double minY, double maxY, double maxZ) {
    }

    public record OutlineEdge(double x1, double y1, double z1, double x2, double y2, double z2) {
    }
}
