package com.ancientbuilders.event;

import com.ancientbuilders.AncientBuilders;
import com.ancientbuilders.boss.AncientSentinelEntity;
import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.data.SpecialBuilderWorldData;
import com.ancientbuilders.data.model.BuilderMemoryRecord;
import com.ancientbuilders.data.model.RelationshipRecord;
import com.ancientbuilders.dialogue.BuilderDialogueService;
import com.ancientbuilders.entity.BuilderEntity;
import com.ancientbuilders.society.LivingSocietyData;
import com.ancientbuilders.society.LivingSocietyService;
import com.ancientbuilders.quest.QuestEventType;
import com.ancientbuilders.quest.QuestService;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class BuilderInteractionEvents {
    private static final long HARM_MEMORY_COOLDOWN = 100L;

    private BuilderInteractionEvents() {}

    @SubscribeEvent
    public static void onBuilderInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (event.getTarget() instanceof AncientSentinelEntity boss) {
            if (!(event.getEntity() instanceof ServerPlayer player) || !player.isCrouching() || boss.isNegotiated()) return;
            BuilderEntity ally = LivingSocietyService.nearestBuilder(player, 16.0D);
            RelationshipRecord trust = ally == null ? null
                    : BuilderWorldData.get(player.getServer()).relationship(ally.getUUID(), player.getUUID()).orElse(null);
            boolean relationshipApproach = ally != null && !ally.isHostileSpecial() && trust != null
                    && com.ancientbuilders.society.SocietyRules.relationshipCanResolveBoss(trust.trust(), trust.affinity());
            boolean languageApproach = ally != null && !ally.isHostileSpecial()
                    && LivingSocietyService.languageProgress(player) >= 5;
            boolean puzzleApproach = BuilderWorldData.get(player.getServer()).discoverySnapshot().stream()
                    .anyMatch(discovery -> discovery.discoveryKey().equals("ancient_puzzle")
                            && discovery.dimension().equals(player.serverLevel().dimension().location().toString()));
            boolean materialApproach = player.getMainHandItem().is(Items.AMETHYST_SHARD);
            // Each encounter has a different set of acceptable peaceful approaches;
            // at least two routes remain viable for every variant.
            boolean validApproach = switch (boss.getVariant()) {
                case 0 -> puzzleApproach || relationshipApproach || materialApproach;
                case 1 -> materialApproach || languageApproach;
                case 2 -> languageApproach || relationshipApproach;
                case 3 -> relationshipApproach || puzzleApproach;
                case 4 -> puzzleApproach || materialApproach || languageApproach;
                default -> relationshipApproach || languageApproach || puzzleApproach;
            };
            if (!validApproach) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "This encounter requires a different kind of preparation. Consider ancient mechanisms, private-language knowledge, a trusted Builder, or a meaningful offering."));
                return;
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (materialApproach && !relationshipApproach && !languageApproach && !puzzleApproach) player.getMainHandItem().shrink(1);
            boss.resolveNegotiated();
            com.ancientbuilders.civilization.RelicService.grantBossRelic(player, boss.getVariant());
            String approach = relationshipApproach ? "builder_relationship"
                    : languageApproach ? "private_language" : puzzleApproach ? "solved_ancient_puzzle" : "offering";
            LivingSocietyService.recordBossNegotiation(player, boss.getVariant(), approach);
            com.ancientbuilders.boss.BossCampaignService.recordResolution(player, boss.getVariant(), true);
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "The encounter resolves without combat. This choice has been recorded."));
            return;
        }
        if (!(event.getTarget() instanceof BuilderEntity builder)) return;

        if (event.getItemStack().isEmpty()) {
            // Sneaking reads the Builder's personal journal without starting a conversation.
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (event.getEntity() instanceof ServerPlayer player) {
                if (player.isCrouching()) {
                    com.ancientbuilders.society.LivingSocietyService.readJournal(player, builder);
                } else if (!com.ancientbuilders.society.LivingSocietyService.deliverErrand(player, builder)) {
                    BuilderDialogueService.greet(builder, player);
                    com.ancientbuilders.society.LivingSocietyService.offerRandomErrand(player, builder);
                }
            }
            return;
        }

        // Sneak + a simple valuable item is an explicit gift action; all other item interactions stay vanilla.
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isCrouching()) return;
        var offered = event.getItemStack();
        boolean relationshipGift = offered.is(Items.EMERALD) || offered.is(Items.GOLD_INGOT);
        boolean campSupply = offered.is(Items.OAK_PLANKS) || offered.is(Items.BREAD) || offered.is(Items.IRON_INGOT);
        boolean projectIdea = offered.is(Items.PAPER);
        if (!relationshipGift && !campSupply && !projectIdea) return;
        if (!(builder.level() instanceof ServerLevel level)) return;

        boolean emeraldGift = offered.is(Items.EMERALD);
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        offered.shrink(1);
        long tick = level.getServer().getTickCount();
        BuilderWorldData data = BuilderWorldData.get(level.getServer());
        if (relationshipGift) {
            int affinityGain = emeraldGift ? 4 : 2;
            data.adjustRelationship(builder.getUUID(), player.getUUID(), affinityGain, 6,
                    "gifted", tick);
            SpecialBuilderWorldData.get(level.getServer()).adjustConduct(player.getUUID(), emeraldGift ? 6 : 3);
            LivingSocietyService.influenceByPlayerSupport(player, builder);
            QuestService.recordEvent(player, QuestEventType.BUILDER_HELP, "gift");
            String summary = "The player offered me a thoughtful gift.";
            if (!data.hasRecentMemory(builder.getUUID(), "player_gift", summary, tick, 1_200L)) {
                data.addMemory(BuilderMemoryRecord.create(builder.getUUID(), "player_gift", summary, tick, 30));
            }
        }
        if (projectIdea) {
            LivingSocietyService.contributeProjectIdea(player, builder);
        } else {
            com.ancientbuilders.society.LivingSocietyService.contributeToCamp(player, builder, offered.getItem());
        }
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                builder.getProfileLabel() + (projectIdea ? " considers your design idea." : " accepts your offering.")));
    }

    @SubscribeEvent
    public static void onBuilderDamaged(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof BuilderEntity builder)) return;
        if (!(builder.level() instanceof ServerLevel level)) return;
        if (!(event.getSource().getEntity() instanceof Player attacker)) return;
        if (!(attacker instanceof ServerPlayer player) || event.getNewDamage() <= 0.0F) return;

        long tick = level.getServer().getTickCount();
        BuilderWorldData data = BuilderWorldData.get(level.getServer());
        int penalty = Math.max(1, Math.min(15, Math.round(event.getNewDamage() * 2.0F)));
        data.adjustRelationship(builder.getUUID(), player.getUUID(), -penalty,
                -Math.min(20, penalty + 2), "harmed", tick);
        SpecialBuilderWorldData.get(level.getServer()).adjustConduct(player.getUUID(), -Math.min(24, penalty * 2));

        String summary = "The player harmed me.";
        if (!data.hasRecentMemory(builder.getUUID(), "player_harm", summary, tick, HARM_MEMORY_COOLDOWN)) {
            data.addMemory(BuilderMemoryRecord.create(builder.getUUID(), "player_harm", summary,
                    tick, Math.min(100, 30 + penalty * 3)));
        }
        if (attacker instanceof ServerPlayer serverPlayer) {
            LivingSocietyService.recordDimensionTrauma(builder, serverPlayer);
        }
    }

    /** Rare rescue: a nearby trusted Builder can intercept a lethal blow once per in-game day. */
    @SubscribeEvent
    public static void onNearDeathRescue(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getNewDamage() < player.getHealth()) return;
        long tick = player.getServer().getTickCount();
        LivingSocietyData society = LivingSocietyData.get(player.getServer());
        String key = player.getUUID().toString();
        var cooldown = society.get("rescue_cooldown", key).orElse(null);
        if (cooldown != null && tick - cooldown.getLong("tick") < 24_000L) return;
        BuilderEntity helper = LivingSocietyService.nearestBuilder(player, 9.0D);
        if (helper == null || helper.isHostileSpecial()) return;
        RelationshipRecord relationship = BuilderWorldData.get(player.getServer())
                .relationship(helper.getUUID(), player.getUUID()).orElse(null);
        if (relationship == null || relationship.trust() < 45 || relationship.affinity() < 10) return;
        double chance = com.ancientbuilders.society.SocietyRules.rescueChance(
                relationship.trust(), relationship.affinity());
        if (chance <= 0.0D || player.getRandom().nextDouble() > chance) return;
        event.setNewDamage(0.0F);
        player.setHealth(Math.max(2.0F, Math.min(player.getMaxHealth(), 4.0F)));
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 100, 0));
        helper.getLookControl().setLookAt(player, 30.0F, 30.0F);
        CompoundTag saved = new CompoundTag();
        saved.putLong("tick", tick);
        saved.putString("helper", helper.getUUID().toString());
        society.put("rescue_cooldown", key, saved);
        BuilderWorldData data = BuilderWorldData.get(player.getServer());
        data.adjustRelationship(helper.getUUID(), player.getUUID(), 6, 10, "saved_life", tick);
        data.addMemory(BuilderMemoryRecord.create(helper.getUUID(), "near_death_rescue",
                "I intervened when the player's life was in danger.", tick, 80));
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                helper.getProfileLabel() + " intervened at the last moment. You survived."));
    }
}
