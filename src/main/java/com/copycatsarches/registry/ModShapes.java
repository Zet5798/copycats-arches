package com.copycatsarches.registry;

import com.copycatsarches.arch.ArchCurveMath;
import com.copycatsarches.arch.ArchPart;
import com.copycatsarches.arch.ModBlockStateProperties.EdgeProfile;
import com.copycatsplus.copycats.CCBlockStateProperties.Side;
import com.copycatsplus.copycats.CCShapes;
import com.copycatsplus.copycats.CCShapes.MutableShape;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.MutableAABB;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.MutableVec3;
import net.createmod.catnip.data.Pair;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.copycatsplus.copycats.foundation.copycat.model.assembly.CopycatRenderContext.aabb;
import static com.copycatsplus.copycats.foundation.copycat.model.assembly.CopycatRenderContext.vec3;

/**
 * Cached collision and outlined {@link VoxelShape} lookup tables for all arch variants and edge thicknesses.
 */
public final class ModShapes {

    private static final Map<Integer, MutableShape> CANONICAL_CACHE = new ConcurrentHashMap<>();
    private static final Map<Long, VoxelShape> ARCH_CACHE = new ConcurrentHashMap<>();
    private static final Map<Long, VoxelShape> VERTICAL_ARCH_CACHE = new ConcurrentHashMap<>();
    private static final Map<Long, VoxelShape> ARCH_LAYER_CACHE = new ConcurrentHashMap<>();
    private static final Map<Long, VoxelShape> VERTICAL_ARCH_LAYER_CACHE = new ConcurrentHashMap<>();

    private ModShapes() {
    }

    private static MutableShape getCanonical(ArchPart part, int layers, int edgeLayers, boolean pixel) {
        int key = (pixel ? (1 << 16) : 0) | (part.ordinal() << 8) | (layers << 4) | edgeLayers;
        return CANONICAL_CACHE.computeIfAbsent(key, k -> buildCanonicalShape(part, 0.0, layers * 2.0, edgeLayers * 2.0, pixel));
    }

    private static MutableShape buildCanonicalShape(ArchPart part, double minX, double maxX, double edgeVoxels, boolean pixel) {
        double widthX = maxX - minX;
        List<ArchCurveMath.VoxelBox> rawBoxes;
        List<ArchCurveMath.OutlineEdge> rawEdges;
        if (pixel) {
            rawBoxes = ArchCurveMath.buildPixelCollisionBoxes(part.widthBlocks(), part.heightBlocks(), part.col(), part.row(), edgeVoxels);
            if (rawBoxes.isEmpty()) {
                return new MutableShape(List.of(), List.of());
            }
            rawEdges = ArchCurveMath.buildPixelOutlineEdges(part.widthBlocks(), part.heightBlocks(), part.col(), part.row(), edgeVoxels);
        } else {
            ArchCurveMath.CellProfile profile = part.profile(edgeVoxels);
            if (!profile.isNonEmpty()) {
                return new MutableShape(List.of(), List.of());
            }
            rawBoxes = ArchCurveMath.buildCollisionBoxes(profile, ArchCurveMath.SHAPE_SUBDIVISIONS);
            rawEdges = ArchCurveMath.buildOutlineEdges(profile, ArchCurveMath.ENHANCED_CURVE_STEPS);
        }

        List<MutableAABB> aabbs = new ArrayList<>(rawBoxes.size());
        for (ArchCurveMath.VoxelBox box : rawBoxes) {
            double h = box.maxY() - box.minY();
            double d = box.maxZ() - box.minZ();
            if (h > 1.0E-5 && d > 1.0E-5) {
                aabbs.add(aabb(widthX, h, d).move(minX, box.minY(), box.minZ()));
            }
        }

        List<Pair<MutableVec3, MutableVec3>> lines = new ArrayList<>(rawEdges.size());
        for (ArchCurveMath.OutlineEdge edge : rawEdges) {
            double x1 = edge.x1() <= 0.0 ? minX : maxX;
            double x2 = edge.x2() <= 0.0 ? minX : maxX;
            lines.add(CCShapes.line(vec3(x1, edge.y1(), edge.z1()), vec3(x2, edge.y2(), edge.z2())));
        }

        return new MutableShape(aabbs, lines);
    }

