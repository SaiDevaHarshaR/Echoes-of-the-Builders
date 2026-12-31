package com.ancientbuilders.boss;

import com.ancientbuilders.AncientBuilders;
import com.ancientbuilders.quest.QuestEventType;
import com.ancientbuilders.quest.QuestService;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

@EventBusSubscriber(modid = AncientBuilders.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class BossEntityEvents {
    private BossEntityEvents() {}

    @SubscribeEvent
    public static void onBossDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof AncientSentinelEntity boss)) return;
        ServerPlayer player = event.getSource().getEntity() instanceof ServerPlayer direct ? direct : null;
        if (player == null && boss.level() instanceof net.minecraft.server.level.ServerLevel level) {
            player = level.players().stream().filter(candidate -> candidate.distanceToSqr(boss) <= 48.0D * 48.0D)
                    .min(java.util.Comparator.comparingDouble(candidate -> candidate.distanceToSqr(boss)))
                    .orElse(null);
        }
        if (player != null) {
            QuestService.recordEvent(player, QuestEventType.BOSS, "*");
            com.ancientbuilders.society.LivingSocietyService.recordBossCombatVictory(player, boss.getVariant());
            BossCampaignService.recordResolution(player, boss.getVariant(), false);
            com.ancientbuilders.civilization.RelicService.grantBossRelic(player, boss.getVariant());
        }
    }
}
