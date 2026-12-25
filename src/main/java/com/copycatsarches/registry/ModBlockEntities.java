package com.copycatsarches.registry;

import com.copycatsarches.CopycatsArches;
import com.copycatsplus.copycats.foundation.copycat.CCCopycatBlockEntity;
import com.tterrag.registrate.util.entry.BlockEntityEntry;

public final class ModBlockEntities {

    public static final BlockEntityEntry<CCCopycatBlockEntity> ARCH_COPYCAT =
            CopycatsArches.registrate().blockEntity("arch_copycat", CCCopycatBlockEntity::new)
                    .validBlocks(
                            ModBlocks.COPYCAT_ARCH,
                            ModBlocks.COPYCAT_ARCH_LAYER,
                            ModBlocks.COPYCAT_VERTICAL_ARCH,
                            ModBlocks.COPYCAT_VERTICAL_ARCH_LAYER,
                            ModBlocks.COPYCAT_PIXEL_ARCH,
                            ModBlocks.COPYCAT_PIXEL_ARCH_LAYER,
                            ModBlocks.COPYCAT_PIXEL_VERTICAL_ARCH,
                            ModBlocks.COPYCAT_PIXEL_VERTICAL_ARCH_LAYER
                    )
                    .register();

    private ModBlockEntities() {
    }

    public static void register() {
    }
}
