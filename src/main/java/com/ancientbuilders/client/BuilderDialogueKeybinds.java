package com.ancientbuilders.client;

import com.ancientbuilders.AncientBuilders;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = AncientBuilders.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BuilderDialogueKeybinds {
    public static final KeyMapping OPEN_DIALOGUE = new KeyMapping(
            "key.ancientbuilders.dialogue", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B, "key.categories.ancientbuilders");
    public static final KeyMapping OPEN_JOURNAL = new KeyMapping(
            "key.ancientbuilders.journal", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J, "key.categories.ancientbuilders");

    private BuilderDialogueKeybinds() {}

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(OPEN_DIALOGUE);
        event.register(OPEN_JOURNAL);
    }
}
