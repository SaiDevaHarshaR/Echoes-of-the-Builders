package com.ancientbuilders.civilization;

import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.data.model.BuilderMemoryRecord;
import com.ancientbuilders.society.LivingSocietyData;
import com.ancientbuilders.simulation.BuilderPersonality;
import com.ancientbuilders.simulation.OffscreenDecisionPlanner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Bounded, saved daily autonomy for Builder residents whose entity chunks are not loaded.
 * It advances personal goals, memories and social edges only. Physical actions remain the
 * responsibility of loaded entities and are never simulated as completed off-screen.
 */
public final class OffscreenAutonomyService {
    private static final String CLOCK = "offscreen_autonomy_clock";
    private static final String RECORD = "builder_autonomy";
    private static final int MAX_RESIDENT_DECISIONS_PER_DAY = 256;
    private static final int MAX_RECENT_EVENTS = 8;

    private OffscreenAutonomyService() {}

    private record ResidentRef(String settlementKey, String factionKey, String dimension,
                               UUID residentId, String occupation) {}

    private static final class FactionActivity {
        int residents;
        int supply;
        int research;
        int diplomacy;
        int defence;
        int stewardship;
        int exploration;
    }

    public static void simulate(MinecraftServer server) {
        if (server == null) return;
        LivingSocietyData society = LivingSocietyData.get(server);
        long day = Math.max(0L, server.overworld().getDayTime() / 24_000L);
        CompoundTag clock = society.get(CLOCK, "global").orElseGet(CompoundTag::new);
        long previousDay = clock.getLong("day");
        if (day <= previousDay) return;

        BuilderWorldData world = BuilderWorldData.get(server);
        List<CompoundTag> settlements = society.list("civilization_settlement").stream()
                .sorted(Comparator.comparing(OffscreenAutonomyService::settlementSortKey)).toList();
        List<ResidentRef> residents = new ArrayList<>();
        Map<String, List<UUID>> peersBySettlement = new HashMap<>();
        for (CompoundTag settlement : settlements) {
            String dimension = settlement.getString("dimension");
            String factionKey = dimension + "|" + settlement.getString("faction");
            String settlementKey = settlementKey(settlement);
            ListTag members = settlement.getList("residentIds", Tag.TAG_COMPOUND);
            int residentCount = 0;
            for (int index = 0; index < members.size(); index++) {
                CompoundTag member = members.getCompound(index);
                if (!member.hasUUID("id")) continue;
                UUID residentId = member.getUUID("id");
                if (!isResidentOffscreen(server, dimension, residentId)) continue;
                if (world.builder(residentId).map(profile -> !profile.alive()).orElse(false)) continue;
                residents.add(new ResidentRef(settlementKey, factionKey, dimension, residentId,
                        member.getString("occupation")));
                peersBySettlement.computeIfAbsent(settlementKey, ignored -> new ArrayList<>()).add(residentId);
                residentCount++;
            }
            // Keep a single stable population snapshot for the faction's bounded effects.
            if (residentCount > 0) {
                CompoundTag population = society.get("civilization_settlement", settlementKey).orElse(settlement);
                population.putInt("offscreenResidentCount", residentCount);
                society.put("civilization_settlement", settlementKey, population);
            }
        }
        residents.sort(Comparator.comparing(ref -> ref.dimension() + "|" + ref.settlementKey() + "|" + ref.residentId()));
        peersBySettlement.values().forEach(ids -> ids.sort(Comparator.naturalOrder()));

        Map<String, FactionActivity> factionActivity = new HashMap<>();
        Map<String, Integer> settlementDecisions = new HashMap<>();
        int processed = 0;
        int start = residents.isEmpty() ? 0 : Math.floorMod(clock.getInt("cursor"), residents.size());
        int budget = Math.min(MAX_RESIDENT_DECISIONS_PER_DAY, residents.size());
        for (int offset = 0; offset < budget; offset++) {
            ResidentRef ref = residents.get((start + offset) % residents.size());
            String residentKey = ref.residentId().toString();
            CompoundTag autonomy = society.get(RECORD, residentKey).orElseGet(CompoundTag::new);
            if (autonomy.getLong("lastDecisionDay") >= day) continue;

            CompoundTag factionRecord = society.get("civilization_faction", ref.factionKey()).orElseGet(CompoundTag::new);
            OffscreenDecisionPlanner.Decision decision = OffscreenDecisionPlanner.plan(
                    server.overworld().getSeed(), ref.residentId(), day, ref.occupation(),
                    BuilderPersonality.generatedFor(ref.residentId()),
                    Math.max(0, factionRecord.getInt("supply_food")),
                    factionRecord.getInt("prosperity"), factionRecord.getInt("technology"),
                    factionRecord.getInt("tension"));

            String previousGoal = autonomy.getString("goal");
            boolean changedGoal = !decision.goal().equals(previousGoal);
            autonomy.putLong("lastDecisionDay", day);
            autonomy.putString("goal", decision.goal());
            autonomy.putString("activity", decision.activity().name());
            autonomy.putString("category", decision.category());
            autonomy.putString("reason", decision.explanation());
            autonomy.putInt("decisionCount", Math.min(1_000_000, autonomy.getInt("decisionCount") + 1));
            autonomy.putInt("goalStreakDays", changedGoal ? 1
                    : Math.min(10_000, autonomy.getInt("goalStreakDays") + 1));
            if (changedGoal) autonomy.putLong("goalStartedDay", day);
            appendHistory(autonomy, day, decision);
            society.put(RECORD, residentKey, autonomy);

            if (changedGoal) {
                world.addMemory(BuilderMemoryRecord.create(ref.residentId(), "autonomous_goal",
                        "I have been focusing on " + decision.goal().replace('_', ' ')
                                + ". " + decision.explanation(), server.getTickCount(), 20));
            }
            if (decision.hasEvent()) {
                world.addMemory(BuilderMemoryRecord.create(ref.residentId(), "offscreen_life_event",
                        decision.eventSummary(), server.getTickCount(), 16));
            }
            maybeCreatePeerInteraction(server, world, ref.residentId(),
                    peersBySettlement.getOrDefault(ref.settlementKey(), List.of()), decision, day);

            settlementDecisions.merge(ref.settlementKey(), 1, Integer::sum);
            FactionActivity activity = factionActivity.computeIfAbsent(ref.factionKey(), ignored -> new FactionActivity());
            activity.residents++;
            switch (decision.category()) {
                case "supply" -> activity.supply++;
                case "research" -> activity.research++;
                case "diplomacy" -> activity.diplomacy++;
                case "defence" -> activity.defence++;
                case "exploration" -> activity.exploration++;
                default -> activity.stewardship++;
            }
            processed++;
        }

        for (Map.Entry<String, Integer> entry : settlementDecisions.entrySet()) {
            CompoundTag settlement = society.get("civilization_settlement", entry.getKey()).orElse(null);
            if (settlement == null) continue;
            settlement.putLong("lastAutonomyDay", day);
            settlement.putInt("lastAutonomyDecisions", entry.getValue());
            settlement.putInt("totalAutonomyDecisions", Math.min(1_000_000,
                    settlement.getInt("totalAutonomyDecisions") + entry.getValue()));
            society.put("civilization_settlement", entry.getKey(), settlement);
        }
        applyFactionConsequences(society, factionActivity, day);
        clock.putLong("day", day);
        clock.putInt("cursor", residents.isEmpty() ? 0 : (start + budget) % residents.size());
        clock.putInt("lastProcessed", processed);
        clock.putBoolean("budgetReached", residents.size() > MAX_RESIDENT_DECISIONS_PER_DAY);
        clock.putLong("lastRunTick", server.getTickCount());
        society.put(CLOCK, "global", clock);
    }

