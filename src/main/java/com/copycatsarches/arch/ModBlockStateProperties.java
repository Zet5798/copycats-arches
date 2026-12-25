package com.copycatsarches.arch;

import com.copycatsplus.copycats.CCBlockStateProperties;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

public final class ModBlockStateProperties {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
    public static final IntegerProperty LAYERS = BlockStateProperties.LAYERS;
    public static final EnumProperty<CCBlockStateProperties.Side> SIDE = CCBlockStateProperties.SIDE;
    public static final EnumProperty<ArchPart> ARCH_PART = EnumProperty.create("arch_part", ArchPart.class);

    /**
     * Edge collar thickness in 2px layers (0 = 0px sharp, 4 = 8px slab-thick, up to 7 = 14px).
     */
    public static final IntegerProperty EDGE_LAYERS = IntegerProperty.create("edge_layers", 0, ArchCurveMath.MAX_EDGE_LAYERS);

    /**
     * Compact edge preset for layered arch blocks (0px sharp, 4px quarter, 8px slab-thick).
     */
    public static final EnumProperty<EdgeProfile> EDGE_PROFILE = EnumProperty.create("edge_profile", EdgeProfile.class);

    private ModBlockStateProperties() {
    }

    public enum EdgeProfile implements StringRepresentable {
        SHARP(0),
        QUARTER(2),
        SLAB(4);

        private final int edgeLayers;

        EdgeProfile(int edgeLayers) {
            this.edgeLayers = edgeLayers;
        }

        public int edgeLayers() {
            return edgeLayers;
        }

        public double edgeVoxels() {
            return edgeLayers * 2.0;
        }

        public static EdgeProfile nearestFromLayers(int edgeLayers) {
            if (edgeLayers >= 3) {
                return SLAB;
            }
            if (edgeLayers >= 1) {
                return QUARTER;
            }
            return SHARP;
        }

        @Override
        public @NotNull String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
