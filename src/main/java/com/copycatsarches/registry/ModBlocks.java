package com.copycatsarches.registry;

import com.copycatsarches.CopycatsArches;
import com.copycatsarches.client.ArchClientModels;
import com.copycatsarches.content.arch.ArchBlockItem;
import com.copycatsarches.content.arch.CopycatArchBlock;
import com.copycatsarches.content.arch.CopycatArchLayerBlock;
import com.copycatsarches.content.arch.CopycatArchLayerModelCore;
import com.copycatsarches.content.arch.CopycatArchModelCore;
import com.copycatsarches.content.arch.CopycatVerticalArchBlock;
import com.copycatsarches.content.arch.CopycatVerticalArchLayerBlock;
import com.copycatsarches.content.arch.CopycatVerticalArchLayerModelCore;
import com.copycatsarches.content.arch.CopycatVerticalArchModelCore;
import com.copycatsplus.copycats.CCBuilderTransformers;
import com.copycatsplus.copycats.foundation.tooltip.CopycatCharacteristics;
import com.copycatsplus.copycats.foundation.tooltip.CopycatDescription;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullConsumer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

import java.util.function.Supplier;

import static com.simibubi.create.foundation.data.ModelGen.customItemModel;

public final class ModBlocks {

    private static final CreateRegistrate REGISTRATE = CopycatsArches.registrate();

    public static final BlockEntry<CopycatArchBlock> COPYCAT_ARCH =
            REGISTRATE.block("copycat_arch", CopycatArchBlock::new)
                    .transform(CCBuilderTransformers.copycat())
                    .onRegister(onClient(() -> ArchClientModels.createArchModel(CopycatArchModelCore::new)))
                    .item(ArchBlockItem::new)
                    .onRegister(CopycatDescription.register(
                            CopycatCharacteristics.COPYCAT,
                            CopycatCharacteristics.CT_TOGGLE
                    ))
                    .transform(customItemModel("copycat_base", "arch"))
                    .register();

    public static final BlockEntry<CopycatArchLayerBlock> COPYCAT_ARCH_LAYER =
            REGISTRATE.block("copycat_arch_layer", CopycatArchLayerBlock::new)
                    .transform(CCBuilderTransformers.copycat())
                    .onRegister(onClient(() -> ArchClientModels.createArchModel(CopycatArchLayerModelCore::new)))
                    .item(ArchBlockItem::new)
                    .onRegister(CopycatDescription.register(
                            CopycatCharacteristics.COPYCAT,
                            CopycatCharacteristics.CT_TOGGLE,
                            CopycatCharacteristics.STACKABLE
                    ))
                    .transform(customItemModel("copycat_base", "arch_layer"))
                    .register();

    public static final BlockEntry<CopycatVerticalArchBlock> COPYCAT_VERTICAL_ARCH =
            REGISTRATE.block("copycat_vertical_arch", CopycatVerticalArchBlock::new)
                    .transform(CCBuilderTransformers.copycat())
                    .onRegister(onClient(() -> ArchClientModels.createArchModel(CopycatVerticalArchModelCore::new)))
                    .item(ArchBlockItem::new)
                    .onRegister(CopycatDescription.register(
                            CopycatCharacteristics.COPYCAT,
                            CopycatCharacteristics.CT_TOGGLE
                    ))
                    .transform(customItemModel("copycat_base", "vertical_arch"))
                    .register();

    public static final BlockEntry<CopycatVerticalArchLayerBlock> COPYCAT_VERTICAL_ARCH_LAYER =
            REGISTRATE.block("copycat_vertical_arch_layer", CopycatVerticalArchLayerBlock::new)
                    .transform(CCBuilderTransformers.copycat())
                    .onRegister(onClient(() -> ArchClientModels.createArchModel(CopycatVerticalArchLayerModelCore::new)))
                    .item(ArchBlockItem::new)
                    .onRegister(CopycatDescription.register(
                            CopycatCharacteristics.COPYCAT,
                            CopycatCharacteristics.CT_TOGGLE,
                            CopycatCharacteristics.STACKABLE
                    ))
                    .transform(customItemModel("copycat_base", "vertical_arch_layer"))
                    .register();

    public static final BlockEntry<CopycatArchBlock> COPYCAT_PIXEL_ARCH =
            REGISTRATE.block("copycat_pixel_arch", p -> new CopycatArchBlock(p, true))
                    .transform(CCBuilderTransformers.copycat())
                    .onRegister(onClient(() -> ArchClientModels.createArchModel(CopycatArchModelCore::new)))
                    .item(ArchBlockItem::new)
                    .onRegister(CopycatDescription.register(
                            CopycatCharacteristics.COPYCAT,
                            CopycatCharacteristics.CT_TOGGLE
                    ))
                    .transform(customItemModel("copycat_base", "pixel_arch"))
                    .register();

    public static final BlockEntry<CopycatArchLayerBlock> COPYCAT_PIXEL_ARCH_LAYER =
            REGISTRATE.block("copycat_pixel_arch_layer", p -> new CopycatArchLayerBlock(p, true))
                    .transform(CCBuilderTransformers.copycat())
                    .onRegister(onClient(() -> ArchClientModels.createArchModel(CopycatArchLayerModelCore::new)))
                    .item(ArchBlockItem::new)
                    .onRegister(CopycatDescription.register(
                            CopycatCharacteristics.COPYCAT,
                            CopycatCharacteristics.CT_TOGGLE,
                            CopycatCharacteristics.STACKABLE
                    ))
                    .transform(customItemModel("copycat_base", "pixel_arch_layer"))
                    .register();

    public static final BlockEntry<CopycatVerticalArchBlock> COPYCAT_PIXEL_VERTICAL_ARCH =
            REGISTRATE.block("copycat_pixel_vertical_arch", p -> new CopycatVerticalArchBlock(p, true))
                    .transform(CCBuilderTransformers.copycat())
                    .onRegister(onClient(() -> ArchClientModels.createArchModel(CopycatVerticalArchModelCore::new)))
                    .item(ArchBlockItem::new)
                    .onRegister(CopycatDescription.register(
                            CopycatCharacteristics.COPYCAT,
                            CopycatCharacteristics.CT_TOGGLE
                    ))
                    .transform(customItemModel("copycat_base", "pixel_vertical_arch"))
                    .register();

    public static final BlockEntry<CopycatVerticalArchLayerBlock> COPYCAT_PIXEL_VERTICAL_ARCH_LAYER =
            REGISTRATE.block("copycat_pixel_vertical_arch_layer", p -> new CopycatVerticalArchLayerBlock(p, true))
                    .transform(CCBuilderTransformers.copycat())
                    .onRegister(onClient(() -> ArchClientModels.createArchModel(CopycatVerticalArchLayerModelCore::new)))
                    .item(ArchBlockItem::new)
                    .onRegister(CopycatDescription.register(
                            CopycatCharacteristics.COPYCAT,
                            CopycatCharacteristics.CT_TOGGLE,
                            CopycatCharacteristics.STACKABLE
                    ))
                    .transform(customItemModel("copycat_base", "pixel_vertical_arch_layer"))
                    .register();

    private ModBlocks() {
    }

    private static <T> NonNullConsumer<? super T> onClient(Supplier<NonNullConsumer<? super T>> supplier) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            return supplier.get();
        }
        return $ -> {
        };
    }

    public static void register() {
    }
}