    private static void applyFactionConsequences(LivingSocietyData society,
                                                 Map<String, FactionActivity> activityByFaction,
                                                 long day) {
        for (Map.Entry<String, FactionActivity> entry : activityByFaction.entrySet()) {
            FactionActivity activity = entry.getValue();
            CompoundTag faction = society.get("civilization_faction", entry.getKey()).orElse(null);
            if (faction == null) continue;
            faction.putLong("autonomyDay", day);
            faction.putInt("autonomyResidents", activity.residents);
            faction.putInt("autonomySupplyFocus", activity.supply);
            faction.putInt("autonomyResearchFocus", activity.research);
            faction.putInt("autonomyDiplomacyFocus", activity.diplomacy);
            faction.putInt("autonomyDefenceFocus", activity.defence);
            faction.putInt("autonomyStewardshipFocus", activity.stewardship);
            faction.putInt("autonomyExplorationFocus", activity.exploration);

            int meaningfulThreshold = Math.max(2, Math.min(8, activity.residents / 3));
            if (activity.research >= meaningfulThreshold && faction.getInt("technology") < 100) {
                faction.putInt("technology", Math.min(100, faction.getInt("technology") + 1));
                faction.putLong("autonomyLastResearchDay", day);
            }
            if (activity.diplomacy >= meaningfulThreshold && faction.getInt("tension") > 0) {
                faction.putInt("tension", Math.max(0, faction.getInt("tension") - 1));
                faction.putLong("autonomyLastDiplomacyDay", day);
            }
            if (activity.defence >= meaningfulThreshold) {
                faction.putInt("defence", Math.min(100, faction.getInt("defence") + 1));
                faction.putLong("autonomyLastDefenceDay", day);
            }
            if (activity.stewardship + activity.supply >= meaningfulThreshold
                    && "stable".equals(faction.getString("supplyState"))) {
                faction.putInt("prosperity", Math.min(100, faction.getInt("prosperity") + 1));
                faction.putLong("autonomyLastProsperityDay", day);
            }
            society.put("civilization_faction", entry.getKey(), faction);
        }
    }

