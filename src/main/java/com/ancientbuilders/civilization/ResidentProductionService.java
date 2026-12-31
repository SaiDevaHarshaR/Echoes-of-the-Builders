package com.ancientbuilders.civilization;

import com.ancientbuilders.entity.BuilderEntity;
import com.ancientbuilders.quest.QuestEventType;
import com.ancientbuilders.quest.QuestService;
import com.ancientbuilders.simulation.ResidentProductionPlanner;
import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import java.util.Map;

/**
 * Executes small, bounded vanilla production recipes against one real settlement barrel at a time.
 * Inputs and outputs are committed to a single block entity in one server-thread operation; no
 * abstract reserve ledger is altered and no item is created without consuming its recipe inputs.
 */
public final class ResidentProductionService {
    private static final long PRODUCTION_COOLDOWN_TICKS = 1_200L;
    private static final int MAX_BATCHES_PER_BUILDER_DAY = 6;
    private static final double MAX_SETTLEMENT_DISTANCE_SQUARED = 112.0D * 112.0D;

    private ResidentProductionService() {}

    public static boolean tryProduce(BuilderEntity builder, String occupation, BlockPos stationPos) {
        if (builder == null || !(builder.level() instanceof ServerLevel level) || stationPos == null
                || !level.hasChunkAt(stationPos)) return false;
        ResidentProductionPlanner.Recipe recipe = ResidentProductionPlanner.recipeFor(occupation).orElse(null);
        if (recipe == null || !stationMatches(level, stationPos, recipe.stationId())) return false;

        long now = level.getGameTime();
        long day = Math.max(0L, level.getDayTime() / 24_000L);
        LivingSocietyData data = LivingSocietyData.get(level.getServer());
        String builderKey = builder.getUUID().toString();
        var productionRecord = data.get("builder_production", builderKey).orElseGet(net.minecraft.nbt.CompoundTag::new);
        if (productionRecord.getLong("productionDay") != day) {
            productionRecord.putLong("productionDay", day);
            productionRecord.putInt("batchesToday", 0);
        }
        // A PREPARED batch is reconciled against the exact barrel before another recipe may run.
        // If the saved inventory is at the planned after-state, its SavedData counters are replayed
        // idempotently from the journal; a mixed state blocks that Builder at this worksite.
        if (!resolvePendingProduction(builder, data, level)) return false;
        productionRecord = data.get("builder_production", builderKey).orElse(productionRecord);
        if (productionRecord.getLong("productionDay") != day) {
            productionRecord.putLong("productionDay", day);
            productionRecord.putInt("batchesToday", 0);
        }
        if (!ResidentProductionPlanner.mayRunBatch(now, productionRecord.getLong("lastProductionTick"),
                productionRecord.getBoolean("hasProduced"), productionRecord.getInt("batchesToday"),
                PRODUCTION_COOLDOWN_TICKS, MAX_BATCHES_PER_BUILDER_DAY)) return false;

        // Retire only old terminal journal pairs before reserving capacity for the next batch.
        pruneProductionJournal(data);

        net.minecraft.nbt.CompoundTag settlement = nearestSettlement(data, level, stationPos);
        if (settlement == null) return false;
        String settlementKey = CivilizationSettlementLogisticsService.recordKey(settlement);
        for (SettlementStockpileRegistry.StockpileContainer ref
                : SettlementStockpileRegistry.containers(level, data, settlement)) {
            ProductionPlan plan = planCraftInSingleContainer(ref.container(), recipe);
            if (plan == null) continue;

            net.minecraft.nbt.CompoundTag builderAfter = productionRecord.copy();
            builderAfter.putLong("productionDay", day);
            builderAfter.putLong("lastProductionTick", now);
            builderAfter.putBoolean("hasProduced", true);
            builderAfter.putLong("lastProductionDay", day);
            builderAfter.putInt("batchesToday", Math.min(MAX_BATCHES_PER_BUILDER_DAY,
                    builderAfter.getInt("batchesToday") + 1));
            builderAfter.putInt("totalBatches", Math.min(1_000_000,
                    builderAfter.getInt("totalBatches") + 1));
            builderAfter.putString("lastOccupation", occupation.toLowerCase(Locale.ROOT));
            builderAfter.putString("lastOutput", recipe.outputItemId());
            builderAfter.putLong("lastStation", stationPos.asLong());
            builderAfter.putString("lastDimension", level.dimension().location().toString());

            net.minecraft.nbt.CompoundTag journal = createProductionJournal(builder, level, settlementKey,
                    stationPos, ref.pos(), occupation, recipe, now, day, plan, builderAfter);
            String journalId = journal.getString("journalId");

            // Reserve every SavedData slot needed by this operation before touching the barrel.
            // A full bounded map must fail closed rather than allow an unjournalled item mutation.
            int requiredNewRecords = 2;
            if (!data.contains("builder_production", builderKey)) requiredNewRecords++;
            if (!data.contains("settlement_physical_production", settlementKey)) requiredNewRecords++;
            if (!data.canFitNewRecords(requiredNewRecords)
                    || !data.canPut("builder_production", builderKey)
                    || !data.canPut("settlement_physical_production", settlementKey)) return false;

            net.minecraft.nbt.CompoundTag appliedMarker = new net.minecraft.nbt.CompoundTag();
            appliedMarker.putString("status", "PREPARED");
            appliedMarker.putString("settlementKey", settlementKey);
            appliedMarker.putString("builderUuid", builderKey);
            appliedMarker.putString("outputItem", recipe.outputItemId());
            appliedMarker.putLong("day", day);
            if (!data.putIfAbsent("settlement_production_applied", journalId, appliedMarker)) return false;
            if (!data.putIfAbsent("builder_production_journal", journalId, journal)) {
                data.remove("settlement_production_applied", journalId);
                return false;
            }

            applyProductionPlan(ref.container(), plan);
            boolean builderSaved = data.put("builder_production", builderKey, builderAfter);
            boolean settlementSaved = recordSettlementProduction(data, settlementKey, recipe, now, day, journalId);
            settlement.putBoolean("physicalStockSnapshotStale", true);
            data.put("civilization_settlement", settlementKey, settlement);
            journal.putString("status", builderSaved && settlementSaved ? "COMMITTED" : "REVIEW_REQUIRED");
            journal.putLong("completedTick", now);
            journal.putString("builderProgressSave", builderSaved ? "saved" : "needs_review");
            journal.putString("settlementLedgerSave", settlementSaved ? "saved" : "needs_review");
            data.put("builder_production_journal", journalId, journal);
            pruneProductionJournal(data);

            notifyWitnesses(level, ref.pos(), recipe);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                    stationPos.getX() + 0.5D, stationPos.getY() + 1.0D, stationPos.getZ() + 0.5D,
                    4, 0.18D, 0.14D, 0.18D, 0.01D);
            return true;
        }
        return false;
    }

    private static boolean recordSettlementProduction(LivingSocietyData data, String settlementKey,
                                                        ResidentProductionPlanner.Recipe recipe,
                                                        long now, long day, String journalId) {
        // Reserve the idempotency marker before the barrel changes. Updating this marker and the
        // aggregate ledger in the same SavedData object prevents replay from incrementing twice.
        net.minecraft.nbt.CompoundTag applied = data.get("settlement_production_applied", journalId).orElse(null);
        if (applied == null) return false;
        String markerStatus = applied.getString("status");
        if ("APPLIED".equals(markerStatus)) return true;
        if (!"PREPARED".equals(markerStatus)) return false;

        net.minecraft.nbt.CompoundTag ledger = data.get("settlement_physical_production", settlementKey)
                .orElseGet(net.minecraft.nbt.CompoundTag::new);
        if (!data.canPut("settlement_physical_production", settlementKey)) return false;
        if (ledger.getLong("day") != day) ledger.putInt("batchesToday", 0);
        ledger.putLong("day", day);
        ledger.putInt("batchesToday", Math.min(10_000, ledger.getInt("batchesToday") + 1));
        ledger.putInt("totalBatches", Math.min(1_000_000, ledger.getInt("totalBatches") + 1));
        ledger.putString("lastOccupation", recipe.occupation());
        ledger.putString("lastOutput", recipe.outputItemId());
        ledger.putLong("lastProductionTick", now);
        net.minecraft.nbt.CompoundTag roles = ledger.getCompound("roles");
        net.minecraft.nbt.CompoundTag role = roles.getCompound(recipe.occupation());
        if (role.getLong("day") != day) role.putInt("today", 0);
        role.putLong("day", day);
        role.putInt("today", Math.min(1_000, role.getInt("today") + 1));
        role.putInt("total", Math.min(1_000_000, role.getInt("total") + 1));
        roles.put(recipe.occupation(), role);
        ledger.put("roles", roles);
        if (!data.put("settlement_physical_production", settlementKey, ledger)) return false;
        applied.putString("status", "APPLIED");
        applied.putString("occupation", recipe.occupation());
        applied.putLong("appliedTick", now);
        return data.put("settlement_production_applied", journalId, applied);
    }

    private static net.minecraft.nbt.CompoundTag createProductionJournal(
            BuilderEntity builder, ServerLevel level, String settlementKey, BlockPos stationPos,
            BlockPos stockpilePos, String occupation, ResidentProductionPlanner.Recipe recipe, long now, long day,
            ProductionPlan plan, net.minecraft.nbt.CompoundTag builderAfter) {
        net.minecraft.nbt.CompoundTag record = new net.minecraft.nbt.CompoundTag();
        String journalId = UUID.randomUUID().toString();
        record.putString("journalId", journalId);
        record.putString("status", "PREPARED");
        record.putString("builderUuid", builder.getUUID().toString());
        record.putString("dimension", level.dimension().location().toString());
        record.putString("settlementKey", settlementKey);
        record.putLong("stationPos", stationPos.asLong());
        record.putLong("stockpilePos", stockpilePos.asLong());
        record.putString("occupation", occupation.toLowerCase(Locale.ROOT));
        record.putString("outputItem", recipe.outputItemId());
        record.putInt("outputCount", recipe.outputCount());
        record.putLong("createdTick", now);
        record.putLong("productionDay", day);
        record.putString("inventoryBefore", fingerprint(plan.before()));
        record.putString("inventoryAfter", fingerprint(plan.after()));
        record.put("builderProductionAfter", builderAfter.copy());
        return record;
    }

    private static boolean resolvePendingProduction(BuilderEntity builder, LivingSocietyData data,
                                                    ServerLevel currentLevel) {
        String builderUuid = builder.getUUID().toString();
        boolean recovered = false;
        for (net.minecraft.nbt.CompoundTag record : data.list("builder_production_journal")) {
            if (!builderUuid.equals(record.getString("builderUuid"))) continue;
            String status = record.getString("status");
            if ("REVIEW_REQUIRED".equals(status)) return false;
            if (!"PREPARED".equals(status)) continue;

            net.minecraft.resources.ResourceLocation dimensionId = net.minecraft.resources.ResourceLocation.tryParse(
                    record.getString("dimension"));
            if (dimensionId == null) return false;
            net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimensionKey =
                    net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, dimensionId);
            ServerLevel transactionLevel = currentLevel.getServer().getLevel(dimensionKey);
            if (transactionLevel == null) return false;
            BlockPos stockpilePos = BlockPos.of(record.getLong("stockpilePos"));
            if (!transactionLevel.hasChunkAt(stockpilePos)
                    || !(transactionLevel.getBlockEntity(stockpilePos) instanceof Container container)) return false;

            InventoryMutationJournalPolicy.Resolution resolution = InventoryMutationJournalPolicy.classify(
                    fingerprint(copyContainer(container)), record.getString("inventoryBefore"),
                    record.getString("inventoryAfter"));
            switch (resolution) {
                case UNCHANGED -> {
                    record.putString("status", "ABORTED_UNCHANGED");
                    net.minecraft.nbt.CompoundTag marker = data.get("settlement_production_applied",
                            record.getString("journalId")).orElseGet(net.minecraft.nbt.CompoundTag::new);
                    marker.putString("status", "ABORTED");
                    data.put("settlement_production_applied", record.getString("journalId"), marker);
                }
                case APPLIED -> {
                    net.minecraft.nbt.CompoundTag builderAfter = record.getCompound("builderProductionAfter");
                    ResidentProductionPlanner.Recipe recipe = ResidentProductionPlanner.recipeFor(
                            record.getString("occupation")).orElse(null);
                    if (recipe == null) {
                        record.putString("status", "REVIEW_REQUIRED");
                        record.putString("recoveryResolution", "MISSING_RECIPE_DEFINITION");
                        data.put("builder_production_journal", record.getString("journalId"), record);
                        return false;
                    }
                    if (!data.put("builder_production", builderUuid, builderAfter)) {
                        record.putString("status", "REVIEW_REQUIRED");
                        record.putString("recoveryResolution", "BUILDER_PROGRESS_CAPACITY");
                        data.put("builder_production_journal", record.getString("journalId"), record);
                        return false;
                    }
                    if (!recordSettlementProduction(data, record.getString("settlementKey"), recipe,
                            record.getLong("createdTick"), record.getLong("productionDay"),
                            record.getString("journalId"))) {
                        record.putString("status", "REVIEW_REQUIRED");
                        record.putString("recoveryResolution", "SETTLEMENT_LEDGER_CAPACITY_OR_MARKER");
                        data.put("builder_production_journal", record.getString("journalId"), record);
                        return false;
                    }
                    net.minecraft.nbt.CompoundTag settlement = data.get("civilization_settlement",
                            record.getString("settlementKey")).orElseGet(net.minecraft.nbt.CompoundTag::new);
                    settlement.putBoolean("physicalStockSnapshotStale", true);
                    data.put("civilization_settlement", record.getString("settlementKey"), settlement);
                    record.putString("status", "RECOVERED_COMMITTED");
                    record.putLong("recoveredTick", transactionLevel.getGameTime());
                    data.put("builder_production_journal", record.getString("journalId"), record);
                    recovered = true;
                }
                case REVIEW_REQUIRED -> {
                    record.putString("status", "REVIEW_REQUIRED");
                    net.minecraft.nbt.CompoundTag marker = data.get("settlement_production_applied",
                            record.getString("journalId")).orElseGet(net.minecraft.nbt.CompoundTag::new);
                    marker.putString("status", "REVIEW_REQUIRED");
                    data.put("settlement_production_applied", record.getString("journalId"), marker);
                }
                case WAITING_FOR_CONTAINER -> { return false; }
            }
            record.putString("recoveryResolution", resolution.name());
            record.putLong("lastRecoveryCheckTick", transactionLevel.getGameTime());
            data.put("builder_production_journal", record.getString("journalId"), record);
            if (InventoryMutationJournalPolicy.blocksMutation(resolution)) return false;
        }
        return !recovered;
    }

    private static void pruneProductionJournal(LivingSocietyData data) {
        List<net.minecraft.nbt.CompoundTag> records = data.list("builder_production_journal").stream()
                .sorted(java.util.Comparator.comparingLong(record -> record.getLong("createdTick"))).toList();
        int excess = records.size() - 512;
        if (excess <= 0) return;
        for (net.minecraft.nbt.CompoundTag record : records) {
            if (excess <= 0) break;
            String status = record.getString("status");
            if (!"COMMITTED".equals(status) && !"RECOVERED_COMMITTED".equals(status)
                    && !"ABORTED_UNCHANGED".equals(status) && !"MANUALLY_REVIEWED".equals(status)) continue;
            String journalId = record.getString("journalId");
            data.remove("builder_production_journal", journalId);
            data.remove("settlement_production_applied", journalId);
            excess--;
        }
    }

    private static List<ItemStack> copyContainer(Container container) {
        List<ItemStack> result = new ArrayList<>(container.getContainerSize());
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            result.add(container.getItem(slot).copy());
        }
        return List.copyOf(result);
    }

    private static String fingerprint(List<ItemStack> slots) {
        StringBuilder canonical = new StringBuilder(slots.size() * 48);
        for (int index = 0; index < slots.size(); index++) {
            ItemStack stack = slots.get(index);
            canonical.append(index).append('|');
            if (stack.isEmpty()) canonical.append("empty");
            else {
                ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
                canonical.append(key == null ? "unknown" : key.toString()).append('|')
                        .append(stack.getCount()).append('|').append(stack.getComponents().hashCode());
            }
            canonical.append(';');
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(canonical.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is required by the Java runtime", impossible);
        }
    }

    private static void applyProductionPlan(Container container, ProductionPlan plan) {
        for (int slot = 0; slot < plan.after().size(); slot++) {
            container.setItem(slot, plan.after().get(slot).copy());
        }
        container.setChanged();
    }

    private record ProductionPlan(List<ItemStack> before, List<ItemStack> after) {
        private ProductionPlan {
            before = before.stream().map(ItemStack::copy).toList();
            after = after.stream().map(ItemStack::copy).toList();
        }
    }

    private static boolean stationMatches(ServerLevel level, BlockPos pos, String stationId) {
        ResourceLocation actual = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
        return actual != null && actual.toString().equals(stationId);
    }

    private static net.minecraft.nbt.CompoundTag nearestSettlement(LivingSocietyData data,
                                                                    ServerLevel level, BlockPos pos) {
        String dimension = level.dimension().location().toString();
        net.minecraft.nbt.CompoundTag nearest = null;
        double best = MAX_SETTLEMENT_DISTANCE_SQUARED + 1.0D;
        for (var settlement : data.list("civilization_settlement")) {
            if (!dimension.equals(settlement.getString("dimension"))) continue;
            BlockPos center = BlockPos.of(settlement.getLong("center"));
            double distance = center.distSqr(pos);
            if (distance > MAX_SETTLEMENT_DISTANCE_SQUARED || distance >= best) continue;
            best = distance;
            nearest = settlement;
        }
        return nearest;
    }

    private static ProductionPlan planCraftInSingleContainer(Container container,
                                                               ResidentProductionPlanner.Recipe recipe) {
        int size = container.getContainerSize();
        List<ItemStack> before = new ArrayList<>(size);
        Map<String, Integer> available = new HashMap<>();
        for (int slot = 0; slot < size; slot++) {
            ItemStack stack = container.getItem(slot);
            before.add(stack.copy());
            if (!stack.isEmpty()) {
                ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
                if (key != null) available.merge(key.toString(), stack.getCount(), Integer::sum);
            }
        }
        Item outputItem = item(recipe.outputItemId());
        if (outputItem == null || outputItem == net.minecraft.world.item.Items.AIR) return null;
        ItemStack output = new ItemStack(outputItem, recipe.outputCount());
        // Work on a private copy first: ingredients that are fully consumed free real slots for
        // the output, so capacity is measured after the proposed input deductions.
        List<ItemStack> after = new ArrayList<>(before.size());
        for (ItemStack stack : before) after.add(stack.copy());
        for (ResidentProductionPlanner.Ingredient ingredient : recipe.ingredients()) {
            int remaining = ingredient.count();
            for (int slot = 0; slot < after.size() && remaining > 0; slot++) {
                ItemStack stack = after.get(slot);
                if (stack.isEmpty() || !itemId(stack).equals(ingredient.itemId())) continue;
                int take = Math.min(stack.getCount(), remaining);
                stack.shrink(take);
                if (stack.isEmpty()) after.set(slot, ItemStack.EMPTY);
                remaining -= take;
            }
            if (remaining > 0) return null;
        }
        int outputCapacity = capacityFor(after, output, container.getMaxStackSize());
        if (!ResidentProductionPlanner.canProduce(recipe, available, outputCapacity)) return null;

        ItemStack pending = output.copy();
        for (int slot = 0; slot < after.size() && !pending.isEmpty(); slot++) {
            ItemStack stored = after.get(slot);
            if (stored.isEmpty() || !ItemStack.isSameItemSameComponents(stored, pending)) continue;
            int capacity = Math.min(stored.getMaxStackSize(), container.getMaxStackSize()) - stored.getCount();
            int placed = Math.min(Math.max(0, capacity), pending.getCount());
            if (placed <= 0) continue;
            stored.grow(placed);
            pending.shrink(placed);
        }
        for (int slot = 0; slot < after.size() && !pending.isEmpty(); slot++) {
            if (!after.get(slot).isEmpty() || !container.canPlaceItem(slot, pending)) continue;
            int placed = Math.min(Math.min(pending.getCount(), pending.getMaxStackSize()), container.getMaxStackSize());
            ItemStack stored = pending.copy();
            stored.setCount(placed);
            after.set(slot, stored);
            pending.shrink(placed);
        }
        if (!pending.isEmpty()) return null;
        return new ProductionPlan(before, after);
    }

    private static int capacityFor(List<ItemStack> contents, ItemStack output, int containerMax) {
        int capacity = 0;
        for (ItemStack stored : contents) {
            if (stored.isEmpty()) capacity += Math.min(output.getMaxStackSize(), containerMax);
            else if (ItemStack.isSameItemSameComponents(stored, output)) {
                capacity += Math.max(0, Math.min(stored.getMaxStackSize(), containerMax) - stored.getCount());
            }
        }
        return Math.min(4_096, capacity);
    }

    private static String itemId(ItemStack stack) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key == null ? "" : key.toString();
    }

    private static Item item(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        return key == null ? null : BuiltInRegistries.ITEM.get(key);
    }

    private static void notifyWitnesses(ServerLevel level, BlockPos stockpile,
                                        ResidentProductionPlanner.Recipe recipe) {
        String target = recipe.outputItemId().substring(recipe.outputItemId().indexOf(':') + 1);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            if (player.serverLevel() == level && player.blockPosition().distSqr(stockpile) <= 32.0D * 32.0D) {
                QuestService.recordEvent(player, QuestEventType.ITEM_PRODUCED, target);
            }
        }
    }
}
