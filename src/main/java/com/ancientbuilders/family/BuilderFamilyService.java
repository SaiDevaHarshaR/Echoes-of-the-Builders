package com.ancientbuilders.family;

import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.data.model.BuilderMemoryRecord;
import com.ancientbuilders.entity.BuilderEntity;
import com.ancientbuilders.entity.ModEntityTypes;
import com.ancientbuilders.simulation.BuilderIdentity;
import com.ancientbuilders.simulation.BuilderOccupation;
import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.Set;

/** Persistent family trees with a small, bounded in-world household population. */
public final class BuilderFamilyService {
    private static final String HOUSEHOLD = "family_household";
    private static final String MEMBER = "family_member";
    private static final int MAX_MEMBERS_PER_HOUSEHOLD = 12;
    private static final int MAX_GENERATION = 5;

    private BuilderFamilyService() {}

    /** Called after the entity receives a stable household ID. */
    public static void ensureHousehold(BuilderEntity builder, ServerLevel level) {
        if (builder.isSpecialBuilder() || builder.getHouseholdId() == null) return;
        if (tryMaterializePhysicalMigration(builder, level)) return;
        LivingSocietyData data = LivingSocietyData.get(level.getServer());
        UUID householdId = builder.getHouseholdId();
        String householdKey = householdId.toString();
        CompoundTag household = data.get(HOUSEHOLD, householdKey).orElse(null);
        long day = level.getDayTime() / 24_000L;
        if (household == null) {
            household = new CompoundTag();
            household.putUUID("id", householdId);
            household.putUUID("founder", builder.getUUID());
            household.putString("dimension", level.dimension().location().toString());
            household.putLong("home", builder.getHomePosition().asLong());
            household.putString("founderName", builder.getProfileLabel());
            household.putLong("createdDay", day);
            household.putLong("lastSimulatedDay", day);
            int roll = Math.floorMod(householdId.hashCode() ^ (int) level.getSeed(), 100);
            household.putBoolean("hasFamily", roll < 58);
            household.putBoolean("initialized", true);
            data.put(HOUSEHOLD, householdKey, household);
        }

        // Catch up any days simulated while this entity's chunk was unloaded.
        CompoundTag priorMember = data.get(MEMBER, builder.getUUID().toString()).orElse(null);
        if (priorMember != null) {
            int ledgerAge = Math.max(builder.getAgeDays(), priorMember.getInt("ageDays"));
            int ledgerLife = Math.max(builder.getLifespanDays(), priorMember.getInt("lifespanDays"));
            String role = priorMember.contains("role") ? priorMember.getString("role") : builder.getFamilyRole();
            int generation = Math.max(builder.getFamilyGeneration(), priorMember.getInt("generation"));
            builder.initializeFamilyMember(householdId, builder.getHomePosition(), builder.getOccupation(),
                    role, generation, ledgerAge, ledgerLife);
            if (!priorMember.getBoolean("alive") || ledgerAge >= ledgerLife) {
                builder.hurt(builder.damageSources().generic(), Math.max(1.0F, builder.getMaxHealth() + 1.0F));
            }
        }
        registerMember(data, builder, householdId, builder.getFamilyRole(),
                builder.getFamilyGeneration(), day, level);
        if (!household.getBoolean("hasFamily")) return;

        UUID partnerId = stableId(householdId, "partner");
        UUID childId = stableId(householdId, "child");
        household.putUUID("partner", partnerId);
        household.putUUID("child", childId);
        data.put(HOUSEHOLD, householdKey, household);

        int partnerAge = 90 + Math.floorMod(partnerId.hashCode(), 150);
        int partnerLife = Math.max(300, partnerAge + 120 + Math.floorMod(partnerId.hashCode() >>> 3, 140));
        ensureRelative(data, level, builder, householdId, partnerId, "partner", 1,
                partnerAge, partnerLife, 3, 2);
        if (Math.floorMod(childId.hashCode(), 100) < 78) {
            int childAge = 8 + Math.floorMod(childId.hashCode(), 52);
            ensureRelative(data, level, builder, householdId, childId, "child", 1,
                    childAge, 280 + Math.floorMod(childId.hashCode() >>> 2, 120), -3, 2);
        }
        materializePending(level, builder, data, householdId, day);
    }


