package com.copycatsarches.content.arch;

import com.copycatsarches.arch.ArchCurveMath;
import com.copycatsarches.arch.ArchPart;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.AssemblyTransform;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.CopycatRenderContext;
import net.minecraft.core.Direction;

import java.util.List;

import static com.copycatsplus.copycats.foundation.copycat.model.assembly.CopycatRenderContext.*;
import static com.copycatsplus.copycats.foundation.copycat.model.assembly.MutableCullFace.*;
import static com.copycatsplus.copycats.foundation.copycat.model.assembly.quad.QuadSlope.map;

/**
 * Shared quad assembly helper for horizontal, vertical, and layered concave arch copycats.
 */
public final class ArchModelHelper {

    public enum ArchRenderPass {
        ALL,
        FLAT_ONLY,
        CURVE_TREADS,
        CURVE_RISERS;

        public boolean includeFlat() {
            return this == ALL || this == FLAT_ONLY;
        }

        public boolean includeCurveTreads() {
            return this == ALL || this == CURVE_TREADS;
        }

        public boolean includeCurveRisers() {
            return this == ALL || this == CURVE_RISERS;
        }
    }

    private ArchModelHelper() {
    }

    public static void assembleArch(CopycatRenderContext context,
                                    AssemblyTransform transform,
                                    ArchPart part,
                                    int layers,
                                    double edgeVoxels,
                                    boolean enhanced) {
        assembleArch(context, transform, part, layers, edgeVoxels, false, enhanced, ArchRenderPass.ALL);
    }

    public static void assembleArch(CopycatRenderContext context,
                                    AssemblyTransform transform,
                                    ArchPart part,
                                    int layers,
                                    double edgeVoxels,
                                    boolean pixel,
                                    boolean enhanced) {
        assembleArch(context, transform, part, layers, edgeVoxels, pixel, enhanced, ArchRenderPass.ALL);
    }

    public static void assembleArch(CopycatRenderContext context,
                                    AssemblyTransform transform,
                                    ArchPart part,
                                    int layers,
                                    double edgeVoxels,
                                    boolean pixel,
                                    boolean enhanced,
                                    ArchRenderPass pass) {
        if (pixel) {
            assemblePixelArch(context, transform, part, layers, edgeVoxels, pass);
            return;
        }
        ArchCurveMath.CellProfile profile = part.profile(edgeVoxels);
        if (!profile.isNonEmpty()) {
            return;
        }
        int steps = enhanced ? ArchCurveMath.ENHANCED_CURVE_STEPS : ArchCurveMath.SIMPLE_CURVE_STEPS;
        List<ArchCurveMath.CurveSlice> slices = ArchCurveMath.buildCurveSlices(profile, steps);

        if (layers >= 8) {
            assembleBand(context, transform, profile, slices, 0.0, 16.0, 0.0, 0, pass);
        } else {
            double half = layers;
            assembleBand(context, transform, profile, slices, 0.0, half, 0.0, EAST, pass);
            assembleBand(context, transform, profile, slices, half, half * 2.0, 16.0 - half, WEST, pass);
        }
    }

    private static void assemblePixelArch(CopycatRenderContext context,
                                          AssemblyTransform transform,
                                          ArchPart part,
                                          int layers,
                                          double edgeVoxels,
                                          ArchRenderPass pass) {
        List<ArchCurveMath.PixelStrip> strips = part.pixelStrips(edgeVoxels);
        if (strips.isEmpty()) {
            return;
        }
        if (layers >= 8) {
            assemblePixelBand(context, transform, strips, 0.0, 16.0, 0.0, 0, pass);
        } else {
            double half = layers;
            assemblePixelBand(context, transform, strips, 0.0, half, 0.0, EAST, pass);
            assemblePixelBand(context, transform, strips, half, half * 2.0, 16.0 - half, WEST, pass);
        }
    }

