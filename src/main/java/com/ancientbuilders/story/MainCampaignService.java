package com.ancientbuilders.story;

import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.entity.BuilderEntity;
import com.ancientbuilders.entity.ModEntityTypes;
import com.ancientbuilders.quest.QuestEventType;
import com.ancientbuilders.society.LivingSocietyData;
import com.ancientbuilders.simulation.BuilderIdentity;
import com.ancientbuilders.simulation.BuilderOccupation;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Spoiler-neutral, long-form campaign state. Story text and hidden branches stay out of the UI. */
public final class MainCampaignService {
    private static final String CAMPAIGN = "main_campaign";
    private static final long REQUIRED_PLAY_TICKS = 7_200_000L; // 100 hours at 20 TPS.
    private static final String[] CHAPTERS = {
            "The First Traces", "Across the Realms", "The Living Society", "The Long Memory",
            "The Shifting Balance", "Three Ancient Trials", "Three Further Trials", "The Final Threshold",
            "The Paths Between", "The Price of Memory", "A World of Many Voices", "The Open Horizon",
            "The Shared Storehouse", "The Work Behind the Walls", "A Promise Across Generations",
            "Watchfires at a Distance", "A Map Made Together", "The Measure of Mercy", "When the Road Fails",
            "The Archive of Differences", "A Place for Return", "The Gathering of Neighbours",
            "The Work That Remains", "A Future Without Instructions",
            "A Garden of Shared Work", "The Road Home", "The People Behind the Names",
            "Promises That Outlive Us", "The Unmapped Passage", "An Invitation Without an Answer",
            "The Barrel With a Name", "The Work That Consumes", "The Ground Beneath the Road",
            "A Place Made by Many Hands", "An Archive of Living Questions", "The Invitation That Remains",
            "The Store That Remembers Change", "The Road Is Not a Line", "Tools Made for Travellers",
            "A Household's Own Account", "The Silence Between Records", "The Council of Neighbours",
            "The Last Trial of Measure", "A Place at the Table",
            "The Span Between Settlements", "The Weight of a Promise", "The Cartographer's Second Map",
            "A Harvest That Must Wait", "When the Archive Disagrees", "The Council With No Chair",
            "A Trial of Restraint", "The Watch Without a Wall", "The Names We Carry",
            "The Price of a Shortcut", "A Door Kept for Strangers", "The Meeting That Continues",
            "The Measure of a Route", "Cargo Has a Cost", "A Worker's Mark", "A Council of Repairs",
            "The Quiet Witness", "An Honest Archive", "A Trial Beyond Victory", "The Gathering Still Has Room",
            "A Cargo That Arrives", "The People at the Receiving End", "What Cannot Be Carried",
            "A Route Kept Open", "The Cost of Repair", "A Ledger Everyone Can Read",
            "A Meeting Beyond the Storehouse", "The Roads We Leave Behind"
    };

    private MainCampaignService() {}

