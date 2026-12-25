package com.copycatsarches.registry;

import com.copycatsarches.CopycatsArches;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {

    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CopycatsArches.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + CopycatsArches.MODID))
                    .icon(() -> ModBlocks.COPYCAT_ARCH.asStack())
                    .displayItems((params, output) -> {
                        output.accept(ModBlocks.COPYCAT_ARCH.asStack());
                        output.accept(ModBlocks.COPYCAT_ARCH_LAYER.asStack());
                        output.accept(ModBlocks.COPYCAT_VERTICAL_ARCH.asStack());
                        output.accept(ModBlocks.COPYCAT_VERTICAL_ARCH_LAYER.asStack());
                        output.accept(ModBlocks.COPYCAT_PIXEL_ARCH.asStack());
                        output.accept(ModBlocks.COPYCAT_PIXEL_ARCH_LAYER.asStack());
                        output.accept(ModBlocks.COPYCAT_PIXEL_VERTICAL_ARCH.asStack());
                        output.accept(ModBlocks.COPYCAT_PIXEL_VERTICAL_ARCH_LAYER.asStack());
                    })
                    .build()
    );

    private ModCreativeTabs() {
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}