    /**
     * A completed off-screen journey is materialized only when the original entity chunk is
     * naturally loaded and the destination spawn chunk is already loaded. This avoids forcing
     * chunk generation and prevents duplicate entities: the UUID is transferred with the entity.
     */
    private static boolean tryMaterializePhysicalMigration(BuilderEntity builder, ServerLevel source) {
        LivingSocietyData data = LivingSocietyData.get(source.getServer());
        String memberKey = builder.getUUID().toString();
        CompoundTag member = data.get(MEMBER, memberKey).orElse(null);
        if (member == null) return false;
        if (member.getBoolean("migrationInProgress")) return true;
        if (!member.contains("migrationDestination")) return false;

        String destinationId = member.getString("migrationDestination");
        if (destinationId.isBlank()) return false;
        if (destinationId.equals(source.dimension().location().toString())) {
            member.remove("migrationDestination");
            member.remove("migrationHome");
            member.putBoolean("physicalMigrationPending", false);
            member.putString("dimension", destinationId);
            data.put(MEMBER, memberKey, member);
            return false;
        }

        ServerLevel destination;
        try {
            ResourceLocation location = ResourceLocation.parse(destinationId);
            ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, location);
            destination = source.getServer().getLevel(key);
        } catch (RuntimeException malformed) {
            member.remove("migrationDestination");
            member.remove("migrationHome");
            member.putBoolean("physicalMigrationPending", false);
            data.put(MEMBER, memberKey, member);
            return false;
        }
        if (destination == null) return false;

        BlockPos requested = member.contains("migrationHome")
                ? BlockPos.of(member.getLong("migrationHome")) : destination.getSharedSpawnPos();
        if (!destination.hasChunkAt(requested)) return false;
        BlockPos safe = findSafeMigrationPosition(destination, requested, builder.getUUID());
        if (safe == null) return false;

        member.putBoolean("migrationInProgress", true);
        data.put(MEMBER, memberKey, member);
        boolean transferred = builder.teleportTo(destination, safe.getX() + 0.5D, safe.getY(),
                safe.getZ() + 0.5D, Set.of(), builder.getYRot(), builder.getXRot());
        if (!transferred) {
            member.putBoolean("migrationInProgress", false);
            data.put(MEMBER, memberKey, member);
            return false;
        }

        builder.setHomePosition(requested);
        member.putString("dimension", destination.dimension().location().toString());
        member.putLong("home", requested.asLong());
        member.putBoolean("physicalMigrationPending", false);
        member.putBoolean("migrationInProgress", false);
        member.putBoolean("materialized", true);
        member.remove("migrationDestination");
        member.remove("migrationHome");
        member.putLong("lastSeenDay", destination.getDayTime() / 24_000L);
        member.putLong("lastSimulatedDay", destination.getDayTime() / 24_000L);
        data.put(MEMBER, memberKey, member);

