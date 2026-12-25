package com.copycatsarches.client;

import com.copycatsarches.CopycatsArches;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = CopycatsArches.MODID, value = Dist.CLIENT)
public final class ArchKeys {

    private static final String CATEGORY = "key.categories." + CopycatsArches.MODID;

    public static final KeyMapping CYCLE_SPAN = new KeyMapping(
            "key." + CopycatsArches.MODID + ".cycle_span",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            CATEGORY
    );

    public static final KeyMapping CYCLE_SEGMENT = new KeyMapping(
            "key." + CopycatsArches.MODID + ".cycle_segment",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            CATEGORY
    );

    public static final KeyMapping CYCLE_EDGE = new KeyMapping(
            "key." + CopycatsArches.MODID + ".cycle_edge",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            CATEGORY
    );

    private ArchKeys() {
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(CYCLE_SPAN);
        event.register(CYCLE_SEGMENT);
        event.register(CYCLE_EDGE);
    }
}
