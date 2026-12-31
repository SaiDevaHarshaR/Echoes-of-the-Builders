package com.ancientbuilders.civilization;

import com.ancientbuilders.society.LivingSocietyData;
import com.ancientbuilders.quest.QuestEventType;
import com.ancientbuilders.quest.QuestService;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Explicit, owner-aware registration for additional settlement barrels.
 * Only barrels are accepted so each registered endpoint has one unambiguous block entity.
 * Unloaded locations are never inspected, and unrelated player containers are never adopted.
 */
public final class SettlementStockpileRegistry {
    private static final int MAX_REGISTERED_PER_SETTLEMENT = 16;
    private static final double MAX_PLAYER_DISTANCE_SQUARED = 36.0D;
    private static final double MAX_SETTLEMENT_DISTANCE_SQUARED = 64.0D * 64.0D;

    private SettlementStockpileRegistry() {}

    public static int register(ServerPlayer player, BlockPos pos) {
        if (!validPlayerAndPosition(player, pos)) return 0;
        ServerLevel level = player.serverLevel();
        if (!level.hasChunkAt(pos) || !level.getBlockState(pos).is(Blocks.BARREL)
                || !(level.getBlockEntity(pos) instanceof Container)) {
            player.sendSystemMessage(Component.literal("Only a loaded vanilla barrel can be registered as a settlement stockpile."));
            return 0;
        }

        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String dimension = level.dimension().location().toString();
        CompoundSettlement nearest = nearestSettlement(data, dimension, pos);
        if (nearest == null) {
            player.sendSystemMessage(Component.literal("No activated settlement is within 64 blocks of that barrel."));
            return 0;
        }
        if (CivilizationInfrastructureService.storageSites(BlockPos.of(nearest.record().getLong("center"))).contains(pos)) {
            player.sendSystemMessage(Component.literal("That barrel is already part of the settlement's authored stockpile."));
            return 0;
        }

        String key = registryKey(dimension, pos);
        if (data.get("settlement_registered_stockpile", key).isPresent()) {
            player.sendSystemMessage(Component.literal("That barrel is already registered."));
            return 0;
        }
        for (var existing : data.list("settlement_registered_stockpile")) {
            if (dimension.equals(existing.getString("dimension")) && existing.getLong("pos") == pos.asLong()) {
                player.sendSystemMessage(Component.literal("That barrel is already assigned to another settlement."));
                return 0;
            }
        }
        long ownedCount = data.list("settlement_registered_stockpile").stream()
                .filter(record -> nearest.key().equals(record.getString("settlementKey"))).count();
        if (ownedCount >= MAX_REGISTERED_PER_SETTLEMENT) {
            player.sendSystemMessage(Component.literal("A settlement can register at most "
                    + MAX_REGISTERED_PER_SETTLEMENT + " additional barrels."));
            return 0;
        }

        var record = new net.minecraft.nbt.CompoundTag();
        record.putString("dimension", dimension);
        record.putLong("pos", pos.asLong());
        record.putString("settlementKey", nearest.key());
        record.putString("faction", nearest.record().getString("faction"));
        record.putString("owner", player.getUUID().toString());
        record.putLong("registeredAt", level.getGameTime());
        data.put("settlement_registered_stockpile", key, record);
        invalidateSettlementSurvey(data, nearest.key());
        QuestService.recordEvent(player, QuestEventType.STOCKPILE_REGISTERED, "barrel");
        player.sendSystemMessage(Component.literal("Registered barrel at " + pos.toShortString()
                + " to " + nearest.record().getString("faction") + "'s settlement stockpile."));
        player.sendSystemMessage(Component.literal("Only this barrel is included; nearby chests and containers remain private."));
        return 1;
    }

    public static int unregister(ServerPlayer player, BlockPos pos) {
        if (!validPlayerAndPosition(player, pos)) return 0;
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String dimension = player.serverLevel().dimension().location().toString();
        String key = registryKey(dimension, pos);
        var record = data.get("settlement_registered_stockpile", key).orElse(null);
        if (record == null) {
            player.sendSystemMessage(Component.literal("No registered settlement stockpile exists at that position."));
            return 0;
        }
        boolean owner = player.getUUID().toString().equals(record.getString("owner"));
        if (!owner && player.hasPermissions(2)) {
            // Operators may repair registrations after ownership changes.
        } else if (!owner) {
            player.sendSystemMessage(Component.literal("Only the registering player or a server operator can unregister this barrel."));
            return 0;
        }
        String settlementKey = record.getString("settlementKey");
        data.remove("settlement_registered_stockpile", key);
        invalidateSettlementSurvey(data, settlementKey);
        player.sendSystemMessage(Component.literal("Removed the barrel from the settlement stockpile registry. Its contents were not changed."));
        return 1;
    }

    public static List<BlockPos> positions(LivingSocietyData data, net.minecraft.nbt.CompoundTag settlement) {
        BlockPos center = BlockPos.of(settlement.getLong("center"));
        Map<Long, BlockPos> unique = new LinkedHashMap<>();
        for (BlockPos pos : CivilizationInfrastructureService.storageSites(center)) unique.put(pos.asLong(), pos);
        String dimension = settlement.getString("dimension");
        String settlementKey = CivilizationSettlementLogisticsService.recordKey(settlement);
        for (var record : data.list("settlement_registered_stockpile")) {
            if (!dimension.equals(record.getString("dimension"))
                    || !settlementKey.equals(record.getString("settlementKey"))) continue;
            BlockPos pos = BlockPos.of(record.getLong("pos"));
            unique.putIfAbsent(pos.asLong(), pos);
        }
        return unique.values().stream().sorted(Comparator.comparingLong(BlockPos::asLong)).toList();
    }