        UUID householdId = builder.getHouseholdId();
        if (householdId != null) {
            String householdKey = householdId.toString();
            CompoundTag household = data.get(HOUSEHOLD, householdKey).orElseGet(CompoundTag::new);
            household.putString("dimension", destination.dimension().location().toString());
            household.putLong("home", requested.asLong());
            household.putBoolean("physicalMigrationStarted", true);
            household.putLong("physicalMigrationDay", destination.getDayTime() / 24_000L);
            data.put(HOUSEHOLD, householdKey, household);
        }
        return true;
    }

    private static BlockPos findSafeMigrationPosition(ServerLevel level, BlockPos requested, UUID memberId) {
        int seed = memberId.hashCode();
        int start = Math.floorMod(seed, 8);
        for (int attempt = 0; attempt < 24; attempt++) {
            int ring = attempt / 8 + 1;
            int angle = (start + attempt) & 7;
            int dx = switch (angle) { case 0, 1, 7 -> ring; case 3, 4, 5 -> -ring; default -> 0; };
            int dz = switch (angle) { case 1, 2, 3 -> ring; case 5, 6, 7 -> -ring; default -> 0; };
            BlockPos candidate = requested.offset(dx, 0, dz);
            if (!level.hasChunkAt(candidate)) continue;
            BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, candidate);
            if (!level.getBlockState(ground.below()).isSolid()) continue;
            if (!level.getBlockState(ground).getCollisionShape(level, ground).isEmpty()) continue;
            if (!level.getBlockState(ground.above()).getCollisionShape(level, ground.above()).isEmpty()) continue;
            return ground;
        }
        if (!level.hasChunkAt(requested)) return null;
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, requested);
        return level.getBlockState(ground.below()).isSolid()
                && level.getBlockState(ground).getCollisionShape(level, ground).isEmpty()
                && level.getBlockState(ground.above()).getCollisionShape(level, ground.above()).isEmpty()
                ? ground : null;
    }

    private static void registerMember(LivingSocietyData data, BuilderEntity builder, UUID household,
                                       String role, int generation, long day, ServerLevel level) {
        CompoundTag record = data.get(MEMBER, builder.getUUID().toString()).orElseGet(CompoundTag::new);
        record.putUUID("id", builder.getUUID());
        record.putUUID("household", household);
        record.putString("name", builder.getProfileLabel());
        record.putString("role", role);
        record.putString("occupation", builder.getOccupation().displayName());
        record.putInt("generation", generation);
        record.putInt("ageDays", builder.getAgeDays());
        record.putInt("lifespanDays", builder.getLifespanDays());
        record.putBoolean("alive", builder.isAlive());
        record.putBoolean("materialized", true);
        record.putLong("lastSimulatedDay", day);
        record.putLong("lastSeenDay", day);
        record.putString("dimension", level.dimension().location().toString());
        record.putLong("home", builder.getHomePosition().asLong());
        data.put(MEMBER, builder.getUUID().toString(), record);
    }

    private static boolean ensureRelative(LivingSocietyData data, ServerLevel level, BuilderEntity founder,
                                         UUID household, UUID memberId, String role, int generation,
                                         int ageDays, int lifespanDays, int dx, int dz) {
        CompoundTag record = data.get(MEMBER, memberId.toString()).orElseGet(CompoundTag::new);
        String name = record.contains("name") ? record.getString("name") : BuilderIdentity.generatedName(memberId);
        record.putUUID("id", memberId);
        record.putUUID("household", household);
        record.putString("name", name);
        record.putString("role", role);
        record.putString("occupation", BuilderOccupation.generatedFor(memberId,
                com.ancientbuilders.simulation.BuilderPersonality.generatedFor(memberId)).displayName());
        record.putInt("generation", generation);
        record.putInt("ageDays", record.contains("ageDays") ? record.getInt("ageDays") : ageDays);
        record.putInt("lifespanDays", record.contains("lifespanDays") ? record.getInt("lifespanDays") : lifespanDays);
        record.putBoolean("alive", record.contains("alive") ? record.getBoolean("alive") : true);
        record.putString("dimension", level.dimension().location().toString());
        record.putLong("home", founder.getHomePosition().asLong());
        data.put(MEMBER, memberId.toString(), record);
        if (record.getBoolean("materialized")) return true;
        if (!record.getBoolean("alive")) return false;
        if (!level.hasChunkAt(founder.getHomePosition())) return false;

        BlockPos requested = founder.getHomePosition().offset(dx, 0, dz);
        if (!level.hasChunkAt(requested)) return false;
        BlockPos spawn = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, requested);
        if (!level.getBlockState(spawn.below()).isSolid()
                || !level.getBlockState(spawn).getCollisionShape(level, spawn).isEmpty()
                || !level.getBlockState(spawn.above()).getCollisionShape(level, spawn.above()).isEmpty()) return false;
        if (level.getEntity(memberId) != null) {
            record.putBoolean("materialized", true);
            data.put(MEMBER, memberId.toString(), record);
            return true;
        }

        BuilderEntity relative = ModEntityTypes.BUILDER.get().create(level);
        if (relative == null) return false;
        relative.setUUID(memberId);
        relative.setProfileLabel(name);
        relative.initializeFamilyMember(household, founder.getHomePosition(),
                BuilderOccupation.generatedFor(memberId, relative.getPersonality()), role, generation,
                record.getInt("ageDays"), record.getInt("lifespanDays"));
        relative.moveTo(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D,
                Math.floorMod(memberId.hashCode(), 360), 0.0F);
        // Mark before addFreshEntity: EntityJoinLevelEvent is synchronous and re-enters this service.
        record.putBoolean("materialized", true);
        data.put(MEMBER, memberId.toString(), record);
        if (level.addFreshEntity(relative)) {
            record.putLong("lastSimulatedDay", level.getDayTime() / 24_000L);
            record.putLong("lastSeenDay", level.getDayTime() / 24_000L);
            data.put(MEMBER, memberId.toString(), record);
            BuilderWorldData worldData = BuilderWorldData.get(level.getServer());
            worldData.addMemory(BuilderMemoryRecord.create(founder.getUUID(), "family_life",
                    "A member of my household is living nearby: " + name + ".", level.getServer().getTickCount(), 24));
            return true;
        } else {
            record.putBoolean("materialized", false);
            data.put(MEMBER, memberId.toString(), record);
            return false;
        }
    }

    private static void materializePending(ServerLevel level, BuilderEntity founder,
                                          LivingSocietyData data, UUID household, long day) {
        List<CompoundTag> members = data.list(MEMBER).stream()
                .filter(tag -> tag.hasUUID("household") && household.equals(tag.getUUID("household")))
                .sorted(Comparator.comparingInt(tag -> tag.getInt("generation")))
                .toList();
        int spawned = (int) members.stream().filter(tag -> tag.getBoolean("materialized")).count();
        if (spawned >= MAX_MEMBERS_PER_HOUSEHOLD) return;
        for (CompoundTag member : members) {
            if (spawned >= MAX_MEMBERS_PER_HOUSEHOLD) break;
            if (member.getBoolean("materialized") || !member.getBoolean("alive")) continue;
            String dimension = member.getString("dimension");
            if (!dimension.equals(level.dimension().location().toString())) continue;
            UUID id = member.getUUID("id");
            int n = Math.floorMod(id.hashCode(), 4);
            if (ensureRelative(data, level, founder, household, id, member.getString("role"),
                    member.getInt("generation"), member.getInt("ageDays"), member.getInt("lifespanDays"),
                    n < 2 ? -4 : 4, n % 2 == 0 ? 4 : -4)) {
                spawned++;
            }
        }
    }

    /** Synchronizes loaded relatives; all other family members advance through the off-screen ledger. */
    public static void tickBuilder(BuilderEntity builder) {
        if (!(builder.level() instanceof ServerLevel level) || builder.isSpecialBuilder()
                || builder.getHouseholdId() == null) return;
        if (Math.floorMod(builder.tickCount, 1_200) != Math.floorMod(builder.getUUID().hashCode(), 1_200)) return;
        LivingSocietyData data = LivingSocietyData.get(level.getServer());
        long day = level.getDayTime() / 24_000L;
        CompoundTag member = data.get(MEMBER, builder.getUUID().toString()).orElseGet(CompoundTag::new);
        if (member.contains("alive") && !member.getBoolean("alive")) {
            builder.hurt(builder.damageSources().generic(), Math.max(1.0F, builder.getMaxHealth() + 1.0F));
            return;
        }
        if (member.contains("ageDays") && member.getInt("ageDays") > builder.getAgeDays()) {
            builder.initializeFamilyMember(builder.getHouseholdId(), builder.getHomePosition(), builder.getOccupation(),
                    member.getString("role"), member.getInt("generation"), member.getInt("ageDays"),
                    Math.max(builder.getLifespanDays(), member.getInt("lifespanDays")));
        }
        member.putUUID("id", builder.getUUID());
        member.putUUID("household", builder.getHouseholdId());
        member.putString("name", builder.getProfileLabel());
        member.putString("role", builder.getFamilyRole());
        member.putInt("generation", builder.getFamilyGeneration());
        member.putInt("ageDays", builder.getAgeDays());
        member.putInt("lifespanDays", builder.getLifespanDays());
        member.putBoolean("alive", builder.isAlive());
        member.putBoolean("materialized", true);
        member.putLong("lastSimulatedDay", day);
        member.putLong("lastSeenDay", day);
        member.putString("dimension", level.dimension().location().toString());
        member.putLong("home", builder.getHomePosition().asLong());
        data.put(MEMBER, builder.getUUID().toString(), member);
        materializePending(level, builder, data, builder.getHouseholdId(), day);
    }

    /** Daily simulation for relatives and residents whose entity chunks are not loaded. */
    public static void simulateOffscreen(MinecraftServer server) {
        long day = server.overworld().getDayTime() / 24_000L;
        LivingSocietyData data = LivingSocietyData.get(server);
        if (data.hasRecent("family_world_clock", "global", day * 24_000L, 1L)) return;
        CompoundTag clock = new CompoundTag();
        clock.putLong("day", day);
        clock.putLong("tick", day * 24_000L);
        data.put("family_world_clock", "global", clock);

        List<CompoundTag> members = data.list(MEMBER);
        java.util.Map<UUID, Integer> householdCounts = new java.util.HashMap<>();
        for (CompoundTag member : members) {
            if (member.hasUUID("household")) householdCounts.merge(member.getUUID("household"), 1, Integer::sum);
        }
        java.util.Map<UUID, List<CompoundTag>> membersByHousehold = new java.util.HashMap<>();
        for (CompoundTag member : members) {
            if (member.hasUUID("household")) {
                membersByHousehold.computeIfAbsent(member.getUUID("household"), ignored -> new java.util.ArrayList<>())
                        .add(member);
            }
        }
        for (CompoundTag member : members) {
            long previous = member.getLong("lastSimulatedDay");
            if (day <= previous) continue;
            UUID memberId = member.getUUID("id");
            // Loaded Builders advance through their own entity tick; only unloaded members use this ledger.
            if (isEntityLoaded(server, memberId)) continue;
            long elapsed = Math.min(365L, day - previous);
            if (member.getBoolean("alive")) {
                int age = Math.min(10_000, member.getInt("ageDays") + (int) elapsed);
                member.putInt("ageDays", age);
                long seed = member.getUUID("id").getMostSignificantBits()
                        ^ member.getUUID("id").getLeastSignificantBits() ^ day * 0x9E3779B97F4A7C15L;
                java.util.Random random = new java.util.Random(seed);
                int nourishment = Math.max(0, Math.min(100, member.contains("nourishment")
                        ? member.getInt("nourishment") - random.nextInt(4) : 65));
                int energy = Math.max(0, Math.min(100, member.contains("energy")
                        ? member.getInt("energy") + random.nextInt(17) - 6 : 70));
                if (nourishment < 24) energy = Math.max(0, energy - 8);
                member.putInt("nourishment", nourishment);
                member.putInt("energy", energy);
                String occupation = member.getString("occupation");
                String activity = nourishment < 18 ? "seeking_food"
                        : energy < 20 ? "resting"
                        : switch (Math.floorMod((int) (seed >>> 8), 4)) {
                            case 0 -> "working";
                            case 1 -> "studying";
                            case 2 -> "socializing";
                            default -> occupation.isBlank() ? "travelling" : "practising_" + occupation;
                        };
                member.putString("activity", activity);
                member.putLong("lastOffscreenUpdateDay", day);
                if (age >= member.getInt("lifespanDays")) {
                    member.putBoolean("alive", false);
                    member.putLong("diedDay", day);
                    String id = member.getUUID("id").toString();
                    data.put("family_memorial", id, member.copy());
                    BuilderWorldData.get(server).markBuilderDead(member.getUUID("id"), day * 24_000L);
                    List<CompoundTag> householdMembers = member.hasUUID("household")
                            ? membersByHousehold.getOrDefault(member.getUUID("household"), List.of()) : List.of();
                    for (CompoundTag relative : householdMembers) {
                        if (!relative.getBoolean("alive") || relative.getUUID("id").equals(member.getUUID("id"))) continue;
                        BuilderWorldData.get(server).addMemory(BuilderMemoryRecord.create(relative.getUUID("id"),
                                "family_loss", member.getString("name") + " has died while I was away. I will remember them.",
                                day * 24_000L, 70));
                    }
                }
                createNextGeneration(data, member, day, householdCounts);
            }
            member.putLong("lastSimulatedDay", day);
            data.put(MEMBER, member.getUUID("id").toString(), member);
        }
        simulateHouseholdLifeEvents(server, data, day, membersByHousehold);
    }

    /**
     * Advances a small, deterministic family history for unloaded households. Events are
     * deliberately record-based: they enrich memories and bonds without pretending that
     * unloaded NPCs physically moved, built blocks or performed combat.
     */
    private static void simulateHouseholdLifeEvents(MinecraftServer server, LivingSocietyData data, long day,
                                                     java.util.Map<UUID, List<CompoundTag>> membersByHousehold) {
        BuilderWorldData world = BuilderWorldData.get(server);
        for (var entry : membersByHousehold.entrySet()) {
            UUID householdId = entry.getKey();
            String householdKey = householdId.toString();
            CompoundTag household = data.get(HOUSEHOLD, householdKey).orElse(null);
            if (household == null) continue;
            long lastCheck = household.getLong("lastLifeEventCheckDay");
            if (!HouseholdLifeEventPlanner.isCheckDue(day, lastCheck)) continue;
            household.putLong("lastLifeEventCheckDay", day);

            List<CompoundTag> living = entry.getValue().stream().filter(member -> member.getBoolean("alive"))
                    .sorted(java.util.Comparator.comparingInt((CompoundTag member) -> member.getInt("ageDays")).reversed()).toList();
            long deceasedCount = entry.getValue().stream().filter(member -> !member.getBoolean("alive")).count();
            if (living.isEmpty()) {
                data.put(HOUSEHOLD, householdKey, household);
                continue;
            }
            boolean hasYoungMember = living.stream().anyMatch(member -> {
                String role = member.getString("role");
                return "child".equals(role) || "descendant".equals(role)
                        || member.getInt("ageDays") < 80;
            });
            var planned = HouseholdLifeEventPlanner.plan(server.overworld().getSeed(), householdId, day,
                    living.size(), (int) Math.min(Integer.MAX_VALUE, deceasedCount), hasYoungMember);
            if (planned.isEmpty()) {
                data.put(HOUSEHOLD, householdKey, household);
                continue;
            }
            HouseholdLifeEventPlanner.Event storyEvent = planned.get();
            String kind = storyEvent.kind();
            String summary = storyEvent.summary();

            CompoundTag event = new CompoundTag();
            event.putLong("day", day);
            event.putString("kind", kind);
            event.putString("summary", summary);
            event.putInt("participants", Math.min(4, living.size()));
            net.minecraft.nbt.ListTag history = household.getList("lifeEvents", net.minecraft.nbt.Tag.TAG_COMPOUND);
            while (history.size() >= 12) history.remove(0);
            history.add(event);
            household.put("lifeEvents", history);
            household.putLong("lastLifeEventDay", day);
            household.putString("lastLifeEventKind", kind);
            household.putString("lastLifeEvent", summary);
            household.putInt("lifeEventCount", Math.min(100_000, household.getInt("lifeEventCount") + 1));
            data.put(HOUSEHOLD, householdKey, household);

            long eventTick = day * 24_000L;
            int memoryCount = Math.min(4, living.size());
            for (int index = 0; index < memoryCount; index++) {
                CompoundTag member = living.get(index);
                if (!member.hasUUID("id")) continue;
                UUID memberId = member.getUUID("id");
                world.addMemory(BuilderMemoryRecord.create(memberId, "family_event", summary,
                        eventTick, storyEvent.memorySignificance()));
                member.putString("lastFamilyEvent", kind);
                member.putLong("lastFamilyEventDay", day);
                data.put(MEMBER, memberId.toString(), member);
            }

            if (living.size() >= 2) {
                UUID first = living.get(0).getUUID("id");
                UUID second = living.get(living.size() - 1).getUUID("id");
                if (!first.equals(second)) {
                    world.adjustRelationship(first, second, storyEvent.affinityDelta(),
                            storyEvent.trustDelta(), "family", eventTick);
                }
            }
        }
    }

    private static boolean isEntityLoaded(MinecraftServer server, UUID id) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) != null) return true;
        }
        return false;
    }

    private static void createNextGeneration(LivingSocietyData data, CompoundTag parent, long day,
                                             java.util.Map<UUID, Integer> householdCounts) {
        if (!parent.getBoolean("alive")) return;
        String role = parent.getString("role");
        if (!("child".equals(role) || "descendant".equals(role))
                || parent.getInt("generation") >= MAX_GENERATION
                || parent.getInt("ageDays") < 150 || parent.getBoolean("offspringCreated")) return;
        UUID parentId = parent.getUUID("id");
        UUID householdId = parent.getUUID("household");
        int householdSize = householdCounts.getOrDefault(householdId, 0);
        if (householdSize >= MAX_MEMBERS_PER_HOUSEHOLD || Math.floorMod(parentId.hashCode(), 100) >= 48) {
            parent.putBoolean("offspringCreated", true);
            return;
        }
        UUID childId = stableId(parentId, "descendant");
        if (data.count(MEMBER) < 20_000 && data.get(MEMBER, childId.toString()).isEmpty()) {
            CompoundTag descendant = new CompoundTag();
            descendant.putUUID("id", childId);
            descendant.putUUID("household", parent.getUUID("household"));
            descendant.putUUID("parent", parentId);
            descendant.putString("name", BuilderIdentity.generatedName(childId));
            descendant.putString("role", "descendant");
            descendant.putInt("generation", parent.getInt("generation") + 1);
            descendant.putInt("ageDays", 0);
            descendant.putInt("lifespanDays", 220 + Math.floorMod(childId.hashCode(), 160));
            descendant.putBoolean("alive", true);
            descendant.putBoolean("materialized", false);
            descendant.putString("dimension", parent.getString("dimension"));
            descendant.putLong("home", parent.getLong("home"));
            descendant.putLong("lastSimulatedDay", day);
            descendant.putLong("lastSeenDay", day);
            data.put(MEMBER, childId.toString(), descendant);
            householdCounts.merge(householdId, 1, Integer::sum);
            parent.putBoolean("offspringCreated", true);
            data.put("family_birth", childId.toString(), descendant.copy());
        }
    }

    public static void recordDeath(BuilderEntity builder) {
        if (!(builder.level() instanceof ServerLevel level)) return;
        LivingSocietyData data = LivingSocietyData.get(level.getServer());
        CompoundTag member = data.get(MEMBER, builder.getUUID().toString()).orElse(null);
        if (member == null) return;
        member.putBoolean("alive", false);
        member.putLong("diedDay", level.getDayTime() / 24_000L);
        data.put(MEMBER, builder.getUUID().toString(), member);
        data.put("family_memorial", builder.getUUID().toString(), member.copy());
        BuilderWorldData worldData = BuilderWorldData.get(level.getServer());
        UUID householdId = builder.getHouseholdId();
        if (householdId == null) return;
        for (CompoundTag relative : data.list(MEMBER)) {
            if (!relative.hasUUID("household") || !householdId.equals(relative.getUUID("household"))
                    || !relative.getBoolean("alive") || relative.getUUID("id").equals(builder.getUUID())) continue;
            try {
                UUID relativeId = relative.getUUID("id");
                worldData.addMemory(BuilderMemoryRecord.create(relativeId, "family_loss",
                        builder.getProfileLabel() + " has died. I will remember them.",
                        level.getServer().getTickCount(), 70));
            } catch (RuntimeException ignored) { }
        }
    }

    public static int showNearbyFamily(ServerPlayer player) {
        BuilderEntity builder = player.serverLevel().getEntitiesOfClass(BuilderEntity.class,
                        player.getBoundingBox().inflate(24.0D), candidate -> candidate.isAlive() && !candidate.isSpecialBuilder())
                .stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        if (builder == null || builder.getHouseholdId() == null) {
            player.sendSystemMessage(Component.literal("No Builder household is close enough to identify."));
            return 0;
        }
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        player.sendSystemMessage(Component.literal("Household of " + builder.getProfileLabel() + ":"));
        List<CompoundTag> relatives = data.list(MEMBER).stream()
                .filter(tag -> tag.hasUUID("household") && builder.getHouseholdId().equals(tag.getUUID("household")))
                .sorted(Comparator.comparingInt(tag -> tag.getInt("generation")))
                .toList();
        for (CompoundTag relative : relatives) {
            String state = relative.getBoolean("alive") ? "living" : "deceased";
            player.sendSystemMessage(Component.literal("- " + relative.getString("name") + " — "
                    + relative.getString("role") + ", generation " + relative.getInt("generation")
                    + ", age " + relative.getInt("ageDays") + " days (" + state + ")"));
        }
        if (relatives.isEmpty()) player.sendSystemMessage(Component.literal("No family records have been established yet."));
        return relatives.size();
    }

    public static String dialogueSummary(BuilderEntity builder) {
        if (!(builder.level() instanceof ServerLevel level) || builder.getHouseholdId() == null) return "no known family";
        LivingSocietyData data = LivingSocietyData.get(level.getServer());
        List<CompoundTag> family = data.list(MEMBER).stream()
                .filter(tag -> tag.hasUUID("household") && builder.getHouseholdId().equals(tag.getUUID("household")))
                .toList();
        long living = family.stream().filter(tag -> tag.getBoolean("alive")).count();
        long dead = family.size() - living;
        CompoundTag self = data.get(MEMBER, builder.getUUID().toString()).orElseGet(CompoundTag::new);
        CompoundTag household = data.get(HOUSEHOLD, builder.getHouseholdId().toString()).orElseGet(CompoundTag::new);
        String recentEvent = household.getString("lastLifeEvent");
        return "household members=" + family.size() + ", living=" + living + ", remembered deceased=" + dead
                + ", this Builder's role=" + builder.getFamilyRole() + ", current independent activity="
                + self.getString("activity") + (recentEvent.isBlank() ? "" : ", recent household event=" + recentEvent);
    }

    private static UUID stableId(UUID parent, String role) {
        return UUID.nameUUIDFromBytes((parent + "|" + role).getBytes(StandardCharsets.UTF_8));
    }
}
