package com.ancientbuilders.client.animation;

import com.ancientbuilders.AncientBuilders;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/** Drops parsed Blockbench clips whenever vanilla/resource-pack assets are reloaded. */
@EventBusSubscriber(modid = AncientBuilders.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AnimationResourceReloadEvents {
    private AnimationResourceReloadEvents() {}

    @SubscribeEvent
    public static void registerReloadListener(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> BlockbenchAnimationPlayer.clearCache());
    }
}
