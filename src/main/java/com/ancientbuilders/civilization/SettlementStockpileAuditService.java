package com.ancientbuilders.civilization;

import com.ancientbuilders.quest.QuestEventType;
import com.ancientbuilders.quest.QuestService;
import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.lang.ref.WeakReference;

/**
 * Low-frequency, round-robin audit of designated physical stockpiles.
 * All registered positions must be naturally loaded before a snapshot is replaced. This catches
 * hopper and other external inventory changes without pretending an unloaded barrel is empty.
 */
public final class SettlementStockpileAuditService {
    private static final String CLOCK = "stockpile_audit_clock";
    private static final String SNAPSHOT = "settlement_stockpile_snapshot";
    private static final String GLOBAL = "global";
    private static final long AUDIT_INTERVAL_TICKS = 200L;
    private static final double WITNESS_DISTANCE_SQUARED = 36.0D * 36.0D;
    // Server tick counters restart with a new world/server session. Keep identity only at runtime.
    private static WeakReference<MinecraftServer> activeServer = new WeakReference<>(null);

    private SettlementStockpileAuditService() {}

    public static void simulate(MinecraftServer server, LivingSocietyData data) {
        if (server == null || data == null || server.getTickCount() < 1) return;
        long now = server.getTickCount();
        CompoundTag clock = data.get(CLOCK, GLOBAL).orElseGet(CompoundTag::new);
        // Persisted server tick values cannot be compared across a reopened world session.
        // Reset only the audit scheduler; the last complete physical stock snapshot is retained.
        boolean newSession = activeServer.get() != server;
        if (newSession) {
            activeServer = new WeakReference<>(server);
            clock.putLong("lastAuditTick", -AUDIT_INTERVAL_TICKS);
            clock.putInt("cursor", 0);
            data.put(CLOCK, GLOBAL, clock);
        }
        if (!StockpileAuditClockPolicy.isDue(now, clock.getLong("lastAuditTick"),
                AUDIT_INTERVAL_TICKS, newSession)) return;

        List<CompoundTag> settlements = data.list("civilization_settlement").stream()
                .sorted(Comparator.comparing(CivilizationSettlementLogisticsService::recordKey)).toList();
        if (settlements.isEmpty()) {
            clock.putLong("lastAuditTick", now);
            clock.putInt("cursor", 0);
            data.put(CLOCK, GLOBAL, clock);
            return;
        }

        int start = Math.floorMod(clock.getInt("cursor"), settlements.size());
        for (int offset = 0; offset < settlements.size(); offset++) {
            int index = (start + offset) % settlements.size();
            CompoundTag settlement = settlements.get(index);
            ServerLevel level = findLoadedLevel(server, settlement.getString("dimension"));
            if (level == null) continue;

            String settlementKey = CivilizationSettlementLogisticsService.recordKey(settlement);
            int removed = SettlementStockpileRegistry.pruneInvalidLoaded(level, data, settlement);
            settlement = data.get("civilization_settlement", settlementKey).orElse(settlement);
            List<BlockPos> positions = SettlementStockpileRegistry.positions(data, settlement);
            List<StockpileSnapshotPlanner.StackSample> samples = new ArrayList<>();
            boolean complete = true;
            for (BlockPos pos : positions) {
                if (!level.hasChunkAt(pos)) {
                    complete = false;
                    continue;
                }
                if (!level.getBlockState(pos).is(Blocks.BARREL)
                        || !(level.getBlockEntity(pos) instanceof Container container)) continue;
                for (int slot = 0; slot < container.getContainerSize(); slot++) {
                    ItemStack stack = container.getItem(slot);
                    if (stack.isEmpty()) continue;
                    var itemKey = BuiltInRegistries.ITEM.getKey(stack.getItem());
                    if (itemKey == null) continue;
                    samples.add(new StockpileSnapshotPlanner.StackSample(itemKey.toString(), stack.getCount(),
                            CivilizationInfrastructureService.classifyResource(stack)));
                }
            }

            settlement.putLong("physicalStockLastAuditAttemptTick", now);
            settlement.putInt("registeredStockpileCount", SettlementStockpileRegistry.registeredCount(data, settlement));
            if (!complete) {
                settlement.putBoolean("physicalStockSnapshotStale", true);
                data.put("civilization_settlement", settlementKey, settlement);
                advanceClock(data, clock, now, (index + 1) % settlements.size(), settlementKey, false);
                return;
            }

            StockpileSnapshotPlanner.Snapshot result = StockpileSnapshotPlanner.build(samples);
            boolean changed = recordCompleteSnapshot(data, settlementKey, settlement, result, now, removed);
            if (changed) {
                CompoundTag prior = data.get(SNAPSHOT, settlementKey).orElseGet(CompoundTag::new);
                if (!prior.getString("previousFingerprint").isBlank()) {
                    notifyWitnesses(level, BlockPos.of(settlement.getLong("center")), settlementKey);
                }
            }
            advanceClock(data, clock, now, (index + 1) % settlements.size(), settlementKey, changed);
            return;
        }

        // No settlement's dimension was naturally loaded. Do not repeatedly scan every tick.
        clock.putLong("lastAuditTick", now);
        data.put(CLOCK, GLOBAL, clock);
    }

