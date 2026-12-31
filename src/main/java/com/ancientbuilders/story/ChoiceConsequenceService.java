package com.ancientbuilders.story;

import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.data.model.BuilderMemoryRecord;
import com.ancientbuilders.data.model.BuilderProfileRecord;
import com.ancientbuilders.data.model.RelationshipRecord;
import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Converts one-time narrative decisions into small, persistent world consequences.
 * The decision remains descriptive data; this service never accepts commands from AI text.
 */
public final class ChoiceConsequenceService {
    private static final String LEDGER = "player_choice_ledger";
    private static final int MAX_RECORDED_CHOICES = 256;

    private ChoiceConsequenceService() {}

    /** @return true only when this source/choice pair was newly applied. */
    public static boolean apply(ServerPlayer player, String sourceId, String choiceId,
                                String scorePath, int weight) {
        if (player == null || sourceId == null || choiceId == null) return false;
        String source = safeId(sourceId, 96);
        String choice = safeId(choiceId, 48);
        String path = safePath(scorePath);
        if (source.isBlank() || choice.isBlank()) return false;
        String uniqueKey = source + "|" + choice;
        LivingSocietyData society = LivingSocietyData.get(player.getServer());
        String playerKey = player.getUUID().toString();
        CompoundTag ledger = society.get(LEDGER, playerKey).orElseGet(CompoundTag::new);
        ListTag applied = ledger.getList("applied", net.minecraft.nbt.Tag.TAG_STRING);
        for (int index = 0; index < applied.size(); index++) {
            if (uniqueKey.equals(applied.getString(index))) return false;
        }
        while (applied.size() >= MAX_RECORDED_CHOICES) applied.remove(0);
        applied.add(StringTag.valueOf(uniqueKey));
        ledger.put("applied", applied);
        ledger.putInt("choiceCount", Math.min(100_000, ledger.getInt("choiceCount") + 1));
        ledger.putInt("standing_" + path, Math.min(100_000, ledger.getInt("standing_" + path)
                + Math.max(1, Math.min(20, weight))));
        ledger.putString("lastSource", source);
        ledger.putString("lastChoice", choice);
        ledger.putLong("lastTick", player.getServer().getTickCount());
        society.put(LEDGER, playerKey, ledger);

        applyFactionInfluence(player, society, path, weight);
        applyKnownRelationshipEcho(player, path, source, choice, weight);
        return true;
    }

    private static void applyFactionInfluence(ServerPlayer player, LivingSocietyData data,
                                              String path, int rawWeight) {
        String dimension = player.serverLevel().dimension().location().toString();
        CompoundTag faction = data.list("civilization_faction").stream()
                .filter(record -> dimension.equals(record.getString("dimension")))
                .min(Comparator.comparingInt(record -> record.getInt("tension"))).orElse(null);
        if (faction == null) return;
        int amount = Math.max(1, Math.min(4, rawWeight / 2));
        faction.putInt("playerInfluence", clamp(faction.getInt("playerInfluence") + amount, 0, 100));
        switch (path) {
            case "care" -> {
                faction.putInt("playerCareStanding", clamp(faction.getInt("playerCareStanding") + amount, 0, 100));
                faction.putInt("prosperity", clamp(faction.getInt("prosperity") + 1, 0, 100));
            }
            case "harmony" -> {
                faction.putInt("playerDiplomaticStanding", clamp(faction.getInt("playerDiplomaticStanding") + amount, 0, 100));
                faction.putInt("tension", clamp(faction.getInt("tension") - 1, 0, 100));
            }
            case "knowledge" -> faction.putInt("playerKnowledgeStanding",
                    clamp(faction.getInt("playerKnowledgeStanding") + amount, 0, 100));
            case "exploration" -> faction.putInt("mappedRoutes",
                    clamp(faction.getInt("mappedRoutes") + 1, 0, 100));
            case "reflection" -> faction.putInt("recordedObservations",
                    clamp(faction.getInt("recordedObservations") + 1, 0, 100));
            case "resolve" -> faction.putInt("playerResolveStanding",
                    clamp(faction.getInt("playerResolveStanding") + amount, 0, 100));
            default -> { }
        }
        data.put("civilization_faction", dimension + "|" + faction.getString("name"), faction);
    }

    private static void applyKnownRelationshipEcho(ServerPlayer player, String path,
                                                    String source, String choice, int weight) {
        BuilderWorldData world = BuilderWorldData.get(player.getServer());
        List<RelationshipRecord> known = world.relationshipsFor(player.getUUID()).stream().limit(3).toList();
        long tick = player.getServer().getTickCount();
        for (RelationshipRecord relation : known) {
            UUID builderId = relation.firstParticipantId().equals(player.getUUID())
                    ? relation.secondParticipantId() : relation.firstParticipantId();
            BuilderProfileRecord builder = world.builder(builderId).orElse(null);
            if (builder == null) continue;
            int affinity = switch (path) {
                case "care", "harmony" -> 1;
                case "reflection", "knowledge" -> 0;
                default -> 0;
            };
            int trust = switch (path) {
                case "care", "harmony", "reflection" -> 1;
                default -> 0;
            };
            if (affinity != 0 || trust != 0) {
                world.adjustRelationship(player.getUUID(), builderId, affinity, trust,
                        relation.relationshipType(), tick);
            }
            String summary = "The player recorded a " + path + "-oriented decision in " + source
                    + " (" + choice + "). This is an observed choice, not an assumed promise.";
            world.addMemory(BuilderMemoryRecord.create(builderId, "quest_choice", summary,
                    tick, Math.min(55, 28 + weight * 2)));
        }
    }

    private static String safeId(String value, int limit) {
        String result = value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_|-]", "_");
        return result.substring(0, Math.min(limit, result.length()));
    }

    private static String safePath(String value) {
        String normalized = value == null ? "" : value.toLowerCase(Locale.ROOT).strip();
        return switch (normalized) {
            case "knowledge", "care", "harmony", "resolve", "exploration", "reflection" -> normalized;
            default -> "reflection";
        };
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
