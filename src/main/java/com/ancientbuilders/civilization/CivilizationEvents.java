package com.ancientbuilders.civilization;

import com.ancientbuilders.AncientBuilders;
import com.ancientbuilders.worldgen.ModBlocks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.minecraft.server.level.ServerLevel;

@EventBusSubscriber(modid = AncientBuilders.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class CivilizationEvents {
    private CivilizationEvents() {}

    /** Use an offering at a memory anchor to develop one research discipline. */
    @SubscribeEvent
    public static void onAnchorStudy(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !event.getEntity().isCrouching()) return;
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide) return;
        if (!event.getLevel().getBlockState(event.getPos()).is(ModBlocks.BUILDER_MEMORY_ANCHOR.get())) return;
        if (CivilizationExpansionService.studyAtAnchor(player, event.getItemStack())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(false));
        }
    }

    /** A destroyed registered barrel immediately loses its shared-stockpile designation. */
    @SubscribeEvent
    public static void onRegisteredStockpileBroken(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            SettlementStockpileRegistry.onBlockBroken(level, event.getPos());
        }
    }

    /** Existing non-Builder intelligent/guardian species can be studied through repeated interaction. */
    @SubscribeEvent
    public static void onCreatureContact(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !event.getEntity().isCrouching()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var target = event.getTarget();
        String kind = null;
        if (target instanceof Piglin) kind = "Nether piglin society";
        else if (target instanceof EnderMan) kind = "Ender creature";
        else if (target instanceof Guardian) kind = "Ancient guardian species";
        else if (target instanceof Allay) kind = "Resonant helper species";
        else if (target instanceof WanderingTrader) kind = "Wandering trader network";
        else if (target instanceof Villager) kind = "Village society";
        if (kind != null) CivilizationExpansionService.recordCreatureContact(player, kind);
    }
}
