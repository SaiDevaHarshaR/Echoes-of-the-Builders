package com.ancientbuilders.civilization;

import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.data.model.AdventureJournalEntry;
import com.ancientbuilders.entity.BuilderEntity;
import com.ancientbuilders.society.LivingSocietyData;
import com.ancientbuilders.society.SocietyKeys;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;

/**
 * Expansion layer for the evolving ancient civilizations. Records are bounded by
 * LivingSocietyData and every world-changing decision is made on the logical server.
 */
public final class CivilizationExpansionService {
    private static final String PLAYER = "civilization_player";
    private static final String RESEARCH = "civilization_research";
    private static final String FACTION = "civilization_faction";
    private static final String FACTION_RELATION = "civilization_relation";
    private static final String BUILDER_PROFILE = "builder_culture";
    private static final String VILLAGER_REACTION = "villager_reaction";
    private static final String PROPERTY = "player_property";
    private static final String WORLD_CLOCK = "civilization_clock";

    private static final String[][] FACTIONS = {
            {"minecraft:overworld", "Verdant Compact", "knowledge", "ancestor_veneration", "seasonal_lantern_observance", "grove_shrines_and_gardens", "rangers_and_ward_stones"},
            {"minecraft:overworld", "Stone Archive", "balance", "memory_keeping", "public_inscription_readings", "underground_libraries", "stone_sentinels_and_traps"},
            {"minecraft:the_nether", "Cinder Concord", "survival", "forge_vows", "ember_offerings", "basalt_forges", "forged_gates_and_guardians"},
            {"minecraft:the_nether", "Basalt Dominion", "honour", "oathfire_tradition", "oath_renewal", "fortified_blackstone_halls", "warriors_and_fortress_defences"},
            {"minecraft:the_end", "Quiet Meridian", "enlightenment", "contemplative_path", "silent_star_observation", "levitating_observatories", "resonance_wards"},
            {"minecraft:the_end", "Shard Enclave", "curiosity", "celestial_recordkeeping", "conjunction_gatherings", "chorus_glass_archives", "scouts_and_phase_barriers"}
    };

    private CivilizationExpansionService() {}

    public static void initializeBuilder(BuilderEntity builder) {
        if (!(builder.level() instanceof ServerLevel level)) return;
        LivingSocietyData data = LivingSocietyData.get(level.getServer());
        String key = builder.getUUID().toString();
        if (data.get(BUILDER_PROFILE, key).isPresent()) return;

        int seed = Math.floorMod(builder.getUUID().hashCode(), 1000);
        String philosophy = switch (seed % 5) {
            case 0 -> "honour";
            case 1 -> "survival";
            case 2 -> "knowledge";
            case 3 -> "balance";
            default -> "enlightenment";
        };
        String ambition = switch ((seed / 5) % 6) {
            case 0 -> "recover_lost_knowledge";
            case 1 -> "protect_a_community";
            case 2 -> "build_a_lasting_work";
            case 3 -> "reconcile_old_rivals";
            case 4 -> "understand_the_dimensions";
            default -> "seek_inner_understanding";
        };
        String identityStyle = switch ((seed / 13) % 3) {
            case 0 -> "public_identity";
            case 1 -> "alternate_identity";
            default -> "concealed_identity";
        };
        String heirloom = switch ((seed / 29) % 5) {
            case 0 -> "engraved_tool";
            case 1 -> "family_letter";
            case 2 -> "old_map";
            case 3 -> "memory_fragment";
            default -> "ceremonial_token";
        };

        CompoundTag profile = new CompoundTag();
        profile.putString("name", builder.getProfileLabel());
        profile.putString("philosophy", philosophy);
        profile.putString("ambition", ambition);
        profile.putString("identityStyle", identityStyle);
        profile.putString("heirloom", heirloom);
        profile.putString("occupation", builder.getOccupation().displayName());
        profile.putLong("created", level.getServer().getTickCount());
        profile.putLong("lastAmbitionDay", level.getDayTime() / 24_000L);
        profile.putInt("ambitionProgress", 0);
        data.put(BUILDER_PROFILE, key, profile);
    }

    public static CompoundTag builderCulture(BuilderEntity builder) {
        if (!(builder.level() instanceof ServerLevel level)) return new CompoundTag();
        initializeBuilder(builder);
        return LivingSocietyData.get(level.getServer()).get(BUILDER_PROFILE, builder.getUUID().toString())
                .orElseGet(CompoundTag::new);
    }

    public static void tickBuilder(BuilderEntity builder) {
        if (!(builder.level() instanceof ServerLevel level) || !builder.isAlive()) return;
        com.ancientbuilders.family.BuilderFamilyService.tickBuilder(builder);
        boolean lowMemory = com.ancientbuilders.config.AncientBuildersConfig.LOW_MEMORY_PROFILE.get();
        int interval = com.ancientbuilders.simulation.BuilderSimulationBudget.societyInterval(lowMemory);
        if (!com.ancientbuilders.simulation.BuilderSimulationBudget.shouldRun(
                builder.getUUID(), builder.tickCount, interval)) return;

        initializeBuilder(builder);
        LivingSocietyData data = LivingSocietyData.get(level.getServer());
        updateAmbition(builder, level, data);
        updateVillagerReactions(builder, level, data);
        reactToPowerfulPlayers(builder, level, data);
        reinforceSettlementDefence(builder, level);
        updateWeatherInfluence(builder, level, data);
    }

