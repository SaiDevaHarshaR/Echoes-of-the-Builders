package com.ancientbuilders.boss;

import com.ancientbuilders.AncientBuilders;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

@EventBusSubscriber(modid = AncientBuilders.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class BossAttributeEvents {
    private BossAttributeEvents() {}

    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        for (var boss : ModBossEntities.ALL) {
            event.put(boss.get(), AncientSentinelEntity.createAttributes().build());
        }
    }
}