    private static void assemblePixelBand(CopycatRenderContext context,
                                          AssemblyTransform transform,
                                          List<ArchCurveMath.PixelStrip> strips,
                                          double xStart,
                                          double xEnd,
                                          double selMinX,
                                          int bandCull,
                                          ArchRenderPass pass) {
        double bandWidth = xEnd - xStart;
        for (int i = 0; i < strips.size(); i++) {
            ArchCurveMath.PixelStrip strip = strips.get(i);
            double z0 = strip.z0();
            double z1 = strip.z1();
            double dz = z1 - z0;
            double yTop = strip.yTop();
            double yPrev = strip.yPrev();

            boolean keepNorthFull = (i == 0);
            boolean keepSouthFull = (i == strips.size() - 1 && z1 >= 16.0 - 1.0E-4);

            if (pass == ArchRenderPass.ALL) {
                int bodyCull = bandCull;
                if (!keepNorthFull) {
                    bodyCull |= NORTH;
                }
                if (!keepSouthFull) {
                    bodyCull |= SOUTH;
                }

                context.assemblePiece(
                        transform,
                        vec3(xStart, 0, z0),
                        aabb(bandWidth, yTop, dz).move(selMinX, 0, z0),
                        cull(bodyCull)
                );

                if (!keepNorthFull && yTop - yPrev > 1.0E-4) {
                    double riserDepth = Math.min(2.0, dz);
                    context.assemblePiece(
                            transform,
                            vec3(xStart, yPrev, z0),
                            aabb(bandWidth, yTop - yPrev, riserDepth).move(selMinX, yPrev, z0),
                            cull(UP | DOWN | SOUTH | EAST | WEST)
                    );
                }
                continue;
            }

            boolean treadIsCurve = yTop < 16.0 - 1.0E-4;
            boolean riserAtFirst = keepNorthFull && !(z0 <= 1.0E-4 && yTop >= 16.0 - 1.0E-4);

            if (pass == ArchRenderPass.FLAT_ONLY) {
                int flatCull = bandCull;
                if (treadIsCurve) {
                    flatCull |= UP;
                }
                if (!keepNorthFull || riserAtFirst) {
                    flatCull |= NORTH;
                }
                if (!keepSouthFull) {
                    flatCull |= SOUTH;
                }
                if ((flatCull & (UP | DOWN | NORTH | SOUTH | EAST | WEST)) != (UP | DOWN | NORTH | SOUTH | EAST | WEST)) {
                    context.assemblePiece(
                            transform,
                            vec3(xStart, 0, z0),
                            aabb(bandWidth, yTop, dz).move(selMinX, 0, z0),
                            cull(flatCull)
                    );
                }
            } else if (pass == ArchRenderPass.CURVE_TREADS) {
                if (treadIsCurve) {
                    context.assemblePiece(
                            transform,
                            vec3(xStart, 0, z0),
                            aabb(bandWidth, yTop, dz).move(selMinX, 0, z0),
                            cull(DOWN | NORTH | SOUTH | EAST | WEST)
                    );
                }
            } else if (pass == ArchRenderPass.CURVE_RISERS) {
                double riserDepth = Math.min(2.0, dz);
                if (riserAtFirst) {
                    context.assemblePiece(
                            transform,
                            vec3(xStart, 0, z0),
                            aabb(bandWidth, yTop, riserDepth).move(selMinX, 0, z0),
                            cull(UP | DOWN | SOUTH | EAST | WEST)
                    );
                } else if (!keepNorthFull && yTop - yPrev > 1.0E-4) {
                    context.assemblePiece(
                            transform,
                            vec3(xStart, yPrev, z0),
                            aabb(bandWidth, yTop - yPrev, riserDepth).move(selMinX, yPrev, z0),
                            cull(UP | DOWN | SOUTH | EAST | WEST)
                    );
                }
            }
        }
    }

    private static void assembleBand(CopycatRenderContext context,
                                     AssemblyTransform transform,
                                     ArchCurveMath.CellProfile profile,
                                     List<ArchCurveMath.CurveSlice> slices,
                                     double xStart,
                                     double xEnd,
                                     double selMinX,
                                     int bandCull,
                                     ArchRenderPass pass) {
        double bandWidth = xEnd - xStart;
        boolean hasCurve = !slices.isEmpty();

        for (int i = 0; i < slices.size(); i++) {
            ArchCurveMath.CurveSlice slice = slices.get(i);
            double z0 = slice.z0();
            double z1 = slice.z1();
            double y0 = slice.y0();
            double y1 = slice.y1();
            double dz = z1 - z0;
            double dy = y1 - y0;

            boolean keepNorth = (i == 0) && z0 <= 1.0E-4 && y0 > 0.02;
            boolean keepSouth = (i == slices.size() - 1) && !profile.hasSolidTail() && z1 >= 16.0 - 1.0E-4 && y1 > 0.02;

            if (pass.includeFlat()) {
                int bodyCull = UP | bandCull;
                if (!keepNorth) bodyCull |= NORTH;
                if (!keepSouth) bodyCull |= SOUTH;

                context.assemblePiece(
                        transform,
                        vec3(xStart, 0, z0),
                        aabb(bandWidth, 16, dz).move(selMinX, 0, z0),
                        cull(bodyCull),
                        updateUV(slope(Direction.UP, (a, b) -> map(z0, z1, y0, y1, b)))
                );
            }

            if (pass.includeCurveTreads()) {
                double v0 = slice.v0();
                double vLen = slice.v1() - v0;
                double chordLen = slice.chordLength();
                double slopeDeg = Math.toDegrees(Math.atan2(dy, dz));

                if (vLen > 1.0E-5 && chordLen > 1.0E-5) {
                    context.assemblePiece(
                            transform,
                            vec3(xStart, -16, v0),
                            aabb(bandWidth, 16, vLen).move(selMinX, 0, v0),
                            cull(DOWN | NORTH | SOUTH | EAST | WEST),
                            scale(pivot(0, 0, v0), scale(1, 1, chordLen / vLen)),
                            translate(0, 0, -v0),
                            rotate(pivot(0, 0, 0), angle(-slopeDeg, 0, 0)),
                            translate(0, y0, z0)
                    );
                }
            }
        }

        if (pass.includeFlat() && profile.hasSolidTail()) {
            double zTail = hasCurve ? profile.zExit() : 0.0;
            double tailLen = 16.0 - zTail;
            if (tailLen > 1.0E-4) {
                int tailCull = bandCull | (hasCurve ? NORTH : 0);
                context.assemblePiece(
                        transform,
                        vec3(xStart, 0, zTail),
                        aabb(bandWidth, 16, tailLen).move(selMinX, 0, zTail),
                        cull(tailCull)
                );
            }
        }
    }
}
