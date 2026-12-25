package com.copycatsarches.client;

import com.copycatsarches.content.arch.AbstractArchModelCore;
import com.copycatsarches.content.arch.CopycatArchBakedModel;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.util.nullness.NonNullConsumer;
import net.minecraft.world.level.block.Block;

import java.util.function.Supplier;

/**
 * Client-only block model registration helpers isolated from {@link com.copycatsarches.registry.ModBlocks}
 * so dedicated servers never verify client model classes.
 */
public final class ArchClientModels {

    private ArchClientModels() {
    }

    public static NonNullConsumer<? super Block> createArchModel(Supplier<? extends AbstractArchModelCore> coreSupplier) {
        return CreateRegistrate.blockModel(() -> original -> new CopycatArchBakedModel(original, coreSupplier.get()));
    }
}
