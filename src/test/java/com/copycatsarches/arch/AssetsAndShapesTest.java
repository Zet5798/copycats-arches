package com.copycatsarches.arch;

import com.copycatsarches.registry.ModShapes;
import com.copycatsplus.copycats.CCBlockStateProperties.Side;
import com.google.gson.JsonParser;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AssetsAndShapesTest {

    @Test
    void allBlockAndItemAssetsAndDataJsonsAreValid() {
        List<String> resources = List.of(
                "/assets/copycatsarches/blockstates/copycat_arch.json",
                "/assets/copycatsarches/blockstates/copycat_arch_layer.json",
                "/assets/copycatsarches/blockstates/copycat_vertical_arch.json",
                "/assets/copycatsarches/blockstates/copycat_vertical_arch_layer.json",
                "/assets/copycatsarches/blockstates/copycat_pixel_arch.json",
                "/assets/copycatsarches/blockstates/copycat_pixel_arch_layer.json",
                "/assets/copycatsarches/blockstates/copycat_pixel_vertical_arch.json",
                "/assets/copycatsarches/blockstates/copycat_pixel_vertical_arch_layer.json",
                "/assets/copycatsarches/models/item/copycat_arch.json",
                "/assets/copycatsarches/models/item/copycat_arch_layer.json",
                "/assets/copycatsarches/models/item/copycat_vertical_arch.json",
                "/assets/copycatsarches/models/item/copycat_vertical_arch_layer.json",
                "/assets/copycatsarches/models/item/copycat_pixel_arch.json",
                "/assets/copycatsarches/models/item/copycat_pixel_arch_layer.json",
                "/assets/copycatsarches/models/item/copycat_pixel_vertical_arch.json",
                "/assets/copycatsarches/models/item/copycat_pixel_vertical_arch_layer.json",
                "/assets/copycatsarches/models/block/copycat_base/arch.json",
                "/assets/copycatsarches/models/block/copycat_base/arch_layer.json",
                "/assets/copycatsarches/models/block/copycat_base/vertical_arch.json",
                "/assets/copycatsarches/models/block/copycat_base/vertical_arch_layer.json",
                "/assets/copycatsarches/models/block/copycat_base/pixel_arch.json",
                "/assets/copycatsarches/models/block/copycat_base/pixel_arch_layer.json",
                "/assets/copycatsarches/models/block/copycat_base/pixel_vertical_arch.json",
                "/assets/copycatsarches/models/block/copycat_base/pixel_vertical_arch_layer.json",
                "/assets/copycatsarches/lang/en_us.json",
                "/data/copycatsarches/loot_table/blocks/copycat_arch.json",
                "/data/copycatsarches/loot_table/blocks/copycat_arch_layer.json",
                "/data/copycatsarches/loot_table/blocks/copycat_vertical_arch.json",
                "/data/copycatsarches/loot_table/blocks/copycat_vertical_arch_layer.json",
                "/data/copycatsarches/loot_table/blocks/copycat_pixel_arch.json",
                "/data/copycatsarches/loot_table/blocks/copycat_pixel_arch_layer.json",
                "/data/copycatsarches/loot_table/blocks/copycat_pixel_vertical_arch.json",
                "/data/copycatsarches/loot_table/blocks/copycat_pixel_vertical_arch_layer.json",
                "/data/copycatsarches/recipe/stonecutting/copycat_arch.json",
                "/data/copycatsarches/recipe/stonecutting/copycat_arch_layer.json",
                "/data/copycatsarches/recipe/stonecutting/copycat_vertical_arch.json",
                "/data/copycatsarches/recipe/stonecutting/copycat_vertical_arch_layer.json",
                "/data/copycatsarches/recipe/stonecutting/copycat_pixel_arch.json",
                "/data/copycatsarches/recipe/stonecutting/copycat_pixel_arch_layer.json",
                "/data/copycatsarches/recipe/stonecutting/copycat_pixel_vertical_arch.json",
                "/data/copycatsarches/recipe/stonecutting/copycat_pixel_vertical_arch_layer.json",
                "/data/copycatsarches/recipe/stonecutting/copycat_arch_from_pixel.json",
                "/data/copycatsarches/recipe/stonecutting/copycat_pixel_arch_from_smooth.json",
                "/data/copycatsarches/recipe/stonecutting/copycat_arch_layer_from_pixel.json",
                "/data/copycatsarches/recipe/stonecutting/copycat_pixel_arch_layer_from_smooth.json",
                "/data/copycatsarches/recipe/stonecutting/copycat_vertical_arch_from_pixel.json",
                "/data/copycatsarches/recipe/stonecutting/copycat_pixel_vertical_arch_from_smooth.json",
                "/data/copycatsarches/recipe/stonecutting/copycat_vertical_arch_layer_from_pixel.json",
                "/data/copycatsarches/recipe/stonecutting/copycat_pixel_vertical_arch_layer_from_smooth.json",
                "/data/copycatsarches/recipe/crafting/copycat_arch_from_conversion.json",
                "/data/copycatsarches/recipe/crafting/copycat_vertical_arch_from_conversion.json",
                "/data/copycatsarches/recipe/crafting/copycat_arch_layer_from_conversion.json",
                "/data/copycatsarches/recipe/crafting/copycat_vertical_arch_layer_from_conversion.json",
                "/data/copycatsarches/recipe/crafting/copycat_pixel_arch_from_conversion.json",
                "/data/copycatsarches/recipe/crafting/copycat_pixel_vertical_arch_from_conversion.json",
                "/data/copycatsarches/recipe/crafting/copycat_pixel_arch_layer_from_conversion.json",
                "/data/copycatsarches/recipe/crafting/copycat_pixel_vertical_arch_layer_from_conversion.json",
                "/data/minecraft/tags/block/mineable/pickaxe.json",
                "/data/minecraft/tags/block/mineable/axe.json"
        );

        for (String path : resources) {
            try (InputStream stream = AssetsAndShapesTest.class.getResourceAsStream(path)) {
                assertNotNull(stream, "Missing resource on classpath: " + path);
                assertDoesNotThrow(
                        () -> JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)),
                        "Invalid JSON in: " + path
                );
            } catch (Exception e) {
                fail("Failed reading resource: " + path, e);
            }
        }
    }

    @Test
    void modShapesBuildNonEmptyShapesForAllActiveStatesAndEdges() {
        for (boolean pixel : new boolean[]{false, true}) {
            for (int edgeLayers : new int[]{0, 2, 4, 7}) {
                double edgeVoxels = edgeLayers * 2.0;
                for (ArchSpan span : ArchSpan.values()) {
                    for (ArchPart part : span.partsForEdge(edgeVoxels, pixel)) {
                        for (Direction facing : Direction.Plane.HORIZONTAL) {
                            for (Half half : Half.values()) {
                                VoxelShape arch = ModShapes.getArch(facing, half, edgeLayers, part, pixel);
                                assertFalse(arch.isEmpty(), "Empty arch shape for " + facing + " " + half + " edge=" + edgeLayers + " " + part + " pixel=" + pixel);
                            }
                            VoxelShape vert = ModShapes.getVerticalArch(facing, edgeLayers, part, pixel);
                            assertFalse(vert.isEmpty());
                        }
                    }
                }
            }

            for (ModBlockStateProperties.EdgeProfile edgeProfile : ModBlockStateProperties.EdgeProfile.values()) {
                for (ArchSpan span : ArchSpan.values()) {
                    for (ArchPart part : span.partsForEdge(edgeProfile.edgeVoxels(), pixel)) {
                        for (Direction facing : Direction.Plane.HORIZONTAL) {
                            for (Half half : Half.values()) {
                                for (int layers : new int[]{1, 4, 8}) {
                                    VoxelShape vertLayer = ModShapes.getVerticalArchLayer(facing, half, layers, edgeProfile, part, pixel);
                                    assertFalse(vertLayer.isEmpty());
                                    for (Side side : Side.values()) {
                                        VoxelShape archLayer = ModShapes.getArchLayer(facing, half, side, layers, edgeProfile, part, pixel);
                                        assertFalse(archLayer.isEmpty());
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
