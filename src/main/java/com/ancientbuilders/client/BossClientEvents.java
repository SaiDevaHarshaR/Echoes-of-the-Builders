package com.ancientbuilders.client;

import com.ancientbuilders.AncientBuilders;
import com.ancientbuilders.boss.ModBossEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = AncientBuilders.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BossClientEvents {
    private BossClientEvents() {}

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(AncientSentinelModel.LAYER_LOCATION, AncientSentinelModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        for (var boss : ModBossEntities.ALL) {
            event.registerEntityRenderer(boss.get(), AncientSentinelRenderer::new);
        }
    }
}
