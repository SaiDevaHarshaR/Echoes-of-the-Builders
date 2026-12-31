package com.ancientbuilders.event;

import com.ancientbuilders.AncientBuilders;
import com.ancientbuilders.entity.SpecialBuilderEncounterService;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Performs encounter rolls infrequently, avoiding per-tick random work. */
@EventBusSubscriber(modid = AncientBuilders.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class SpecialBuilderEncounterEvents {
    private SpecialBuilderEncounterEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.tickCount % 600 != 0) return; // one roll every 30 seconds of active play
        SpecialBuilderEncounterService.tryRandomEncounter(player);
    }
}