    public static List<StockpileContainer> containers(ServerLevel level, LivingSocietyData data,
                                                       net.minecraft.nbt.CompoundTag settlement) {
        if (level == null || data == null || settlement == null) return List.of();
        String dimension = level.dimension().location().toString();
        if (!dimension.equals(settlement.getString("dimension"))) return List.of();
        pruneInvalidLoaded(level, data, settlement);
        List<StockpileContainer> result = new ArrayList<>();
        for (BlockPos pos : positions(data, settlement)) {
            if (!level.hasChunkAt(pos) || !level.getBlockState(pos).is(Blocks.BARREL)) continue;
            if (level.getBlockEntity(pos) instanceof Container container) {
                result.add(new StockpileContainer(pos, container));
            }
        }
        result.sort(Comparator.comparingLong(ref -> ref.pos().asLong()));
        return List.copyOf(result);
    }

    /**
     * Removes registered endpoints that have been broken or replaced while their chunk is loaded.
     * Unloaded endpoints are retained and force the caller to keep its physical snapshot stale.
     */
    public static int pruneInvalidLoaded(ServerLevel level, LivingSocietyData data,
                                         net.minecraft.nbt.CompoundTag settlement) {
        if (level == null || data == null || settlement == null) return 0;
        String dimension = level.dimension().location().toString();
        String settlementKey = CivilizationSettlementLogisticsService.recordKey(settlement);
        List<String> removals = new ArrayList<>();
        for (var record : data.list("settlement_registered_stockpile")) {
            if (!dimension.equals(record.getString("dimension"))
                    || !settlementKey.equals(record.getString("settlementKey"))) continue;
            BlockPos pos = BlockPos.of(record.getLong("pos"));
            if (!level.hasChunkAt(pos)) continue;
            if (!level.getBlockState(pos).is(Blocks.BARREL)
                    || !(level.getBlockEntity(pos) instanceof Container)) {
                removals.add(registryKey(dimension, pos));
            }
        }
        for (String key : removals) data.remove("settlement_registered_stockpile", key);
        if (!removals.isEmpty()) invalidateSettlementSurvey(data, settlementKey);
        return removals.size();
    }

    /** Immediately revokes a registered barrel when its block-break event fires. */
    public static boolean onBlockBroken(ServerLevel level, BlockPos pos) {
        if (level == null || pos == null) return false;
        LivingSocietyData data = LivingSocietyData.get(level.getServer());
        String dimension = level.dimension().location().toString();
        String key = registryKey(dimension, pos);
        var record = data.get("settlement_registered_stockpile", key).orElse(null);
        if (record == null) return false;
        String settlementKey = record.getString("settlementKey");
        data.remove("settlement_registered_stockpile", key);
        invalidateSettlementSurvey(data, settlementKey);
        return true;
    }

    public static int registeredCount(LivingSocietyData data, net.minecraft.nbt.CompoundTag settlement) {
        String settlementKey = CivilizationSettlementLogisticsService.recordKey(settlement);
        return (int) data.list("settlement_registered_stockpile").stream()
                .filter(record -> settlementKey.equals(record.getString("settlementKey"))).count();
    }

    /** Force a fresh loaded-chunk survey after registry membership changes. */
    static void invalidateSettlementSurvey(LivingSocietyData data, String settlementKey) {
        if (settlementKey == null || settlementKey.isBlank()) return;
        data.get("civilization_settlement", settlementKey).ifPresent(settlement -> {
            settlement.putBoolean("infrastructureSurveyComplete", false);
            settlement.putBoolean("infrastructureSurveyPartial", false);
            settlement.putBoolean("physicalStockSnapshotStale", true);
            settlement.putInt("registeredStockpileCount", registeredCount(data, settlement));
            settlement.putLong("infrastructureNextAttemptTick", 0L);
            data.put("civilization_settlement", settlementKey, settlement);
        });
    }

    private static CompoundSettlement nearestSettlement(LivingSocietyData data, String dimension, BlockPos pos) {
        CompoundSettlement best = null;
        double bestDistance = MAX_SETTLEMENT_DISTANCE_SQUARED + 1.0D;
        for (var settlement : data.list("civilization_settlement")) {
            if (!dimension.equals(settlement.getString("dimension"))) continue;
            BlockPos center = BlockPos.of(settlement.getLong("center"));
            double distance = center.distSqr(pos);
            if (distance > MAX_SETTLEMENT_DISTANCE_SQUARED || distance >= bestDistance) continue;
            bestDistance = distance;
            best = new CompoundSettlement(CivilizationSettlementLogisticsService.recordKey(settlement), settlement);
        }
        return best;
    }

    private static boolean validPlayerAndPosition(ServerPlayer player, BlockPos pos) {
        if (player == null || player.getServer() == null || player.level().isClientSide || pos == null) return false;
        if (player.blockPosition().distSqr(pos) > MAX_PLAYER_DISTANCE_SQUARED) {
            player.sendSystemMessage(Component.literal("Stand within six blocks of the barrel to change its registration."));
            return false;
        }
        return true;
    }

    private static String registryKey(String dimension, BlockPos pos) {
        return dimension + "|" + Long.toUnsignedString(pos.asLong());
    }

    public record StockpileContainer(BlockPos pos, Container container) {}
    private record CompoundSettlement(String key, net.minecraft.nbt.CompoundTag record) {}
}