    public static void tickPlayer(ServerPlayer player, int ticks) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String key = player.getUUID().toString();
        CompoundTag record = data.get(CAMPAIGN, key).orElseGet(CompoundTag::new);
        migrateCampaignRecord(record);
        record.putLong("playTicks", Math.min(100_000_000L, record.getLong("playTicks") + Math.max(0, ticks)));
        record.putLong("lastActiveTick", player.getServer().getTickCount());
        if (!record.contains("chapter")) record.putInt("chapter", 0);
        data.put(CAMPAIGN, key, record);
        advance(player, data, record);
    }

    public static void recordEvent(ServerPlayer player, QuestEventType event, String target) {
        if (event == null) return;
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String key = player.getUUID().toString();
        CompoundTag record = data.get(CAMPAIGN, key).orElseGet(CompoundTag::new);
        migrateCampaignRecord(record);
        if (!record.contains("chapter")) record.putInt("chapter", 0);
        String safeTarget = target == null || target.isBlank() ? "*" : target.toLowerCase(java.util.Locale.ROOT);
        increment(record, event.name() + ":*");
        if (!"*".equals(safeTarget)) increment(record, event.name() + ":" + safeTarget);
        switch (event) {
            case DISCOVERY, RESEARCH, PUZZLE, CODED_NOTE -> {
                addScore(record, "knowledge", event == QuestEventType.PUZZLE ? 2 : 1);
                if (event == QuestEventType.CODED_NOTE) addScore(record, "reflection", 1);
            }
            case FAMILY_MET, BUILDER_HELP, CAMP_SUPPLIED, CAMP_FORMED, PROPERTY_RESTORED ->
                    addScore(record, "care", event == QuestEventType.PROPERTY_RESTORED ? 2 : 1);
            case DIPLOMACY, MEETING_OBSERVED -> addScore(record, "harmony", event == QuestEventType.DIPLOMACY ? 2 : 1);
            case BOSS_RESOLVED -> {
                if ("noncombat".equals(safeTarget)) {
                    addScore(record, "harmony", 3);
                    addScore(record, "care", 1);
                } else addScore(record, "resolve", 1);
            }
            case BOSS -> addScore(record, "resolve", 2);
            case DIMENSION, WORLD_EVENT, SETTLEMENT_DISCOVERED -> addScore(record, "exploration", 2);
            case TRADE -> addScore(record, "harmony", 1);
            case CARAVAN_WITNESSED -> {
                addScore(record, "exploration", 1);
                addScore(record, "harmony", 1);
            }
            case CARGO_DELIVERED -> {
                addScore(record, "care", 2);
                addScore(record, "harmony", 2);
                addScore(record, "exploration", 1);
            }
            case STOCKPILE_USED -> {
                addScore(record, "care", "deposit".equals(safeTarget) ? 2 : 1);
                addScore(record, "harmony", 1);
            }
            case STOCKPILE_REGISTERED -> {
                addScore(record, "harmony", 2);
                addScore(record, "knowledge", 1);
            }
            case STOCKPILE_AUDITED -> {
                addScore(record, "knowledge", 2);
                addScore(record, "care", 1);
            }
            case ITEM_PRODUCED -> {
                addScore(record, "knowledge", 1);
                addScore(record, "care", 1);
            }
            case CROP_HARVESTED, HERB_GATHERED -> {
                addScore(record, "care", 1);
                addScore(record, "knowledge", 1);
            }
            case WORK_ORDER_COMPLETED -> {
                com.ancientbuilders.simulation.WorkOrderLegacyPolicy.Contribution contribution =
                        com.ancientbuilders.simulation.WorkOrderLegacyPolicy.forOccupation(safeTarget);
                addScore(record, "knowledge", contribution.knowledge());
                addScore(record, "harmony", contribution.harmony());
                addScore(record, "care", contribution.care());
                addScore(record, "resolve", contribution.resolve());
                addScore(record, "exploration", contribution.exploration());
                addScore(record, "reflection", contribution.reflection());
            }
            case OBSERVATION -> {
                addScore(record, "reflection", 2);
                addScore(record, "care", 1);
            }
            case LANGUAGE_LEARNED -> {
                addScore(record, "knowledge", 1);
                addScore(record, "harmony", 1);
            }
            case BUILDER_CONTACT -> addScore(record, "harmony", 1);
            default -> { }
        }
        data.put(CAMPAIGN, key, record);
        advance(player, data, record);
    }

    private static void advance(ServerPlayer player, LivingSocietyData data, CompoundTag record) {
        int chapter = Math.max(0, Math.min(CHAPTERS.length, record.getInt("chapter")));
        while (chapter < CHAPTERS.length && requirementsMet(chapter, record)) {
            record.putInt("chapter", ++chapter);
            record.putInt("chaptersCompleted", chapter);
            player.sendSystemMessage(Component.literal("Main journal advanced: " + CHAPTERS[chapter - 1] + "."));
            CampaignNarrativeService.onChapterUnlocked(player, chapter - 1, data, record);
        }
        if (chapter == CHAPTERS.length && record.getLong("playTicks") >= REQUIRED_PLAY_TICKS
                && CampaignNarrativeService.hasChoice(record, CHAPTERS.length - 1)) {
            if (!record.getBoolean("endingRecorded")) {
                String ending = chooseEnding(record);
                record.putString("ending", ending);
                record.putBoolean("endingRecorded", true);
                record.putLong("endingTick", player.getServer().getTickCount());
                com.ancientbuilders.civilization.CivilizationExpansionService.recordCampaignEnding(player, ending);
                grantEndingKeepsake(player, ending);
                player.sendSystemMessage(Component.literal("The main adventure has reached a conclusion: " + ending + "."));
            }
            if (!record.getBoolean("finalGatheringSpawned")) spawnFinalGathering(player, record);
            // The final war is not available through commands or random encounters before this gate.
            FinalWarService.unlockAndStart(player);
        }
        data.put(CAMPAIGN, player.getUUID().toString(), record);
    }

    /** Re-evaluates the final gate after a player records a campaign decision. */
    public static void resumeAfterNarrativeChoice(ServerPlayer player) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        CompoundTag record = data.get(CAMPAIGN, player.getUUID().toString()).orElseGet(CompoundTag::new);
        migrateCampaignRecord(record);
        advance(player, data, record);
    }

    /** Migrates earlier campaign endings into the expanded seventy-two-scene arc without erasing choices. */
    private static void migrateCampaignRecord(CompoundTag record) {
        int schema = record.getInt("campaignSchemaVersion");
        if (schema >= 8) return;
        if (record.getBoolean("endingRecorded")) {
            if (!record.contains("previousArcEnding")) {
                record.putString("previousArcEnding", record.getString("ending"));
            }
            record.putBoolean("endingRecorded", false);
        }
        if (record.getBoolean("finalGatheringSpawned")) {
            record.putBoolean("previousArcGatheringPresent", true);
        }
        // The expanded arc has its own completion state. Existing chapter choices and scores remain intact.
        record.putBoolean("finalGatheringSpawned", false);
        record.putInt("finalGatheringMembers", 0);
        record.putBoolean("finalGatheringPending", false);
        record.putLong("finalGatheringNextAttempt", 0L);
        record.putInt("campaignSchemaVersion", 8);
    }

    private static boolean requirementsMet(int chapter, CompoundTag r) {
        return switch (chapter) {
            case 0 -> count(r, "BUILDER_CONTACT:*") >= 1 && count(r, "DISCOVERY:ancient_ruin") >= 1;
            case 1 -> count(r, "DIMENSION:minecraft:the_nether") >= 1
                    && count(r, "DIMENSION:minecraft:the_end") >= 1
                    && count(r, "DISCOVERY:ancient_inscription") >= 2;
            case 2 -> count(r, "FAMILY_MET:*") >= 1 && count(r, "MEETING_OBSERVED:*") >= 1
                    && count(r, "CAMP_FORMED:*") >= 1 && count(r, "BUILDER_HELP:*") >= 1;
            case 3 -> count(r, "PUZZLE:*") >= 3 && count(r, "MEMORY_ANCHOR:*") >= 2
                    && count(r, "RESEARCH:*") >= 10;
            case 4 -> count(r, "WORLD_EVENT:*") >= 2 && count(r, "CAMP_SUPPLIED:*") >= 2
                    && count(r, "DIPLOMACY:*") >= 2;
            case 5 -> count(r, "BOSS_VARIANT:0") >= 1 && count(r, "BOSS_VARIANT:1") >= 1
                    && count(r, "BOSS_VARIANT:2") >= 1;
            case 6 -> count(r, "BOSS_VARIANT:3") >= 1 && count(r, "BOSS_VARIANT:4") >= 1
                    && count(r, "BOSS_VARIANT:5") >= 1;
            case 7 -> count(r, "DISCOVERY:*") >= 20 && count(r, "BUILDER_CONTACT:*") >= 5;
            case 8 -> count(r, "GIFT_EXCHANGED:*") >= 2 && count(r, "BUILDER_RESCUE:*") >= 1
                    && count(r, "FAMILY_MET:*") >= 3;
            case 9 -> count(r, "RESEARCH:*") >= 20 && count(r, "CODED_NOTE:*") >= 5
                    && count(r, "WORLD_EVENT:*") >= 3;
            case 10 -> count(r, "DIPLOMACY:*") >= 6 && count(r, "SETTLEMENT_DISCOVERED:*") >= 3
                    && count(r, "TRADE:*") >= 5;
            case 11 -> count(r, "DISCOVERY:*") >= 40 && count(r, "BUILDER_CONTACT:*") >= 12
                    && count(r, "BOSS_RESOLVED:*") >= 6 && count(r, "STRUCTURE_CONTRIBUTION:*") >= 3
                    && r.getLong("playTicks") >= REQUIRED_PLAY_TICKS;
            case 12 -> count(r, "SETTLEMENT_SURVEYED:*") >= 3
                    && count(r, "STOCKPILE_USED:deposit") >= 1 && count(r, "STOCKPILE_USED:withdraw") >= 1;
            case 13 -> count(r, "BUILDER_HELP:*") >= 5 && count(r, "FAMILY_MET:*") >= 5
                    && count(r, "GIFT_EXCHANGED:*") >= 3;
            case 14 -> count(r, "CODED_NOTE:*") >= 7 && count(r, "RESEARCH:*") >= 25
                    && count(r, "PUZZLE:*") >= 6;
            case 15 -> count(r, "CAMP_FORMED:*") >= 3 && count(r, "CAMP_SUPPLIED:*") >= 4
                    && count(r, "WORLD_EVENT:*") >= 4;
            case 16 -> count(r, "RIVALRY_WITNESSED:*") >= 2 && count(r, "DIPLOMACY:*") >= 8
                    && count(r, "MEETING_OBSERVED:*") >= 6;
            case 17 -> count(r, "MEMORY_ANCHOR:*") >= 5 && count(r, "LANGUAGE_LEARNED:*") >= 2
                    && count(r, "OBSERVATION:*") >= 8;
            case 18 -> count(r, "BOSS_RESOLVED:*") >= 8 && count(r, "BOSS:*") >= 8
                    && count(r, "BOSS_VARIANT:0") >= 1 && count(r, "BOSS_VARIANT:5") >= 1;
            case 19 -> count(r, "TRADE:*") >= 10 && count(r, "STOCKPILE_USED:deposit") >= 3
                    && count(r, "STOCKPILE_USED:withdraw") >= 3 && count(r, "WORLD_EVENT:*") >= 5;
            case 20 -> count(r, "BUILDER_RESCUE:*") >= 3 && count(r, "PROPERTY_RESTORED:*") >= 3
                    && count(r, "STRUCTURE_CONTRIBUTION:*") >= 5;
            case 21 -> count(r, "DISCOVERY:*") >= 60 && count(r, "SETTLEMENT_DISCOVERED:*") >= 6
                    && count(r, "DIMENSION:minecraft:overworld") >= 1
                    && count(r, "DIMENSION:minecraft:the_nether") >= 1
                    && count(r, "DIMENSION:minecraft:the_end") >= 1;
            case 22 -> count(r, "FAMILY_MET:*") >= 10 && count(r, "BUILDER_CONTACT:*") >= 20
                    && count(r, "GIFT_EXCHANGED:*") >= 6;
            case 23 -> count(r, "DISCOVERY:*") >= 80 && count(r, "BUILDER_CONTACT:*") >= 20
                    && count(r, "BOSS_RESOLVED:*") >= 10 && count(r, "STRUCTURE_CONTRIBUTION:*") >= 8
                    && r.getLong("playTicks") >= REQUIRED_PLAY_TICKS;
            case 24 -> count(r, "CROP_HARVESTED:*") >= 3 && count(r, "HERB_GATHERED:*") >= 2
                    && count(r, "SETTLEMENT_SURVEYED:*") >= 4;
            case 25 -> count(r, "TRADE:*") >= 15 && count(r, "OBSERVATION:*") >= 12
                    && count(r, "BUILDER_HELP:*") >= 10;
            case 26 -> count(r, "STRUCTURE_CONTRIBUTION:*") >= 12 && count(r, "FAMILY_MET:*") >= 12
                    && count(r, "GIFT_EXCHANGED:*") >= 8;
            case 27 -> count(r, "BUILDER_RESCUE:*") >= 5 && count(r, "FAMILY_MET:*") >= 15
                    && count(r, "DIPLOMACY:*") >= 12;
            case 28 -> count(r, "DISCOVERY:*") >= 100 && count(r, "DIMENSION:minecraft:overworld") >= 1
                    && count(r, "DIMENSION:minecraft:the_nether") >= 1
                    && count(r, "DIMENSION:minecraft:the_end") >= 1;
            case 29 -> count(r, "DISCOVERY:*") >= 120 && count(r, "BUILDER_CONTACT:*") >= 30
                    && count(r, "BOSS_RESOLVED:*") >= 12 && count(r, "STRUCTURE_CONTRIBUTION:*") >= 12
                    && r.getLong("playTicks") >= REQUIRED_PLAY_TICKS;
            case 30 -> count(r, "STOCKPILE_REGISTERED:barrel") >= 1
                    && count(r, "ITEM_PRODUCED:*") >= 2 && count(r, "STOCKPILE_USED:deposit") >= 4;
            case 31 -> count(r, "ITEM_PRODUCED:*") >= 6 && count(r, "TRADE:*") >= 20
                    && count(r, "SETTLEMENT_SURVEYED:*") >= 8;
            case 32 -> count(r, "CARAVAN_WITNESSED:*") >= 5 && count(r, "WORLD_EVENT:*") >= 8
                    && count(r, "DIPLOMACY:*") >= 14;
            case 33 -> count(r, "FAMILY_MET:*") >= 20 && count(r, "GIFT_EXCHANGED:*") >= 10
                    && count(r, "BUILDER_RESCUE:*") >= 7;
            case 34 -> count(r, "PUZZLE:*") >= 8 && count(r, "CODED_NOTE:*") >= 10
                    && count(r, "RESEARCH:*") >= 40 && count(r, "MEMORY_ANCHOR:*") >= 8;
            case 35 -> count(r, "DISCOVERY:*") >= 150 && count(r, "BUILDER_CONTACT:*") >= 40
                    && count(r, "BOSS_RESOLVED:*") >= 15 && count(r, "STRUCTURE_CONTRIBUTION:*") >= 15
                    && r.getLong("playTicks") >= REQUIRED_PLAY_TICKS;
            case 36 -> count(r, "STOCKPILE_AUDITED:*") >= 1 && count(r, "ITEM_PRODUCED:*") >= 12
                    && count(r, "CARAVAN_WITNESSED:*") >= 8;
            case 37 -> count(r, "CARAVAN_WITNESSED:*") >= 12 && count(r, "TRADE:*") >= 30
                    && count(r, "WORLD_EVENT:*") >= 10;
            case 38 -> count(r, "FAMILY_MET:*") >= 25 && count(r, "GIFT_EXCHANGED:*") >= 12
                    && count(r, "BUILDER_CONTACT:*") >= 50;
            case 39 -> count(r, "CODED_NOTE:*") >= 14 && count(r, "PUZZLE:*") >= 12
                    && count(r, "RESEARCH:*") >= 50;
            case 40 -> count(r, "DISCOVERY:*") >= 180
                    && count(r, "DIMENSION:minecraft:overworld") >= 2
                    && count(r, "DIMENSION:minecraft:the_nether") >= 2
                    && count(r, "DIMENSION:minecraft:the_end") >= 2;
            case 41 -> count(r, "ITEM_PRODUCED:*") >= 30 && count(r, "STOCKPILE_AUDITED:*") >= 3
                    && count(r, "STOCKPILE_USED:deposit") >= 10;
            case 42 -> count(r, "DIPLOMACY:*") >= 25 && count(r, "MEETING_OBSERVED:*") >= 16
                    && count(r, "RIVALRY_WITNESSED:*") >= 5;
            case 43 -> count(r, "DISCOVERY:*") >= 200 && count(r, "BUILDER_CONTACT:*") >= 60
                    && count(r, "BOSS_RESOLVED:*") >= 20 && count(r, "BOSS_VARIANT:5") >= 2
                    && count(r, "STRUCTURE_CONTRIBUTION:*") >= 20
                    && r.getLong("playTicks") >= REQUIRED_PLAY_TICKS;
            case 44 -> count(r, "STRUCTURE_CONTRIBUTION:*") >= 24
                    && count(r, "CARAVAN_WITNESSED:*") >= 16 && count(r, "SETTLEMENT_SURVEYED:*") >= 10;
            case 45 -> count(r, "DIPLOMACY:*") >= 35
                    && count(r, "MEETING_OBSERVED:*") >= 20 && count(r, "TRADE:*") >= 40;
            case 46 -> count(r, "DISCOVERY:*") >= 220
                    && count(r, "RESEARCH:*") >= 60 && count(r, "CODED_NOTE:*") >= 16;
            case 47 -> count(r, "CROP_HARVESTED:*") >= 6
                    && count(r, "HERB_GATHERED:*") >= 4 && count(r, "STOCKPILE_AUDITED:*") >= 5;
            case 48 -> count(r, "PUZZLE:*") >= 14
                    && count(r, "MEMORY_ANCHOR:*") >= 10 && count(r, "LANGUAGE_LEARNED:*") >= 4;
            case 49 -> count(r, "BUILDER_HELP:*") >= 15
                    && count(r, "FAMILY_MET:*") >= 30 && count(r, "GIFT_EXCHANGED:*") >= 14;
            case 50 -> count(r, "BOSS_RESOLVED:*") >= 24
                    && count(r, "BOSS_VARIANT:0") >= 2 && count(r, "BOSS_VARIANT:5") >= 2
                    && count(r, "BOSS:*") >= 24;
            case 51 -> count(r, "WORLD_EVENT:*") >= 14
                    && count(r, "CAMP_FORMED:*") >= 5 && count(r, "CAMP_SUPPLIED:*") >= 8;
            case 52 -> count(r, "CARAVAN_WITNESSED:*") >= 20
                    && count(r, "TRADE:*") >= 50 && count(r, "SETTLEMENT_SURVEYED:*") >= 12;
            case 53 -> count(r, "DISCOVERY:*") >= 250
                    && count(r, "BUILDER_CONTACT:*") >= 75 && count(r, "PROPERTY_RESTORED:*") >= 10;
            case 54 -> count(r, "STRUCTURE_CONTRIBUTION:*") >= 30
                    && count(r, "DIPLOMACY:*") >= 40 && count(r, "RIVALRY_WITNESSED:*") >= 8;
            case 55 -> count(r, "DISCOVERY:*") >= 300 && count(r, "BUILDER_CONTACT:*") >= 90
                    && count(r, "BOSS_RESOLVED:*") >= 30 && count(r, "BOSS_VARIANT:5") >= 3
                    && count(r, "STRUCTURE_CONTRIBUTION:*") >= 30;
            case 56 -> count(r, "CARAVAN_WITNESSED:*") >= 24
                    && count(r, "SETTLEMENT_SURVEYED:*") >= 16 && count(r, "DISCOVERY:*") >= 320;
            case 57 -> count(r, "STOCKPILE_REGISTERED:barrel") >= 3
                    && count(r, "STOCKPILE_AUDITED:changed") >= 6 && count(r, "STOCKPILE_USED:withdraw") >= 15;
            case 58 -> count(r, "ITEM_PRODUCED:*") >= 55
                    && count(r, "WORK_ORDER_COMPLETED:*") >= 35 && count(r, "CROP_HARVESTED:*") >= 20;
            case 59 -> count(r, "RESEARCH:*") >= 90
                    && count(r, "CODED_NOTE:*") >= 30 && count(r, "PUZZLE:*") >= 20;
            case 60 -> count(r, "DIPLOMACY:*") >= 60
                    && count(r, "MEETING_OBSERVED:*") >= 30 && count(r, "RIVALRY_WITNESSED:*") >= 15;
            case 61 -> count(r, "BOSS_RESOLVED:*") >= 45 && count(r, "BOSS:*") >= 45
                    && count(r, "BOSS_VARIANT:0") >= 3 && count(r, "BOSS_VARIANT:5") >= 4;
            case 62 -> count(r, "BUILDER_RESCUE:*") >= 12 && count(r, "FAMILY_MET:*") >= 45
                    && count(r, "GIFT_EXCHANGED:*") >= 25 && count(r, "PROPERTY_RESTORED:*") >= 18;
            case 63 -> count(r, "DISCOVERY:*") >= 450 && count(r, "BUILDER_CONTACT:*") >= 140
                    && count(r, "BOSS_RESOLVED:*") >= 50 && count(r, "STRUCTURE_CONTRIBUTION:*") >= 50
                    && r.getLong("playTicks") >= REQUIRED_PLAY_TICKS;
            case 64 -> count(r, "CARGO_DELIVERED:*") >= 1 && count(r, "TRADE:*") >= 55
                    && count(r, "SETTLEMENT_SURVEYED:*") >= 18;
            case 65 -> count(r, "CARGO_DELIVERED:*") >= 3 && count(r, "BUILDER_HELP:*") >= 25
                    && count(r, "FAMILY_MET:*") >= 55;
            case 66 -> count(r, "OBSERVATION:*") >= 45 && count(r, "MEETING_OBSERVED:*") >= 35
                    && count(r, "GIFT_EXCHANGED:*") >= 30;
            case 67 -> count(r, "CARGO_DELIVERED:*") >= 5 && count(r, "CARAVAN_WITNESSED:*") >= 30
                    && count(r, "WORLD_EVENT:*") >= 18;
            case 68 -> count(r, "CROP_HARVESTED:*") >= 30 && count(r, "HERB_GATHERED:*") >= 18
                    && count(r, "ITEM_PRODUCED:*") >= 70;
            case 69 -> count(r, "PUZZLE:*") >= 24 && count(r, "MEMORY_ANCHOR:*") >= 16
                    && count(r, "CODED_NOTE:*") >= 36 && count(r, "RESEARCH:*") >= 110;
            case 70 -> count(r, "DIPLOMACY:*") >= 75 && count(r, "MEETING_OBSERVED:*") >= 40
                    && count(r, "RIVALRY_WITNESSED:*") >= 18 && count(r, "CARGO_DELIVERED:*") >= 8;
            case 71 -> count(r, "DISCOVERY:*") >= 500 && count(r, "BUILDER_CONTACT:*") >= 160
                    && count(r, "BOSS_RESOLVED:*") >= 55 && count(r, "STRUCTURE_CONTRIBUTION:*") >= 60
                    && count(r, "CARGO_DELIVERED:*") >= 12 && r.getLong("playTicks") >= REQUIRED_PLAY_TICKS;
            default -> false;
        };
    }

    private static void increment(CompoundTag record, String key) {
        record.putInt(key, Math.min(100_000, record.getInt(key) + 1));
    }

    private static int count(CompoundTag record, String key) { return record.getInt(key); }

    public static int eventCount(ServerPlayer player, QuestEventType event, String target) {
        CompoundTag record = LivingSocietyData.get(player.getServer())
                .get(CAMPAIGN, player.getUUID().toString()).orElseGet(CompoundTag::new);
        String key = event.name() + ":" + (target == null || target.isBlank() ? "*" : target.toLowerCase(java.util.Locale.ROOT));
        return record.getInt(key);
    }

    private static void addScore(CompoundTag record, String score, int amount) {
        if (amount <= 0) return;
        record.putInt("score_" + score, Math.min(100_000, record.getInt("score_" + score) + amount));
    }

    private static String chooseEnding(CompoundTag record) {
        String[] paths = {"knowledge", "harmony", "care", "resolve", "exploration", "reflection"};
        String[] endings = {"The Legacy of Discovery", "The Legacy of Reconciliation",
                "The Legacy of Guardianship", "The Legacy of Resolve",
                "The Legacy of the Wayfarer", "The Legacy of Quiet Understanding"};
        int max = 0;
        int winner = -1;
        int ties = 0;
        for (int i = 0; i < paths.length; i++) {
            int score = record.getInt("score_" + paths[i]);
            if (score > max) { max = score; winner = i; ties = 1; }
            else if (score == max) ties++;
        }
        return winner < 0 || ties > 1 ? "The Balanced Legacy" : endings[winner];
    }

    private static void grantEndingKeepsake(ServerPlayer player, String ending) {
        java.util.List<net.minecraft.world.item.ItemStack> rewards = new java.util.ArrayList<>();
        if (ending.contains("Discovery") || ending.contains("Wayfarer")) {
            rewards.add(new net.minecraft.world.item.ItemStack(com.ancientbuilders.worldgen.ModItems.WAYFINDER_RELIC.get()));
        } else if (ending.contains("Reconciliation") || ending.contains("Quiet Understanding")) {
            rewards.add(new net.minecraft.world.item.ItemStack(com.ancientbuilders.worldgen.ModItems.MEMORY_RELIC.get()));
        } else if (ending.contains("Guardianship") || ending.contains("Resolve")) {
            rewards.add(new net.minecraft.world.item.ItemStack(com.ancientbuilders.worldgen.ModItems.WARDING_RELIC.get()));
        } else {
            rewards.add(new net.minecraft.world.item.ItemStack(com.ancientbuilders.worldgen.ModItems.MEMORY_RELIC.get()));
            rewards.add(new net.minecraft.world.item.ItemStack(com.ancientbuilders.worldgen.ModItems.WARDING_RELIC.get()));
            rewards.add(new net.minecraft.world.item.ItemStack(com.ancientbuilders.worldgen.ModItems.WAYFINDER_RELIC.get()));
        }
        for (net.minecraft.world.item.ItemStack reward : rewards) {
            if (!player.addItem(reward.copy())) player.drop(reward, false);
        }
    }

    /** A final, non-hostile gathering is materialized once the complete long-form gate is met. */
    private static void spawnFinalGathering(ServerPlayer player, CompoundTag record) {
        if (record.getBoolean("finalGatheringSpawned")) return;
        long now = player.getServer().getTickCount();
        if (now < record.getLong("finalGatheringNextAttempt")) return;
        ServerLevel level = player.serverLevel();
        UUID gathering = UUID.nameUUIDFromBytes((player.getUUID() + "|final_gathering_v5")
                .getBytes(StandardCharsets.UTF_8));
        int spawned = 0;
        java.util.Set<BlockPos> occupied = new java.util.HashSet<>();
        int[][] offsets = {
                {5, 0}, {-5, 0}, {0, 5}, {0, -5}, {6, 3}, {-6, 3}, {6, -3}, {-6, -3},
                {3, 6}, {-3, 6}, {3, -6}, {-3, -6}, {8, 0}, {-8, 0}, {0, 8}, {0, -8},
                {8, 5}, {-8, 5}, {8, -5}, {-8, -5}, {5, 8}, {-5, 8}, {5, -8}, {-5, -8}
        };
        for (int memberIndex = 0; memberIndex < 4; memberIndex++) {
            UUID builderId = UUID.nameUUIDFromBytes((gathering + "|member|" + memberIndex)
                    .getBytes(StandardCharsets.UTF_8));
            net.minecraft.world.entity.Entity alreadyPresent = level.getEntity(builderId);
            if (alreadyPresent instanceof BuilderEntity existing && existing.isAlive()) {
                occupied.add(existing.blockPosition());
                spawned++;
                continue;
            }
            BuilderEntity builder = ModEntityTypes.BUILDER.get().create(level);
            if (builder == null) continue;
            builder.setUUID(builderId);
            builder.setProfileLabel(BuilderIdentity.generatedName(builderId));
            boolean placed = false;
            for (int[] offset : offsets) {
                BlockPos requested = player.blockPosition().offset(offset[0], 0, offset[1]);
                BlockPos spawn = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, requested);
                if (!level.hasChunkAt(spawn) || occupied.contains(spawn)
                        || !level.getBlockState(spawn.below()).isSolid()
                        || !level.getBlockState(spawn).getCollisionShape(level, spawn).isEmpty()) continue;
                builder.initializeSociety(gathering, spawn,
                        BuilderOccupation.generatedFor(builderId, builder.getPersonality()));
                builder.moveTo(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D,
                        memberIndex * 90.0F, 0.0F);
                if (level.addFreshEntity(builder)) {
                    occupied.add(spawn);
                    spawned++;
                    placed = true;
                    break;
                }
            }
            if (!placed) builder.discard();
        }
        record.putInt("finalGatheringMembers", spawned);
        record.putBoolean("finalGatheringSpawned", spawned >= 4);
        record.putBoolean("finalGatheringPending", spawned < 4);
        if (spawned >= 4) {
            record.putLong("finalGatheringTick", now);
            player.sendSystemMessage(Component.literal("The long-awaited gathering is assembled nearby. The meeting is now part of your world history."));
        } else {
            // Retry when the player reaches a naturally loaded, safe open area; never force-load chunks.
            record.putLong("finalGatheringNextAttempt", now + 200L);
        }
    }

    public static int show(ServerPlayer player) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        CompoundTag record = data.get(CAMPAIGN, player.getUUID().toString()).orElseGet(CompoundTag::new);
        migrateCampaignRecord(record);
        int chapter = Math.max(0, Math.min(CHAPTERS.length, record.getInt("chapter")));
        double hours = record.getLong("playTicks") / 72_000.0D;
        player.sendSystemMessage(Component.literal("--- Main Adventure ---"));
        player.sendSystemMessage(Component.literal("Completed chapters: " + chapter + "/" + CHAPTERS.length));
        player.sendSystemMessage(Component.literal("Active play time: " + String.format(java.util.Locale.ROOT, "%.1f", hours) + "/100 hours"));
        if (chapter < CHAPTERS.length) {
            player.sendSystemMessage(Component.literal("Current journal arc: " + CHAPTERS[chapter]));
            player.sendSystemMessage(Component.literal("Continue exploring, learning, building relationships and resolving encounters. Some requirements remain deliberately undisclosed."));
        } else if (!record.getBoolean("endingRecorded") && record.getLong("playTicks") >= REQUIRED_PLAY_TICKS) {
            player.sendSystemMessage(Component.literal("The final journal decision remains open. Use /ancientbuilders story to review it."));
        } else if (!record.getBoolean("endingRecorded")) {
            player.sendSystemMessage(Component.literal("The final threshold is reached. The remaining requirement is 100 hours of active play."));
        } else {
            player.sendSystemMessage(Component.literal("Recorded conclusion: " + record.getString("ending")));
            player.sendSystemMessage(Component.literal("Final gathering members: " + record.getInt("finalGatheringMembers")));
        }
        return 1;
    }
}