    /** Rare Overworld weather shifts are only considered while a player is near the Builder. */
    private static void updateWeatherInfluence(BuilderEntity builder, ServerLevel level, LivingSocietyData data) {
        if (!com.ancientbuilders.config.AncientBuildersConfig.BUILDER_WEATHER_INFLUENCE.get()) return;
        if (!level.dimension().location().toString().equals("minecraft:overworld")) return;
        var nearbyPlayers = level.getEntitiesOfClass(ServerPlayer.class,
                builder.getBoundingBox().inflate(48.0D), ServerPlayer::isAlive);
        if (nearbyPlayers.isEmpty()) return;

        String key = builder.getUUID().toString();
        CompoundTag profile = data.get(BUILDER_PROFILE, key).orElseGet(CompoundTag::new);
        long day = level.getDayTime() / 24_000L;
        if (profile.getLong("lastWeatherInfluenceDay") >= day) return;
        profile.putLong("lastWeatherInfluenceDay", day);
        data.put(BUILDER_PROFILE, key, profile);

        long seed = builder.getUUID().getMostSignificantBits()
                ^ builder.getUUID().getLeastSignificantBits() ^ (day * 0x9E3779B97F4A7C15L);
        Random random = new Random(seed);
        double roll = random.nextDouble();
        String effect = "";
        if (level.isRaining()) {
            if (roll < 0.035D) {
                level.setWeatherParameters(4_000, 0, false, false);
                effect = "The air clears as the nearby Builder's presence settles the weather.";
            }
        } else if (roll < 0.025D) {
            boolean thunder = roll < 0.002D;
            level.setWeatherParameters(0, thunder ? 1_800 : 5_000, true, thunder);
            effect = thunder
                    ? "A distant thunder rolls as an ancient presence stirs the skies."
                    : "Clouds gather above the nearby Builder; a brief, unusual rain begins.";
        }
        if (effect.isBlank()) return;
        for (ServerPlayer player : nearbyPlayers) {
            player.sendSystemMessage(Component.literal(effect));
            level.sendParticles(ParticleTypes.END_ROD, builder.getX(), builder.getY() + 1.2D,
                    builder.getZ(), 5, 0.7D, 0.8D, 0.7D, 0.015D);
            // Weather is a meaningful Builder/world event and should advance related journal quests.
            com.ancientbuilders.quest.QuestService.recordEvent(player,
                    com.ancientbuilders.quest.QuestEventType.WORLD_EVENT, "builder_weather");
        }
        BuilderWorldData.get(level.getServer()).appendJournalEntry(AdventureJournalEntry.create(
                "builder_weather", "weather_influence", "The weather shifted near an Ancient Builder.",
                level.dimension().location().toString(), level.getServer().getTickCount()));
    }

    private static void updateAmbition(BuilderEntity builder, ServerLevel level, LivingSocietyData data) {
        String key = builder.getUUID().toString();
        CompoundTag profile = data.get(BUILDER_PROFILE, key).orElse(new CompoundTag());
        long day = level.getDayTime() / 24_000L;
        long previous = profile.getLong("lastAmbitionDay");
        if (day <= previous) return;
        long days = Math.min(7L, day - previous);
        int progress = Math.min(100, profile.getInt("ambitionProgress") + (int) days);
        profile.putLong("lastAmbitionDay", day);
        profile.putInt("ambitionProgress", progress);
        if (progress >= 20 && !profile.getBoolean("ambitionMilestone")) {
            profile.putBoolean("ambitionMilestone", true);
            BuilderWorldData.get(level.getServer()).appendJournalEntry(AdventureJournalEntry.create(
                    "builder_ambition", profile.getString("ambition"),
                    "An Ancient Builder made progress toward a personal ambition.",
                    level.dimension().location().toString(), level.getServer().getTickCount()));
        }
        data.put(BUILDER_PROFILE, key, profile);
    }

