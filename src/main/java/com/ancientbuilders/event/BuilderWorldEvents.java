package com.ancientbuilders.event;

import com.ancientbuilders.AncientBuilders;
import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.data.model.AdventureJournalEntry;
import com.ancientbuilders.data.model.BuilderProfileRecord;
import com.ancientbuilders.entity.BuilderEntity;
import com.ancientbuilders.simulation.BuilderOccupation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.UUID;

@EventBusSubscriber(modid = AncientBuilders.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class BuilderWorldEvents {
    private BuilderWorldEvents() {}

    @SubscribeEvent
    public static void onBuilderJoinWorld(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof BuilderEntity builder)) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        BuilderWorldData data = BuilderWorldData.get(level.getServer());
        long tick = level.getServer().getTickCount();
        if (builder.isSpecialBuilder()) {
            builder.setCustomNameVisible(true);
            BuilderProfileRecord namedProfile = data.builder(builder.getUUID())
                    .map(existing -> existing.withLocation(level.dimension(), builder.position(), tick))
                    .orElseGet(() -> BuilderProfileRecord.at(builder.getUUID(), builder.getProfileLabel(),
                            level.dimension(), builder.position(), tick));
            data.upsertBuilder(namedProfile);
            return;
        }
        com.ancientbuilders.civilization.CivilizationExpansionService.initializeBuilder(builder);
        if (builder.getHouseholdId() == null) {
            boolean mayJoinHousehold = Math.floorMod(builder.getUUID().hashCode(), 100) < 42;
            java.util.List<BuilderEntity> nearbyBuilders = mayJoinHousehold
                    ? level.getEntitiesOfClass(BuilderEntity.class,
                    builder.getBoundingBox().inflate(32.0D), candidate -> candidate != builder
                            && candidate.isAlive() && candidate.getHouseholdId() != null)
                    : java.util.List.of();
            java.util.Map<UUID, Long> householdSizes = nearbyBuilders.stream()
                    .map(BuilderEntity::getHouseholdId)
                    .filter(java.util.Objects::nonNull)
                    .collect(java.util.stream.Collectors.groupingBy(
                            java.util.function.Function.identity(), java.util.stream.Collectors.counting()));
            BuilderEntity neighbour = nearbyBuilders.stream()
                    .filter(candidate -> householdSizes.getOrDefault(candidate.getHouseholdId(), 0L) < 5L)
                    .min(java.util.Comparator.comparingDouble(builder::distanceToSqr))
                    .orElse(null);
            UUID household = neighbour == null ? UUID.nameUUIDFromBytes(
                    (level.getServer().overworld().getSeed() + ":" + builder.getUUID()).getBytes(java.nio.charset.StandardCharsets.UTF_8))
                    : neighbour.getHouseholdId();
            BlockPos home = neighbour == null ? builder.blockPosition() : neighbour.getHomePosition();
            builder.initializeSociety(household, home,
                    BuilderOccupation.generatedFor(builder.getUUID(), builder.getPersonality()));
        }
        com.ancientbuilders.family.BuilderFamilyService.ensureHousehold(builder, level);
        BuilderProfileRecord profile = data.builder(builder.getUUID())
                .map(existing -> existing.withLocation(level.dimension(), builder.position(), tick))
                .orElseGet(() -> BuilderProfileRecord.at(builder.getUUID(), builder.getProfileLabel(),
                        level.dimension(), builder.position(), tick));
        data.upsertBuilder(profile);
    }

    @SubscribeEvent
    public static void onBuilderTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            com.ancientbuilders.society.LivingSocietyService.tickPlayerObservation(player);
            com.ancientbuilders.civilization.CivilizationExpansionService.tickPlayer(player);
            com.ancientbuilders.story.FinalWarService.tick(player);
            com.ancientbuilders.story.IndraQuestService.tick(player);
            return;
        }
        if (!(event.getEntity() instanceof BuilderEntity builder)) return;
        if (!(builder.level() instanceof ServerLevel level)) return;
        if (builder.isRemoved() || !builder.isAlive()) return;
        // This routine has its own deterministic low-frequency schedule. Run it before
        // the directory throttle so its day-based tasks are not accidentally skipped.
        com.ancientbuilders.civilization.CivilizationExpansionService.tickBuilder(builder);
        boolean lowMemory = com.ancientbuilders.config.AncientBuildersConfig.LOW_MEMORY_PROFILE.get();
        int directoryInterval = com.ancientbuilders.simulation.BuilderSimulationBudget.directoryInterval(lowMemory);
        if (!com.ancientbuilders.simulation.BuilderSimulationBudget.shouldRun(
                builder.getUUID(), builder.tickCount, directoryInterval)) return;

        BuilderWorldData data = BuilderWorldData.get(level.getServer());
        long tick = level.getServer().getTickCount();
        data.builder(builder.getUUID()).ifPresent(existing ->
                data.upsertBuilder(existing.withLocation(level.dimension(), builder.position(), tick)));
    }

    @SubscribeEvent
    public static void onBuilderDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof BuilderEntity builder)) return;
        if (!(builder.level() instanceof ServerLevel level)) return;

        BuilderWorldData data = BuilderWorldData.get(level.getServer());
        long tick = level.getServer().getTickCount();
        data.markBuilderDead(builder.getUUID(), tick);
        com.ancientbuilders.family.BuilderFamilyService.recordDeath(builder);
        data.appendJournalEntry(AdventureJournalEntry.create(
                "builder_life", "builder_death", "A Builder died.",
                level.dimension().location().toString(), tick
        ));
        com.ancientbuilders.story.FinalWarService.onNamedCharacterDeath(builder, level);
    }
}
