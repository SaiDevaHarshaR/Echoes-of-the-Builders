package com.ancientbuilders.client;

import com.ancientbuilders.AncientBuilders;
import com.ancientbuilders.entity.ModEntityTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = AncientBuilders.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BuilderClientEvents {
    private BuilderClientEvents() {}

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BuilderModel.LAYER_LOCATION, BuilderModel::createBodyLayer);
        event.registerLayerDefinition(AiravataModel.LAYER_LOCATION, AiravataModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntityTypes.ANCIENT_BUILDER.get(), BuilderRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.AIRAVATA.get(), AiravataRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.REUBEN.get(), ReubenRenderer::new);
    }
}
