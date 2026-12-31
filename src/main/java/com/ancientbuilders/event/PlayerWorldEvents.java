package com.ancientbuilders.event;

import com.ancientbuilders.AncientBuilders;
import com.ancientbuilders.config.AncientBuildersConfig;
import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.data.DeathSnapshot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

@EventBusSubscriber(modid = AncientBuilders.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class PlayerWorldEvents {
    private PlayerWorldEvents() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!AncientBuildersConfig.FORCE_KEEP_INVENTORY.get()) return;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(true, event.getServer());
        }
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        // Enforce the locked project rule at the point where Minecraft evaluates death.
        if (AncientBuildersConfig.FORCE_KEEP_INVENTORY.get()) {
            player.serverLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY)
                    .set(true, player.getServer());
        }

        DeathSnapshot snapshot = new DeathSnapshot(
                player.serverLevel().dimension(),
                player.position(),
                player.getYRot(),
                player.getXRot()
        );
        BuilderWorldData.get(player.getServer()).storeDeath(player.getUUID(), snapshot);
    }

    @SubscribeEvent
    public static void onPlayerRespawnPosition(PlayerRespawnPositionEvent event) {
        if (!AncientBuildersConfig.RESPAWN_AT_DEATH_POSITION.get()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        BuilderWorldData data = BuilderWorldData.get(player.getServer());
        data.peekDeath(player.getUUID()).ifPresent(snapshot -> {
            ServerLevel targetLevel = player.getServer().getLevel(snapshot.dimension());
            if (targetLevel == null) return;

            DimensionTransition exactDeathPosition = new DimensionTransition(
                    targetLevel,
                    snapshot.position(),
                    Vec3.ZERO,
                    snapshot.yaw(),
                    snapshot.pitch(),
                    false,
                    DimensionTransition.DO_NOTHING
            );
            event.setDimensionTransition(exactDeathPosition);
            data.consumeDeath(player.getUUID());
        });
    }
}
