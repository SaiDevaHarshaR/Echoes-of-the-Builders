package com.ancientbuilders.event;

import com.ancientbuilders.AncientBuilders;
import com.ancientbuilders.civilization.CivilizationExpansionService;
import com.ancientbuilders.civilization.CivilizationSettlementService;
import com.ancientbuilders.family.BuilderFamilyService;
import com.ancientbuilders.story.MainCampaignService;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Low-frequency global scheduler for dimension-independent and off-screen world simulation. */
@EventBusSubscriber(modid = AncientBuilders.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class WorldSimulationEvents {
    private WorldSimulationEvents() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (server.getTickCount() % 20 != 0) return;
        CivilizationExpansionService.serverTick(server);
        BuilderFamilyService.simulateOffscreen(server);
        com.ancientbuilders.family.OffscreenMigrationService.simulate(server);
        for (var player : server.getPlayerList().getPlayers()) {
            MainCampaignService.tickPlayer(player, 20);
            if (server.getTickCount() % 600 == 0) {
                CivilizationSettlementService.tickPlayer(player);
            }
        }
    }
}