    /** Most villagers react with awe or fear; only a tiny minority have direct knowledge. */
    private static void updateVillagerReactions(BuilderEntity builder, ServerLevel level, LivingSocietyData data) {
        List<Villager> villagers = level.getEntitiesOfClass(Villager.class,
                builder.getBoundingBox().inflate(12.0D), Villager::isAlive);
        for (Villager villager : villagers) {
            String key = villager.getUUID() + "|" + builder.getUUID();
            if (data.get(VILLAGER_REACTION, key).isPresent()) continue;
            long mixed = villager.getUUID().getMostSignificantBits()
                    ^ Long.rotateLeft(builder.getUUID().getLeastSignificantBits(), 17)
                    ^ level.getSeed();
            double roll = new Random(mixed).nextDouble();
            String reaction = roll < 0.018D ? "knows_and_keeps_contact"
                    : roll < 0.455D ? "worships"
                    : roll < 0.835D ? "fears"
                    : "unaware";
            CompoundTag record = new CompoundTag();
            record.putString("reaction", reaction);
            record.putLong("tick", level.getServer().getTickCount());
            data.put(VILLAGER_REACTION, key, record);

            if ("worships".equals(reaction) || "knows_and_keeps_contact".equals(reaction)) {
                villager.getLookControl().setLookAt(builder, 12.0F, 12.0F);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        villager.getX(), villager.getY() + 1.1D, villager.getZ(),
                        2, 0.25D, 0.25D, 0.25D, 0.0D);
            } else if ("fears".equals(reaction)) {
                double dx = villager.getX() - builder.getX();
                double dz = villager.getZ() - builder.getZ();
                double length = Math.max(0.1D, Math.sqrt(dx * dx + dz * dz));
                villager.getNavigation().moveTo(villager.getX() + dx / length * 7.0D,
                        villager.getY(), villager.getZ() + dz / length * 7.0D, 1.05D);
            }
        }
    }

    private static void reactToPowerfulPlayers(BuilderEntity builder, ServerLevel level, LivingSocietyData society) {
        var players = level.getEntitiesOfClass(ServerPlayer.class,
                builder.getBoundingBox().inflate(20.0D), ServerPlayer::isAlive);
        for (ServerPlayer player : players) {
            CompoundTag legacy = society.get(PLAYER, player.getUUID().toString()).orElse(new CompoundTag());
            int influence = legacy.getInt("discoveries") + legacy.getInt("researchTotal") / 2
                    + legacy.getInt("bossResolutions") * 4;
            if (influence < 12) continue;
            String key = builder.getUUID() + "|" + player.getUUID();
            long now = level.getServer().getTickCount();
            if (society.hasRecent("builder_power_reaction", key, now, 24_000L)) continue;
            CompoundTag reaction = new CompoundTag();
            String kind = influence >= 35 && builder.getPersonality().caution() >= 65 ? "cautious_respect"
                    : influence >= 35 ? "challenge" : "respect";
            reaction.putString("reaction", kind);
            reaction.putLong("tick", now);
            society.put("builder_power_reaction", key, reaction);
            String memory = switch (kind) {
                case "cautious_respect" -> "The player's growing influence makes me cautious, but I respect what they have achieved.";
                case "challenge" -> "The player's strength has become difficult to ignore. I may eventually test their resolve.";
                default -> "I have begun to respect the player's discoveries and growing strength.";
            };
            BuilderWorldData worldData = BuilderWorldData.get(level.getServer());
            worldData.addMemory(com.ancientbuilders.data.model.BuilderMemoryRecord.create(
                    builder.getUUID(), "player_power_recognition", memory, now, 34));
            if ("respect".equals(kind)) {
                worldData.adjustRelationship(builder.getUUID(), player.getUUID(), 1, 2,
                        "respected_achievements", now);
            }
        }
    }

    /** Builders already defend their homes; this adds a subtle settlement ward cue. */
    private static void reinforceSettlementDefence(BuilderEntity builder, ServerLevel level) {
        if (builder.isSpecialBuilder()) return;
        BlockPos home = builder.getHomePosition();
        List<Monster> threats = level.getEntitiesOfClass(Monster.class,
                new net.minecraft.world.phys.AABB(home).inflate(10.0D), Mob::isAlive);
        if (threats.isEmpty()) return;
        long guards = level.getEntitiesOfClass(BuilderEntity.class,
                new net.minecraft.world.phys.AABB(home).inflate(18.0D),
                resident -> resident.isAlive() && !resident.isSpecialBuilder()).size();
        if (guards < 3) return;
        level.sendParticles(ParticleTypes.ENCHANT,
                home.getX() + 0.5D, home.getY() + 1.0D, home.getZ() + 0.5D,
                3, 1.2D, 0.6D, 1.2D, 0.05D);
        // Individual Builder AI handles combat. No autonomous block destruction or player-directed damage.
    }

    public static void tickPlayer(ServerPlayer player) {
        if (player.tickCount % 200 != 0) return;
        MinecraftServer server = player.getServer();
        LivingSocietyData data = LivingSocietyData.get(server);
        initializeFactions(server, data);
        updatePlayerTime(player, data);
    }

    /** Global server-tick entry point: civilization progression no longer depends on a nearby player. */
    public static void serverTick(MinecraftServer server) {
        LivingSocietyData data = LivingSocietyData.get(server);
        initializeFactions(server, data);
        advanceCivilizations(server, data);
        CivilizationInfrastructureService.simulate(server, data);
        SettlementStockpileAuditService.simulate(server, data);
        OffscreenAutonomyService.simulate(server);
        CivilizationSupplyChainService.simulate(server, data);
        CivilizationSettlementLogisticsService.simulate(server, data);
    }

    private static void updatePlayerTime(ServerPlayer player, LivingSocietyData data) {
        String key = player.getUUID().toString();
        CompoundTag record = data.get(PLAYER, key).orElseGet(CompoundTag::new);
        long day = player.serverLevel().getDayTime() / 24_000L;
        long lastDay = record.getLong("lastDay");
        if (day > lastDay) {
            record.putInt("daysInWorld", Math.min(100_000, record.getInt("daysInWorld") + (int) Math.min(7L, day - lastDay)));
            record.putLong("lastDay", day);
        }
        record.putString("lastDimension", player.serverLevel().dimension().location().toString());
        record.putLong("lastSeen", player.getServer().getTickCount());
        record.putInt("visits", Math.min(100_000, record.getInt("visits") + 1));
        data.put(PLAYER, key, record);
    }

    public static void ensureInitialized(MinecraftServer server) {
        initializeFactions(server, LivingSocietyData.get(server));
    }

    /** Applies a one-time, persistent civilization consequence from the player's completed campaign. */
    public static void recordCampaignEnding(ServerPlayer player, String ending) {
        if (player == null || ending == null || ending.isBlank()) return;
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String playerKey = player.getUUID().toString();
        CompoundTag legacy = data.get("campaign_legacy", playerKey).orElseGet(CompoundTag::new);
        if (legacy.getInt("campaignVersion") >= 2) return;
        boolean priorArcAlreadyApplied = legacy.getBoolean("recorded");
        CompoundTag campaign = data.get("main_campaign", playerKey).orElseGet(CompoundTag::new);
        legacy.putBoolean("recorded", true);
        legacy.putInt("campaignVersion", 2);
        legacy.putString("ending", ending);
        legacy.putLong("recordedTick", player.getServer().getTickCount());
        legacy.putString("dimension", player.serverLevel().dimension().location().toString());
        legacy.putLong("activePlayTicks", campaign.getLong("playTicks"));
        for (String score : List.of("knowledge", "harmony", "care", "resolve", "exploration", "reflection")) {
            legacy.putInt("score_" + score, campaign.getInt("score_" + score));
        }
        data.put("campaign_legacy", playerKey, legacy);
        // A prior twelve-chapter ending already changed faction state; migrate its record without
        // applying the same civilization consequence a second time.
        if (priorArcAlreadyApplied) return;
        for (String[] definition : FACTIONS) {
            String key = definition[0] + "|" + definition[1];
            CompoundTag faction = data.get(FACTION, key).orElseGet(CompoundTag::new);
            int technology = 0, tension = 0, prosperity = 0, defence = 0, trade = 0;
            if (ending.contains("Discovery")) { technology = 3; trade = 1; }
            else if (ending.contains("Reconciliation")) { tension = -8; prosperity = 3; }
            else if (ending.contains("Guardianship")) { defence = 6; prosperity = 2; }
            else if (ending.contains("Resolve")) { defence = 4; tension = 2; }
            else if (ending.contains("Wayfarer")) { trade = 5; technology = 1; }
            else if (ending.contains("Quiet Understanding")) { tension = -4; technology = 1; }
            else { technology = 1; tension = -2; prosperity = 1; defence = 1; trade = 1; }
            faction.putInt("technology", clamp(faction.getInt("technology") + technology, 1, 100));
            faction.putInt("tension", clamp(faction.getInt("tension") + tension, 0, 100));
            faction.putInt("prosperity", clamp(faction.getInt("prosperity") + prosperity, 0, 100));
            faction.putInt("defence", clamp(faction.getInt("defence") + defence, 0, 100));
            faction.putInt("trade", clamp(faction.getInt("trade") + trade, 0, 100));
            faction.putString("lastPlayerLegacy", ending);
            data.put(FACTION, key, faction);
        }
        data.put("campaign_legacy", playerKey, legacy);
        BuilderWorldData.get(player.getServer()).appendJournalEntry(AdventureJournalEntry.create(
                "campaign_consequence", "legacy_recorded",
                "The player's completed journey has left a lasting influence on the ancient civilizations.",
                player.serverLevel().dimension().location().toString(), player.getServer().getTickCount()));
    }


    public static void recordGeneratedSettlement(MinecraftServer server, String dimension,
                                                  String factionName, int addedResidents, boolean firstDiscovery) {
        if (server == null || dimension == null || factionName == null || factionName.isBlank()) return;
        LivingSocietyData data = LivingSocietyData.get(server);
        String key = dimension + "|" + factionName;
        CompoundTag faction = data.get(FACTION, key).orElse(null);
        if (faction == null) return;
        if (firstDiscovery) faction.putInt("settlements", clamp(faction.getInt("settlements") + 1, 1, 32));
        faction.putInt("population", clamp(faction.getInt("population") + Math.max(0, addedResidents), 20, 8_000));
        if (firstDiscovery) {
            faction.putInt("prosperity", clamp(faction.getInt("prosperity") + 2, 0, 100));
            faction.putInt("food", clamp(faction.getInt("food") + 1, 0, 100));
        }
        faction.putLong("lastGeneratedSettlement", server.getTickCount());
        data.put(FACTION, key, faction);
    }


    private static void initializeFactions(MinecraftServer server, LivingSocietyData data) {
        if (data.count(FACTION) > 0) return;
        for (String[] definition : FACTIONS) {
            String key = definition[0] + "|" + definition[1];
            CompoundTag faction = new CompoundTag();
            faction.putString("dimension", definition[0]);
            faction.putString("name", definition[1]);
            faction.putString("philosophy", definition[2]);
            faction.putString("tradition", definition[3]);
            faction.putString("ceremony", definition[4]);
            faction.putString("architecture", definition[5]);
            faction.putString("defence", definition[6]);
            faction.putString("state", "stable");
            faction.putInt("trade", 35 + Math.floorMod(key.hashCode(), 45));
            faction.putInt("tension", 10 + Math.floorMod(key.hashCode() / 7, 35));
            faction.putInt("technology", 1 + Math.floorMod(key.hashCode() / 13, 4));
            faction.putInt("population", 180 + Math.floorMod(key.hashCode() / 17, 520));
            faction.putInt("prosperity", 25 + Math.floorMod(key.hashCode() / 19, 65));
            faction.putInt("food", 25 + Math.floorMod(key.hashCode() / 23, 70));
            faction.putInt("defence", 15 + Math.floorMod(key.hashCode() / 29, 80));
            faction.putInt("settlements", 1 + Math.floorMod(key.hashCode() / 31, 4));
            faction.putLong("lastDay", server.overworld().getDayTime() / 24_000L);
            data.put(FACTION, key, faction);
        }
        for (String dimension : List.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end")) {
            List<String> names = java.util.Arrays.stream(FACTIONS).filter(entry -> entry[0].equals(dimension))
                    .map(entry -> entry[1]).toList();
            String relationKey = dimension + "|" + names.get(0) + "|" + names.get(1);
            CompoundTag relation = new CompoundTag();
            relation.putString("first", names.get(0));
            relation.putString("second", names.get(1));
            relation.putString("state", "uneasy_coexistence");
            relation.putInt("trust", 25);
            data.put(FACTION_RELATION, relationKey, relation);
        }
    }

    private static void advanceCivilizations(MinecraftServer server, LivingSocietyData data) {
        long day = server.overworld().getDayTime() / 24_000L;
        CompoundTag clock = data.get(WORLD_CLOCK, "global").orElseGet(CompoundTag::new);
        long previous = clock.getLong("day");
        if (day <= previous) return;
        long steps = Math.min(7L, Math.max(1L, day - previous));
        for (long i = 0; i < steps; i++) {
            long simulatedDay = previous + i + 1L;
            for (String[] definition : FACTIONS) {
                String key = definition[0] + "|" + definition[1];
                CompoundTag faction = data.get(FACTION, key).orElse(new CompoundTag());
                Random random = new Random(server.overworld().getSeed() ^ key.hashCode() ^ simulatedDay * 31L);
                int tension = clamp(faction.getInt("tension") + random.nextInt(7) - 3, 0, 100);
                int trade = clamp(faction.getInt("trade") + random.nextInt(7) - 2, 0, 100);
                int technology = clamp(faction.getInt("technology") + (random.nextInt(12) == 0 ? 1 : 0), 1, 100);
                int food = clamp(faction.getInt("food") + random.nextInt(9) - 3 + trade / 35, 0, 100);
                int prosperity = clamp(faction.getInt("prosperity") + (food >= 45 ? 1 : -2)
                        + (trade >= 65 ? 1 : 0) - (tension >= 72 ? 2 : 0) + random.nextInt(3) - 1, 0, 100);
                int population = clamp(faction.getInt("population")
                        + (prosperity >= 62 && food >= 35 ? random.nextInt(4) : random.nextInt(3) - 2)
                        - (tension >= 90 ? random.nextInt(3) : 0), 20, 8_000);
                int defence = clamp(faction.getInt("defence") + (tension >= 70 ? 1 : random.nextInt(3) - 1), 0, 100);
                int settlements = clamp(faction.getInt("settlements")
                        + (prosperity >= 82 && random.nextInt(18) == 0 ? 1 : 0)
                        - (prosperity <= 8 && random.nextInt(20) == 0 ? 1 : 0), 1, 32);
                String state = tension >= 82 ? "border_dispute"
                        : prosperity <= 18 ? "declining"
                        : prosperity >= 78 && food >= 60 ? "thriving"
                        : trade >= 68 ? "active_exchange"
                        : tension <= 18 ? "cooperative" : "stable";
                faction.putInt("tension", tension);
                faction.putInt("trade", trade);
                faction.putInt("technology", technology);
                faction.putInt("food", food);
                faction.putInt("prosperity", prosperity);
                faction.putInt("population", population);
                faction.putInt("defence", defence);
                faction.putInt("settlements", settlements);
                faction.putString("state", state);
                faction.putLong("lastDay", simulatedDay);
                data.put(FACTION, key, faction);
            }
            updateFactionRelations(data, simulatedDay, server.overworld().getSeed());
        }
        clock.putLong("day", day);
        data.put(WORLD_CLOCK, "global", clock);
    }

    private static void updateFactionRelations(LivingSocietyData data, long day, long seed) {
        for (String dimension : List.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end")) {
            List<String> names = java.util.Arrays.stream(FACTIONS).filter(entry -> entry[0].equals(dimension))
                    .map(entry -> entry[1]).toList();
            String key = dimension + "|" + names.get(0) + "|" + names.get(1);
            CompoundTag relation = data.get(FACTION_RELATION, key).orElseGet(CompoundTag::new);
            int trust = clamp(relation.getInt("trust") + new Random(seed ^ key.hashCode() ^ day).nextInt(9) - 4, -100, 100);
            relation.putInt("trust", trust);
            relation.putString("state", trust >= 55 ? "alliance" : trust <= -45 ? "rivalry" : "uneasy_coexistence");
            relation.putLong("lastDay", day);
            data.put(FACTION_RELATION, key, relation);
        }
    }

    public static void recordDiscovery(ServerPlayer player, String discoveryKey) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String key = player.getUUID().toString();
        CompoundTag record = data.get(PLAYER, key).orElseGet(CompoundTag::new);
        record.putInt("discoveries", Math.min(100_000, record.getInt("discoveries") + 1));
        record.putString("lastDiscovery", discoveryKey);
        data.put(PLAYER, key, record);

        String clean = discoveryKey == null ? "" : discoveryKey.toLowerCase(Locale.ROOT);
        if (clean.contains("inscription") || clean.contains("language")) addResearch(player, "linguistics", 1);
        if (clean.contains("puzzle") || clean.contains("ruin")) addResearch(player, "engineering", 1);
        if (clean.contains("trail") || clean.contains("anchor")) addResearch(player, "memory", 1);
        if (clean.contains("ruin") || clean.contains("ancient")) addResearch(player, "mysticism", 1);
        if (clean.contains("nether")) addResearch(player, "nether_studies", 1);
        if (clean.contains("end")) addResearch(player, "end_studies", 1);
    }

    public static boolean studyAtAnchor(ServerPlayer player, ItemStack offering) {
        String track;
        int points = 1;
        if (offering.is(Items.REDSTONE) || offering.is(Items.COPPER_INGOT)) track = "engineering";
        else if (offering.is(Items.AMETHYST_SHARD) || offering.is(Items.BLAZE_POWDER)) track = "mysticism";
        else if (offering.is(Items.ECHO_SHARD)) { track = "memory"; points = 2; }
        else if (offering.is(Items.BOOK) || offering.is(Items.WRITABLE_BOOK)) track = "linguistics";
        else if (offering.is(Items.ENDER_PEARL)) track = "end_studies";
        else if (offering.is(com.ancientbuilders.worldgen.ModItems.MEMORY_RELIC.get())) { track = "memory"; points = 3; }
        else if (offering.is(com.ancientbuilders.worldgen.ModItems.WARDING_RELIC.get())) { track = "mysticism"; points = 3; }
        else if (offering.is(com.ancientbuilders.worldgen.ModItems.WAYFINDER_RELIC.get())) { track = "engineering"; points = 3; }
        else return false;

        if (!player.getAbilities().instabuild) offering.shrink(1);
        addResearch(player, track, points);
        player.sendSystemMessage(Component.literal("The memory anchor records your offering as "
                + track.replace('_', ' ') + " research (" + research(player, track) + ")."));
        return true;
    }

    private static void addResearch(ServerPlayer player, String track, int amount) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String key = player.getUUID().toString();
        CompoundTag research = data.get(RESEARCH, key).orElseGet(CompoundTag::new);
        int previous = research.getInt(track);
        int value = Math.min(100, previous + amount);
        research.putInt(track, value);
        data.put(RESEARCH, key, research);
        for (int milestone : new int[]{3, 8, 15, 25}) {
            String milestoneKey = track + "Milestone" + milestone;
            if (previous < milestone && value >= milestone && !research.getBoolean(milestoneKey)) {
                research.putBoolean(milestoneKey, true);
                data.put(RESEARCH, key, research);
                player.sendSystemMessage(Component.literal("Research milestone reached: "
                        + track.replace('_', ' ') + " " + milestone + ". New techniques and interpretations may become available."));
            }
        }
        updatePlayerResearchTotal(player, value - previous);
        for (int i = 0; i < Math.max(0, value - previous); i++) {
            com.ancientbuilders.quest.QuestService.recordEvent(player,
                    com.ancientbuilders.quest.QuestEventType.RESEARCH, track);
        }
    }

    private static void updatePlayerResearchTotal(ServerPlayer player, int gained) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String key = player.getUUID().toString();
        CompoundTag legacy = data.get(PLAYER, key).orElseGet(CompoundTag::new);
        legacy.putInt("researchTotal", Math.min(100_000, legacy.getInt("researchTotal") + Math.max(0, gained)));
        data.put(PLAYER, key, legacy);
    }

    private static int research(ServerPlayer player, String track) {
        return LivingSocietyData.get(player.getServer()).get(RESEARCH, player.getUUID().toString())
                .map(tag -> tag.getInt(track)).orElse(0);
    }

    public static void recordAnchorStudy(ServerPlayer player) {
        addResearch(player, "memory", 1);
        addResearch(player, "linguistics", 1);
    }

    public static void recordBossResolution(ServerPlayer player, boolean peaceful) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String key = player.getUUID().toString();
        CompoundTag record = data.get(PLAYER, key).orElseGet(CompoundTag::new);
        record.putInt("bossResolutions", Math.min(10_000, record.getInt("bossResolutions") + 1));
        data.put(PLAYER, key, record);
        // A peaceful resolution reduces regional tension; combat victories can increase caution.
        influenceLocalFaction(player, peaceful ? 5 : -2);
        if (peaceful) recordDiplomacy(player, 3);
    }

    public static void recordDiplomacy(ServerPlayer player, int amount) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String key = player.getUUID().toString();
        CompoundTag record = data.get(PLAYER, key).orElseGet(CompoundTag::new);
        record.putInt("diplomacy", clamp(record.getInt("diplomacy") + amount, -100_000, 100_000));
        data.put(PLAYER, key, record);
        influenceLocalFaction(player, amount * 2);
        if (amount > 0) com.ancientbuilders.quest.QuestService.recordEvent(player,
                com.ancientbuilders.quest.QuestEventType.DIPLOMACY, "positive");
    }

    public static void influenceLocalFaction(ServerPlayer player, int amount) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String dimension = player.serverLevel().dimension().location().toString();
        CompoundTag nearest = data.list(FACTION).stream()
                .filter(faction -> dimension.equals(faction.getString("dimension")))
                .min(Comparator.comparingInt(faction -> faction.getInt("tension"))).orElse(null);
        if (nearest == null) return;
        String key = dimension + "|" + nearest.getString("name");
        nearest.putInt("tension", clamp(nearest.getInt("tension") - amount, 0, 100));
        nearest.putInt("trade", clamp(nearest.getInt("trade") + Math.max(0, amount), 0, 100));
        data.put(FACTION, key, nearest);
    }

    public static int showRelationships(ServerPlayer player) {
        BuilderWorldData world = BuilderWorldData.get(player.getServer());
        List<com.ancientbuilders.data.model.RelationshipRecord> relationships =
                world.relationshipsFor(player.getUUID());
        player.sendSystemMessage(Component.literal("--- Your Builder Relationships ---"));
        if (relationships.isEmpty()) {
            player.sendSystemMessage(Component.literal("No relationships have been recorded yet. Speak with Builders to begin building a history."));
            return 0;
        }
        var profiles = world.builderSnapshot().stream().collect(java.util.stream.Collectors.toMap(
                com.ancientbuilders.data.model.BuilderProfileRecord::builderId,
                com.ancientbuilders.data.model.BuilderProfileRecord::profileLabel, (first, second) -> first));
        for (var relation : relationships.stream().limit(15).toList()) {
            UUID other = relation.firstParticipantId().equals(player.getUUID())
                    ? relation.secondParticipantId() : relation.firstParticipantId();
            String label = profiles.getOrDefault(other, "Known participant");
            player.sendSystemMessage(Component.literal(label + " — " + relation.relationshipType()
                    + " · affinity " + relation.affinity() + " · trust " + relation.trust()));
        }
        return Math.min(15, relationships.size());
    }

    public static int showLegacy(ServerPlayer player) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        CompoundTag record = data.get(PLAYER, player.getUUID().toString()).orElseGet(CompoundTag::new);
        int discoveries = record.getInt("discoveries");
        int bosses = record.getInt("bossResolutions");
        int diplomacy = record.getInt("diplomacy");
        int properties = record.getInt("properties");
        int research = record.getInt("researchTotal");
        int days = record.getInt("daysInWorld");
        String title = discoveries >= 30 && diplomacy >= 20 ? "Bearer of a Living Legacy"
                : bosses >= 3 ? "Proven Delver" : properties > 0 ? "Restorer" : discoveries >= 5 ? "Seeker" : "Unknown in the chronicles";
        player.sendSystemMessage(Component.literal("--- Your Living Legacy ---"));
        player.sendSystemMessage(Component.literal("Standing: " + title));
        player.sendSystemMessage(Component.literal("Discoveries: " + discoveries + " | boss resolutions: " + bosses));
        player.sendSystemMessage(Component.literal("Research: " + research + " | diplomacy: " + diplomacy));
        player.sendSystemMessage(Component.literal("Claimed properties: " + properties + " | days in this world: " + days));
        return 1;
    }

    public static int showResearch(ServerPlayer player) {
        CompoundTag record = LivingSocietyData.get(player.getServer()).get(RESEARCH, player.getUUID().toString())
                .orElseGet(CompoundTag::new);
        player.sendSystemMessage(Component.literal("--- Ancient Research ---"));
        for (String track : List.of("engineering", "mysticism", "memory", "linguistics", "nether_studies", "end_studies")) {
            player.sendSystemMessage(Component.literal(track.replace('_', ' ') + ": " + record.getInt(track) + "/100"));
        }
        player.sendSystemMessage(Component.literal("Study an activated memory anchor with redstone, copper, amethyst, echo shards, books, blaze powder or ender pearls."));
        return 1;
    }

    public static int showCivilizations(ServerPlayer player) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        player.sendSystemMessage(Component.literal("--- Civilizations and Factions ---"));
        for (CompoundTag faction : data.list(FACTION)) {
            player.sendSystemMessage(Component.literal(faction.getString("name") + " · " + faction.getString("dimension")
                    + " · " + faction.getString("state") + " · population " + faction.getInt("population")
                    + " · settlements " + faction.getInt("settlements") + " · prosperity " + faction.getInt("prosperity")
                    + " · food " + faction.getInt("food") + " · defence " + faction.getInt("defence")
                    + " · trade " + faction.getInt("trade")
                    + " · tension " + faction.getInt("tension") + " · technology " + faction.getInt("technology")
                    + " · tradition " + faction.getString("tradition")
                    + " · ceremony " + faction.getString("ceremony")
                    + " · defence " + faction.getString("defence")));
        }
        for (CompoundTag relation : data.list(FACTION_RELATION)) {
            player.sendSystemMessage(Component.literal(relation.getString("first") + " / "
                    + relation.getString("second") + ": " + relation.getString("state")));
        }
        return 1;
    }

    public static int claimNearestSite(ServerPlayer player) {
        var nearest = BuilderWorldData.get(player.getServer()).discoverySnapshot().stream()
                .filter(discovery -> discovery.dimension().equals(player.serverLevel().dimension().location().toString()))
                .min(Comparator.comparingDouble(discovery -> player.distanceToSqr(
                        discovery.x() + 0.5D, discovery.y() + 0.5D, discovery.z() + 0.5D)))
                .orElse(null);
        if (nearest == null || player.distanceToSqr(nearest.x() + 0.5D, nearest.y() + 0.5D, nearest.z() + 0.5D) > 24.0D * 24.0D) {
            player.sendSystemMessage(Component.literal("Stand within 24 blocks of a discovered ancient site to claim and restore it."));
            return 0;
        }
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String key = player.getUUID() + "|" + nearest.dimension() + "|" + nearest.x() + "|" + nearest.y() + "|" + nearest.z();
        if (data.get(PROPERTY, key).isPresent()) {
            player.sendSystemMessage(Component.literal("You have already registered this site as your property."));
            return 0;
        }
        CompoundTag property = new CompoundTag();
        property.putString("owner", player.getUUID().toString());
        property.putString("dimension", nearest.dimension());
        property.putInt("x", nearest.x()); property.putInt("y", nearest.y()); property.putInt("z", nearest.z());
        property.putLong("claimed", player.getServer().getTickCount());
        property.putString("status", "claimed_for_restoration");
        data.put(PROPERTY, key, property);
        CompoundTag legacy = data.get(PLAYER, player.getUUID().toString()).orElseGet(CompoundTag::new);
        legacy.putInt("properties", legacy.getInt("properties") + 1);
        data.put(PLAYER, player.getUUID().toString(), legacy);
        BuilderWorldData.get(player.getServer()).appendJournalEntry(AdventureJournalEntry.create(
                "player_legacy", "property_claimed", "The player claimed an ancient site for restoration.",
                nearest.dimension(), player.getServer().getTickCount()));
        player.sendSystemMessage(Component.literal("Site registered as your restoration property. Its history remains intact."));
        return 1;
    }

    /** Restores a small, non-destructive pavilion on a site the player previously claimed. */
    public static int restoreNearestClaim(ServerPlayer player) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String owner = player.getUUID().toString();
        String dimension = player.serverLevel().dimension().location().toString();
        CompoundTag claim = data.list(PROPERTY).stream()
                .filter(record -> owner.equals(record.getString("owner")))
                .filter(record -> dimension.equals(record.getString("dimension")))
                .filter(record -> !record.getBoolean("restored"))
                .min(Comparator.comparingDouble(record -> player.distanceToSqr(
                        record.getInt("x") + 0.5D, record.getInt("y") + 0.5D, record.getInt("z") + 0.5D)))
                .orElse(null);
        if (claim == null) {
            player.sendSystemMessage(Component.literal("No unrestored property claimed by you exists in this dimension."));
            return 0;
        }
        BlockPos recorded = new BlockPos(claim.getInt("x"), claim.getInt("y"), claim.getInt("z"));
        if (player.distanceToSqr(recorded.getCenter()) > 24.0D * 24.0D) {
            player.sendSystemMessage(Component.literal("Move within 24 blocks of your claimed site before restoring it."));
            return 0;
        }

        ServerLevel level = player.serverLevel();
        BlockPos center = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, recorded);
        int y = center.getY();
        // Require a flat, loaded, clear footprint. Restoration never replaces existing structures.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos floor = center.offset(dx, 0, dz);
                BlockPos support = floor.below();
                if (!level.hasChunkAt(floor) || !level.getBlockState(support).blocksMotion()
                        || !level.getFluidState(floor).isEmpty()
                        || !level.getBlockState(floor).canBeReplaced()) {
                    player.sendSystemMessage(Component.literal("The site needs a clear, supported 5×5 area. Nothing was changed."));
                    return 0;
                }
            }
        }
        for (int[] corner : new int[][]{{-2,-2},{-2,2},{2,-2},{2,2}}) {
            for (int dy = 1; dy <= 3; dy++) {
                BlockPos target = center.offset(corner[0], dy, corner[1]);
                if (!level.hasChunkAt(target) || !level.getFluidState(target).isEmpty()
                        || !level.getBlockState(target).canBeReplaced()) {
                    player.sendSystemMessage(Component.literal("The pavilion needs four clear corners up to three blocks high. Nothing was changed."));
                    return 0;
                }
            }
        }
        if (countItems(player, Items.STONE_BRICKS) < 32
                || countItems(player, Items.CHISELED_STONE_BRICKS) < 1
                || countItems(player, Items.LANTERN) < 4) {
            player.sendSystemMessage(Component.literal("Restoration requires 32 stone bricks, 1 chiseled stone bricks, and 4 lanterns."));
            return 0;
        }
        consume(player, Items.STONE_BRICKS, 32);
        consume(player, Items.CHISELED_STONE_BRICKS, 1);
        consume(player, Items.LANTERN, 4);

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos target = center.offset(dx, 0, dz);
                level.setBlock(target, (dx == 0 && dz == 0 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState(), 3);
            }
        }
        for (int[] corner : new int[][]{{-2,-2},{-2,2},{2,-2},{2,2}}) {
            for (int dy = 1; dy <= 2; dy++) {
                level.setBlock(center.offset(corner[0], dy, corner[1]), Blocks.STONE_BRICKS.defaultBlockState(), 3);
            }
            level.setBlock(center.offset(corner[0], 3, corner[1]), Blocks.LANTERN.defaultBlockState(), 3);
        }

        claim.putBoolean("restored", true);
        claim.putString("status", "restored_pavilion");
        claim.putLong("restoredAt", player.getServer().getTickCount());
        data.put(PROPERTY, owner + "|" + dimension + "|" + claim.getInt("x") + "|" + claim.getInt("y") + "|" + claim.getInt("z"), claim);
        recordDiplomacy(player, 4);
        BuilderWorldData.get(player.getServer()).appendJournalEntry(AdventureJournalEntry.create(
                "player_legacy", "site_restored", "The player restored a claimed ancient site.",
                dimension, player.getServer().getTickCount()));
        com.ancientbuilders.quest.QuestService.recordEvent(player,
                com.ancientbuilders.quest.QuestEventType.PROPERTY_RESTORED, "pavilion");
        player.sendSystemMessage(Component.literal("Restoration complete. The memory pavilion now stands at your claimed site."));
        return 1;
    }

    private static int countItems(ServerPlayer player, net.minecraft.world.item.Item item) {
        return player.getInventory().items.stream().filter(stack -> stack.is(item))
                .mapToInt(ItemStack::getCount).sum();
    }

    private static boolean consume(ServerPlayer player, net.minecraft.world.item.Item item, int count) {
        int remaining = count;
        for (ItemStack stack : player.getInventory().items) {
            if (remaining <= 0) break;
            if (!stack.is(item)) continue;
            int taken = Math.min(remaining, stack.getCount());
            stack.shrink(taken);
            remaining -= taken;
        }
        return remaining == 0;
    }

    /** Apply a world event to the regional civilizations without changing terrain or forcing combat. */
    public static void applyWorldEvent(ServerLevel level, String eventId) {
        LivingSocietyData data = LivingSocietyData.get(level.getServer());
        String dimension = level.dimension().location().toString();
        for (CompoundTag faction : data.list(FACTION)) {
            if (!dimension.equals(faction.getString("dimension"))) continue;
            switch (eventId) {
                case "ancient_war_echo" -> faction.putInt("tension", clamp(faction.getInt("tension") + 7, 0, 100));
                case "great_gathering" -> {
                    faction.putInt("tension", clamp(faction.getInt("tension") - 5, 0, 100));
                    faction.putInt("trade", clamp(faction.getInt("trade") + 3, 0, 100));
                }
                case "celestial_alignment", "dimensional_disturbance" ->
                        faction.putInt("technology", clamp(faction.getInt("technology") + 1, 0, 100));
                case "ember_surge" -> faction.putInt("tension", clamp(faction.getInt("tension") + 2, 0, 100));
                default -> { }
            }
            data.put(FACTION, dimension + "|" + faction.getString("name"), faction);
        }
    }

    public static void recordCreatureContact(ServerPlayer player, String creatureType) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String key = player.getUUID() + "|" + creatureType;
        long now = player.getServer().getTickCount();
        if (data.hasRecent("creature_contact", key, now, 600L)) return;
        CompoundTag record = data.get("creature_contact", key).orElseGet(CompoundTag::new);
        record.putInt("contacts", Math.min(10_000, record.getInt("contacts") + 1));
        record.putLong("lastContact", now);
        data.put("creature_contact", key, record);
        recordDiplomacy(player, 1);
        player.sendSystemMessage(Component.literal("You record an encounter with " + creatureType
                + ". Repeated peaceful contact may reveal more about its behaviour."));
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