    private static VoxelShape toSafeShape(MutableShape shape) {
        return shape.boxes.isEmpty() ? Shapes.empty() : shape.toShape();
    }

    public static VoxelShape getArch(Direction facing, Half half, int edgeLayers, ArchPart part) {
        return getArch(facing, half, edgeLayers, part, false);
    }

    public static VoxelShape getArch(Direction facing, Half half, int edgeLayers, ArchPart part, boolean pixel) {
        long key = ((pixel ? 1L : 0L) << 30)
                | ((long) facing.get2DDataValue() << 16)
                | ((long) (half == Half.TOP ? 1 : 0) << 15)
                | ((long) edgeLayers << 8)
                | part.ordinal();
        return ARCH_CACHE.computeIfAbsent(key, k -> {
            MutableShape shape = getCanonical(part, 8, edgeLayers, pixel).copy();
            shape.flipY(half == Half.TOP);
            shape.rotateY((int) facing.toYRot());
            return toSafeShape(shape);
        });
    }

    public static VoxelShape getVerticalArch(Direction facing, int edgeLayers, ArchPart part) {
        return getVerticalArch(facing, edgeLayers, part, false);
    }

    public static VoxelShape getVerticalArch(Direction facing, int edgeLayers, ArchPart part, boolean pixel) {
        long key = ((pixel ? 1L : 0L) << 30)
                | ((long) facing.get2DDataValue() << 16)
                | ((long) edgeLayers << 8)
                | part.ordinal();
        return VERTICAL_ARCH_CACHE.computeIfAbsent(key, k -> {
            MutableShape shape = getCanonical(part, 8, edgeLayers, pixel).copy();
            shape.rotateZ(-90);
            shape.rotateY((int) facing.toYRot());
            return toSafeShape(shape);
        });
    }

    public static VoxelShape getArchLayer(Direction facing, Half half, Side side, int layers, EdgeProfile edgeProfile, ArchPart part) {
        return getArchLayer(facing, half, side, layers, edgeProfile, part, false);
    }

    public static VoxelShape getArchLayer(Direction facing, Half half, Side side, int layers, EdgeProfile edgeProfile, ArchPart part, boolean pixel) {
        long key = ((pixel ? 1L : 0L) << 30)
                | ((long) facing.get2DDataValue() << 24)
                | ((long) (half == Half.TOP ? 1 : 0) << 23)
                | ((long) (side == Side.RIGHT ? 1 : 0) << 22)
                | ((long) layers << 16)
                | ((long) edgeProfile.ordinal() << 8)
                | part.ordinal();
        return ARCH_LAYER_CACHE.computeIfAbsent(key, k -> {
            MutableShape shape = getCanonical(part, layers, edgeProfile.edgeLayers(), pixel).copy();
            shape.flipX(side == Side.RIGHT);
            shape.flipY(half == Half.TOP);
            shape.rotateY((int) facing.toYRot());
            return toSafeShape(shape);
        });
    }

    public static VoxelShape getVerticalArchLayer(Direction facing, Half half, int layers, EdgeProfile edgeProfile, ArchPart part) {
        return getVerticalArchLayer(facing, half, layers, edgeProfile, part, false);
    }

    public static VoxelShape getVerticalArchLayer(Direction facing, Half half, int layers, EdgeProfile edgeProfile, ArchPart part, boolean pixel) {
        long key = ((pixel ? 1L : 0L) << 30)
                | ((long) facing.get2DDataValue() << 24)
                | ((long) (half == Half.TOP ? 1 : 0) << 23)
                | ((long) layers << 16)
                | ((long) edgeProfile.ordinal() << 8)
                | part.ordinal();
        return VERTICAL_ARCH_LAYER_CACHE.computeIfAbsent(key, k -> {
            MutableShape shape = getCanonical(part, layers, edgeProfile.edgeLayers(), pixel).copy();
            shape.flipX(half == Half.TOP);
            shape.rotateZ(-90);
            shape.rotateY((int) facing.toYRot());
            return toSafeShape(shape);
        });
    }
}
