package com.ancientbuilders.family;

import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;

import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.HashSet;
import java.util.Set;

/**
 * Persistent travel simulation for unloaded households. It advances route stages and
 * arrival ledgers without loading chunks or teleporting entities behind the player's back.
 * Arrival writes per-member transfer intent; physical transfer waits for a naturally loaded source
 * entity and an already-loaded destination spawn chunk.
 */
public final class OffscreenMigrationService {
    private static final String MIGRATION = "household_migration";
    private static final List<String> REALMS = List.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end");

    private OffscreenMigrationService() {}

    private static Set<UUID> loadedHouseholds(MinecraftServer server, LivingSocietyData data) {
        Set<UUID> loaded = new HashSet<>();
        for (CompoundTag member : data.list("family_member")) {
            if (!member.hasUUID("household") || !member.hasUUID("id")) continue;
            UUID memberId = member.getUUID("id");
            for (var level : server.getAllLevels()) {
                if (level.getEntity(memberId) != null) {
                    loaded.add(member.getUUID("household"));
                    break;
                }
            }
        }
        return loaded;
    }

    public static int showStatus(net.minecraft.server.level.ServerPlayer player) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        List<CompoundTag> routes = data.list(MIGRATION).stream()
                .filter(tag -> tag.getBoolean("travelling") || tag.getBoolean("arrived"))
                .limit(8).toList();
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal("--- Household Travel Records ---"));
        if (routes.isEmpty()) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("No long-distance household journeys are currently recorded."));
            return 0;
        }
        for (CompoundTag route : routes) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    route.getString("source") + " → " + route.getString("destination") + " · "
                            + route.getString("stage") + " · " + route.getInt("progress") + "%"));
        }
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Unloaded members keep their records; they transfer only when their source chunk naturally loads."));
        return routes.size();
    }

    public static void simulate(MinecraftServer server) {
        LivingSocietyData data = LivingSocietyData.get(server);
        long day = server.overworld().getDayTime() / 24_000L;
        CompoundTag clock = data.get("migration_clock", "global").orElseGet(CompoundTag::new);
        if (day <= clock.getLong("day")) return;
        List<CompoundTag> households = data.list("family_household");
        Set<UUID> loadedHouseholds = loadedHouseholds(server, data);
        for (CompoundTag household : households) {
            if (!household.hasUUID("id")) continue;
            UUID id = household.getUUID("id");
            String key = id.toString();
            CompoundTag route = data.get(MIGRATION, key).orElseGet(CompoundTag::new);
            if (loadedHouseholds.contains(id)) continue;
            if (!route.getBoolean("travelling") && !route.getBoolean("arrived")) {
                long last = household.getLong("lastMigrationCheckDay");
                if (day - last < 30) continue;
                household.putLong("lastMigrationCheckDay", day);
                Random random = new Random(server.overworld().getSeed() ^ id.getMostSignificantBits()
                        ^ id.getLeastSignificantBits() ^ day * 0xD6E8FEB86659FD93L);
                if (random.nextInt(1000) >= 7) {
                    data.put("family_household", key, household);
                    continue;
                }
                String source = household.getString("dimension");
                int current = REALMS.indexOf(source);
                if (current < 0) current = 0;
                int destinationIndex = (current + 1 + random.nextInt(REALMS.size() - 1)) % REALMS.size();
                route.putBoolean("travelling", true);
                route.putBoolean("arrived", false);
                route.putString("source", source);
                route.putString("destination", REALMS.get(destinationIndex));
                route.putLong("departDay", day);
                route.putInt("journeyDays", 12 + random.nextInt(25));
                route.putString("stage", "on_the_road");
                data.put(MIGRATION, key, route);
            } else if (route.getBoolean("travelling")) {
                long elapsed = day - route.getLong("departDay");
                long duration = Math.max(1, route.getInt("journeyDays"));
                route.putInt("progress", (int) Math.min(100, elapsed * 100 / duration));
                route.putString("stage", elapsed < duration / 3 ? "departed"
                        : elapsed < duration * 2 / 3 ? "crossing_realms" : "approaching_destination");
                if (elapsed >= duration) {
                    String destination = route.getString("destination");
                    // Store a destination intent on every household member. The physical transfer is
                    // deferred until that entity's original chunk loads naturally; no chunk is forced.
                    net.minecraft.resources.ResourceLocation destinationLocation =
                            net.minecraft.resources.ResourceLocation.parse(destination);
                    net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimensionKey =
                            net.minecraft.resources.ResourceKey.create(
                                    net.minecraft.core.registries.Registries.DIMENSION, destinationLocation);
                    net.minecraft.server.level.ServerLevel destinationLevel = server.getLevel(dimensionKey);
                    long destinationHome = destinationLevel == null ? 0L
                            : destinationLevel.getSharedSpawnPos().asLong();
                    for (CompoundTag member : data.list("family_member")) {
                        if (!member.hasUUID("household") || !member.hasUUID("id")
                                || !id.equals(member.getUUID("household")) || !member.getBoolean("alive")) continue;
                        member.putString("migrationDestination", destination);
                        member.putLong("migrationHome", destinationHome);
                        member.putBoolean("physicalMigrationPending", true);
                        data.put("family_member", member.getUUID("id").toString(), member);
                    }
                    household.putString("migrationDestination", destination);
                    household.putLong("migrationHome", destinationHome);
                    household.putLong("lastMigrationDay", day);
                    household.putInt("migrationCount", household.getInt("migrationCount") + 1);
                    household.putString("lastMigrationNote", "A household has completed a long-distance journey.");
                    data.put("family_household", key, household);
                    route.putBoolean("travelling", false);
                    route.putBoolean("arrived", true);
                    route.putInt("progress", 100);
                    route.putString("stage", "arrived_pending_physical_transfer");
                    route.putLong("arrivalDay", day);
                    data.put(MIGRATION, key, route);
                } else {
                    data.put(MIGRATION, key, route);
                }
            } else if (route.getBoolean("arrived") && day - route.getLong("arrivalDay") >= 45) {
                route.putBoolean("arrived", false);
                route.putInt("progress", 0);
                route.putString("stage", "settled");
                data.put(MIGRATION, key, route);
            }
            data.put("family_household", key, household);
        }
        clock.putLong("day", day);
        data.put("migration_clock", "global", clock);
    }
}
