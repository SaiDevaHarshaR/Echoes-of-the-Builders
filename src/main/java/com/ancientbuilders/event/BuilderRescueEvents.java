package com.ancientbuilders.event;

import com.ancientbuilders.AncientBuilders;
import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.data.model.BuilderMemoryRecord;
import com.ancientbuilders.entity.BuilderEntity;
import com.ancientbuilders.quest.QuestEventType;
import com.ancientbuilders.quest.QuestService;
import com.ancientbuilders.society.LivingSocietyData;
import com.ancientbuilders.society.BuilderRescuePolicy;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.Comparator;

/** Rare relationship-gated rescue/refusal events; they only prevent a lethal player hit. */
@EventBusSubscriber(modid = AncientBuilders.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class BuilderRescueEvents {
    private static final double RESCUE_RADIUS = 8.0D;
    private static final long COOLDOWN_TICKS = 72_000L;

    private BuilderRescueEvents() {}

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.isCreative() || player.isSpectator() || event.getAmount() < player.getHealth()) return;

        long now = player.getServer().getTickCount();
        LivingSocietyData society = LivingSocietyData.get(player.getServer());
        String cooldownKey = player.getUUID().toString();
        long previous = society.get("builder_rescue_cooldown", cooldownKey)
                .map(tag -> tag.getLong("tick")).orElse(Long.MIN_VALUE / 2);
        if (now - previous < COOLDOWN_TICKS) return;

        BuilderWorldData world = BuilderWorldData.get(player.getServer());
        BuilderEntity nearby = player.serverLevel().getEntitiesOfClass(BuilderEntity.class,
                        player.getBoundingBox().inflate(RESCUE_RADIUS))
                .stream().filter(builder -> world.relationship(builder.getUUID(), player.getUUID())
                        .map(relationship -> BuilderRescuePolicy.eligible(builder.isAlive(),
                                builder.isHostileSpecial(), relationship.affinity(), relationship.trust()))
                        .orElse(false))
                .max(Comparator.comparingInt(builder -> world.relationship(builder.getUUID(), player.getUUID())
                        .map(relationship -> relationship.affinity() + relationship.trust() * 2).orElse(Integer.MIN_VALUE)))
                .orElse(null);
        if (nearby == null) return;

        var relationship = world.relationship(nearby.getUUID(), player.getUUID()).orElse(null);
        if (relationship == null) return;
        boolean refuses = relationship.affinity() <= -20 || relationship.relationshipType().contains("rival");
        double chance = BuilderRescuePolicy.chance(relationship.affinity(), relationship.trust(),
                relationship.relationshipType().contains("rival"));
        society.put("builder_rescue_cooldown", cooldownKey, tickRecord(now));

        if (player.getRandom().nextDouble() > chance) {
            if (refuses) {
                world.addMemory(BuilderMemoryRecord.create(nearby.getUUID(), "refused_rescue",
                        "The player nearly fell, and I chose not to intervene.", now, 42));
            }
            return;
        }

        event.setCanceled(true);
        player.heal(1.0F);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1, true, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false, true));
        player.serverLevel().sendParticles(ParticleTypes.END_ROD,
                nearby.getX(), nearby.getY() + 1.0D, nearby.getZ(), 14, 0.45D, 0.55D, 0.45D, 0.015D);
        player.sendSystemMessage(Component.literal(nearby.getProfileLabel() + " intervened before the blow could take your life."));
        world.addMemory(BuilderMemoryRecord.create(nearby.getUUID(), "major_help",
                "I protected the player when they were about to die.", now, 72));
        world.adjustRelationship(nearby.getUUID(), player.getUUID(), 3, 5, "trusted_ally", now);
        QuestService.recordEvent(player, QuestEventType.BUILDER_RESCUE, "*");
        world.appendJournalEntry(com.ancientbuilders.data.model.AdventureJournalEntry.create(
                "society", "builder_rescue", "A nearby Builder intervened during a fatal danger.",
                player.serverLevel().dimension().location().toString(), now));
    }

    private static net.minecraft.nbt.CompoundTag tickRecord(long tick) {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putLong("tick", tick);
        return tag;
    }
}