    /**
     * Writes one complete physical observation through the same revision/fingerprint path used by
     * scheduled audits. Player transfers can refresh the display immediately without waiting for
     * the next 200-tick audit interval.
     */
    public static boolean recordCompleteSnapshot(LivingSocietyData data, String settlementKey,
                                                  CompoundTag settlement,
                                                  StockpileSnapshotPlanner.Snapshot result,
                                                  long observedTick, int invalidRegistrationsPruned) {
        if (data == null || settlementKey == null || settlementKey.isBlank()
                || settlement == null || result == null || observedTick < 0) return false;
        CompoundTag prior = data.get(SNAPSHOT, settlementKey).orElseGet(CompoundTag::new);
        String previousFingerprint = prior.getString("fingerprint");
        boolean changed = !result.fingerprint().equals(previousFingerprint);
        long revision = Math.max(0L, prior.getLong("revision"));
        if (changed) revision = Math.min(1_000_000_000L, revision + 1L);

        settlement.putInt("physical_food", result.food());
        settlement.putInt("physical_timber", result.timber());
        settlement.putInt("physical_stone", result.stone());
        settlement.putInt("physical_metal", result.metal());
        settlement.putInt("physical_arcane", result.arcane());
        settlement.putInt("physicalStockStackCount", result.stackCount());
        settlement.putInt("physicalStockTotalItems", result.totalItems());
        settlement.putBoolean("physicalStockSnapshotStale", false);
        settlement.putLong("physicalStockSnapshotTick", observedTick);
        settlement.putLong("physicalStockSnapshotRevision", revision);
        data.put("civilization_settlement", settlementKey, settlement);

        CompoundTag snapshot = new CompoundTag();
        snapshot.putString("fingerprint", result.fingerprint());
        snapshot.putString("previousFingerprint", previousFingerprint);
        snapshot.putLong("revision", revision);
        snapshot.putLong("lastAuditTick", observedTick);
        snapshot.putInt("stackCount", result.stackCount());
        snapshot.putInt("totalItems", result.totalItems());
        snapshot.putBoolean("changed", changed);
        snapshot.putInt("invalidRegistrationsPruned", Math.max(0, invalidRegistrationsPruned));
        data.put(SNAPSHOT, settlementKey, snapshot);
        return changed;
    }

    public static int showStatus(ServerPlayer player) {
        if (player == null || player.getServer() == null) return 0;
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String dimension = player.serverLevel().dimension().location().toString();
        int shown = 0;
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal("--- Physical Stockpile Audit ---"));
        for (CompoundTag settlement : data.list("civilization_settlement")) {
            if (!dimension.equals(settlement.getString("dimension"))) continue;
            String key = CivilizationSettlementLogisticsService.recordKey(settlement);
            CompoundTag snapshot = data.get(SNAPSHOT, key).orElseGet(CompoundTag::new);
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    settlement.getString("faction") + " · "
                            + (settlement.getBoolean("physicalStockSnapshotStale") ? "STALE / PARTIAL" : "current")
                            + " · revision " + snapshot.getLong("revision")
                            + " · stacks " + snapshot.getInt("stackCount")
                            + " · items " + snapshot.getInt("totalItems")
                            + " · last audit tick " + snapshot.getLong("lastAuditTick")));
            shown++;
        }
        if (shown == 0) player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "No settlement stockpile is registered in this dimension."));
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Audits observe designated physical barrels only; they do not change faction reserves or caravan cargo."));
        return shown;
    }

    private static void notifyWitnesses(ServerLevel level, BlockPos center, String settlementKey) {
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            if (player.serverLevel() != level || player.blockPosition().distSqr(center) > WITNESS_DISTANCE_SQUARED) continue;
            QuestService.recordEvent(player, QuestEventType.STOCKPILE_AUDITED, "changed");
        }
    }

    private static void advanceClock(LivingSocietyData data, CompoundTag clock, long now,
                                     int cursor, String settlementKey, boolean changed) {
        clock.putLong("lastAuditTick", now);
        clock.putInt("cursor", cursor);
        clock.putString("lastSettlement", settlementKey);
        clock.putBoolean("lastSnapshotChanged", changed);
        data.put(CLOCK, GLOBAL, clock);
    }

    private static ServerLevel findLoadedLevel(MinecraftServer server, String dimension) {
        ResourceLocation location = ResourceLocation.tryParse(dimension);
        if (location == null) return null;
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, location);
        return server.getLevel(key);
    }
}
