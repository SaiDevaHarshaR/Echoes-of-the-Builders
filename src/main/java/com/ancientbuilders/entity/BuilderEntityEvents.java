package com.ancientbuilders.entity;

import com.ancientbuilders.AncientBuilders;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

@EventBusSubscriber(modid = AncientBuilders.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class BuilderEntityEvents {
    private BuilderEntityEvents() {}

    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntityTypes.ANCIENT_BUILDER.get(), BuilderEntity.createAttributes().build());
        event.put(ModEntityTypes.AIRAVATA.get(), AiravataEntity.createAttributes().build());
        event.put(ModEntityTypes.REUBEN.get(), ReubenEntity.createAttributes().build());
    }
}
