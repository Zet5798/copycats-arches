package com.copycatsarches;

import com.copycatsarches.arch.ArchPlacementState;
import com.copycatsarches.network.ArchSelectionPacket;
import com.copycatsarches.network.CyclePlacedArchEdgePacket;
import com.copycatsarches.registry.ModBlockEntities;
import com.copycatsarches.registry.ModBlocks;
import com.copycatsarches.registry.ModCreativeTabs;
import com.copycatsplus.copycats.foundation.tooltip.CopycatDescription;
import com.copycatsplus.copycats.utility.TooltipUtils;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(CopycatsArches.MODID)
public class CopycatsArches {
    public static final String MODID = "copycatsarches";
    public static final String NAME = "Create: Copycats+ Arches";
    public static final Logger LOGGER = LoggerFactory.getLogger(NAME);

    private static final CreateRegistrate REGISTRATE = CreateRegistrate.create(MODID)
            .defaultCreativeTab((ResourceKey<CreativeModeTab>) null)
            .setTooltipModifierFactory(item -> TooltipUtils.sequential(
                    CopycatDescription.create(item),
                    new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE),
                    TooltipModifier.mapNull(KineticStats.create(item))
            ));

    public CopycatsArches(IEventBus modBus, ModContainer container) {
        REGISTRATE.registerEventListeners(modBus);
        ModCreativeTabs.register(modBus);
        ModBlocks.register();
        ModBlockEntities.register();

        modBus.addListener(this::registerPayloads);
        NeoForge.EVENT_BUS.addListener(this::onPlayerLogout);

        LOGGER.info("Initialized {}", NAME);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(
                ArchSelectionPacket.TYPE,
                ArchSelectionPacket.STREAM_CODEC,
                ArchSelectionPacket::handle
        );
        registrar.playToServer(
                CyclePlacedArchEdgePacket.TYPE,
                CyclePlacedArchEdgePacket.STREAM_CODEC,
                CyclePlacedArchEdgePacket::handle
        );
    }

    private void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ArchPlacementState.clearServerPlayer(event.getEntity().getUUID());
    }

    public static CreateRegistrate registrate() {
        return REGISTRATE;
    }

    public static ResourceLocation asResource(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