    private static void maybeCreatePeerInteraction(MinecraftServer server, BuilderWorldData world, UUID residentId,
                                                   List<UUID> settlementResidents,
                                                   OffscreenDecisionPlanner.Decision decision,
                                                   long day) {
        if (decision.activity() != com.ancientbuilders.simulation.BuilderActivity.SOCIALIZE
                || Math.floorMod(residentId.hashCode() ^ (int) day, 5) != 0) return;
        List<UUID> possiblePeers = settlementResidents.stream()
                .filter(id -> id.compareTo(residentId) > 0)
                .filter(id -> world.builder(id).map(profile -> profile.alive()).orElse(true))
                .sorted().toList();
        if (possiblePeers.isEmpty()) return;
        long seed = server.overworld().getSeed() ^ residentId.getMostSignificantBits()
                ^ Long.rotateLeft(residentId.getLeastSignificantBits(), 7) ^ day * 0xD6E8FEB86659FD93L;
        java.util.SplittableRandom random = new java.util.SplittableRandom(seed);
        UUID peerId = possiblePeers.get(random.nextInt(possiblePeers.size()));
        boolean friendly = random.nextInt(100) < 82;
        int affinity = friendly ? 1 : -1;
        int trust = friendly ? 1 : -1;
        String relationship = friendly ? "offscreen_friendship" : "offscreen_disagreement";
        world.adjustRelationship(residentId, peerId, affinity, trust, relationship, server.getTickCount());
        String summary = friendly
                ? "I exchanged news with another resident and found common ground."
                : "I disagreed with another resident about a community matter; we left the issue open for later.";
        world.addMemory(BuilderMemoryRecord.create(residentId, "offscreen_social_event", summary,
                server.getTickCount(), friendly ? 18 : 16));
        world.addMemory(BuilderMemoryRecord.create(peerId, "offscreen_social_event", summary,
                server.getTickCount(), friendly ? 18 : 16));
    }

    private static void appendHistory(CompoundTag autonomy, long day,
                                      OffscreenDecisionPlanner.Decision decision) {
        ListTag history = autonomy.getList("recentHistory", Tag.TAG_COMPOUND);
        CompoundTag event = new CompoundTag();
        event.putLong("day", day);
        event.putString("goal", decision.goal());
        event.putString("activity", decision.activity().name());
        event.putString("category", decision.category());
        if (decision.hasEvent()) {
            event.putString("eventKind", decision.eventKind());
            event.putString("eventSummary", decision.eventSummary());
        }
        history.add(event);
        while (history.size() > MAX_RECENT_EVENTS) history.remove(0);
        autonomy.put("recentHistory", history);
    }

    private static boolean isResidentOffscreen(MinecraftServer server, String dimension, UUID residentId) {
        ResourceLocation location = ResourceLocation.tryParse(dimension);
        if (location == null) return false;
        ResourceKey<Level> dimensionKey = ResourceKey.create(Registries.DIMENSION, location);
        ServerLevel level = server.getLevel(dimensionKey);
        // A missing level is not proof that an entity is unloaded; skip stale/disabled dimensions.
        return level != null && level.getEntity(residentId) == null;
    }

    private static String settlementKey(CompoundTag settlement) {
        BlockPos center = BlockPos.of(settlement.getLong("center"));
        return settlement.getString("dimension") + "|" + center.getX() + "|" + center.getY() + "|" + center.getZ();
    }

    private static String settlementSortKey(CompoundTag settlement) {
        return settlementKey(settlement) + "|" + settlement.getString("faction");
    }

    public static int showStatus(ServerPlayer player) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String dimension = player.serverLevel().dimension().location().toString();
        List<CompoundTag> settlements = data.list("civilization_settlement").stream()
                .filter(tag -> dimension.equals(tag.getString("dimension")))
                .sorted(Comparator.comparing(OffscreenAutonomyService::settlementSortKey)).limit(8).toList();
        player.sendSystemMessage(Component.literal("--- Off-screen Resident Decisions ---"));
        if (settlements.isEmpty()) {
            player.sendSystemMessage(Component.literal("No activated settlements have residents to simulate in this realm yet."));
            return 0;
        }
        int shown = 0;
        for (CompoundTag settlement : settlements) {
            player.sendSystemMessage(Component.literal(settlement.getString("faction") + " · last processed day "
                    + settlement.getLong("lastAutonomyDay") + " · decisions "
                    + settlement.getInt("lastAutonomyDecisions")));
            ListTag members = settlement.getList("residentIds", Tag.TAG_COMPOUND);
            for (int index = 0; index < members.size() && shown < 12; index++) {
                CompoundTag member = members.getCompound(index);
                if (!member.hasUUID("id")) continue;
                CompoundTag autonomy = data.get(RECORD, member.getUUID("id").toString()).orElse(null);
                if (autonomy == null || autonomy.getLong("lastDecisionDay") <= 0L) continue;
                player.sendSystemMessage(Component.literal("  " + autonomy.getString("goal").replace('_', ' ')
                        + " · " + autonomy.getString("activity").toLowerCase(java.util.Locale.ROOT)
                        + " · day " + autonomy.getLong("lastDecisionDay")));
                shown++;
            }
        }
        player.sendSystemMessage(Component.literal("These records preserve goals and social decisions; they do not claim that unloaded entities physically moved or changed blocks."));
        return settlements.size();
    }
}
