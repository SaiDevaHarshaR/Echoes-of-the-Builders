package com.ancientbuilders.civilization;

import com.ancientbuilders.quest.QuestEventType;
import com.ancientbuilders.quest.QuestService;
import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Explicit, player-authorised item transfers to and from the prefab's designated physical barrels.
 * These transactions never touch abstract reserves, caravan cargo, or player items outside the
 * normal inventory. Every transfer happens on the logical server near a loaded, real barrel.
 */
public final class SettlementStockpileService {
    private static final double INTERACTION_RANGE_SQUARED = 36.0D;
    private static final int MAX_TRANSFER = 64;
    private static final List<String> RESOURCES = List.of("food", "timber", "stone", "metal", "arcane");

    private SettlementStockpileService() {}

    public static int deposit(ServerPlayer player, String rawResource, int amount) {
        return transfer(player, rawResource, amount, true);
    }

    public static int withdraw(ServerPlayer player, String rawResource, int amount) {
        return transfer(player, rawResource, amount, false);
    }

    private static int transfer(ServerPlayer player, String rawResource, int amount, boolean deposit) {
        if (player == null || player.getServer() == null || player.level().isClientSide) return 0;
        if (amount < 1 || amount > MAX_TRANSFER) {
            player.sendSystemMessage(Component.literal("Stockpile transfers must be between 1 and 64 items."));
            return 0;
        }
        String resource = rawResource == null ? "" : rawResource.toLowerCase(Locale.ROOT);
        int resourceIndex = RESOURCES.indexOf(resource);
        if (resourceIndex < 0) {
            player.sendSystemMessage(Component.literal("Resource must be food, timber, stone, metal or arcane."));
            return 0;
        }

        ServerLevel level = player.serverLevel();
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        NearbyStockpile nearby = findNearbyStockpile(player, data, level);
        if (nearby == null || nearby.containers().isEmpty()) {
            player.sendSystemMessage(Component.literal(
                    "Stand within six blocks of one of the settlement's designated stockpile barrels."));
            return 0;
        }

        TransferPlan plan = null;
        ContainerRef selected = null;
        for (ContainerRef ref : nearby.containers().stream()
                .sorted(Comparator.comparingDouble(value -> player.blockPosition().distSqr(value.pos())))
                .toList()) {
            TransferPlan candidate = deposit
                    ? planDeposit(player, ref.container(), resourceIndex, amount)
                    : planWithdraw(player, ref.container(), resourceIndex, amount);
            if (candidate != null && candidate.moved() > 0) {
                plan = candidate;
                selected = ref;
                break;
            }
        }
        int moved = plan == null ? 0 : plan.moved();
        if (moved < 1 || selected == null) {
            player.sendSystemMessage(Component.literal(deposit
                    ? "No matching items could be stored. Check your inventory and barrel capacity."
                    : "No matching stored items could be moved into your inventory."));
            return 0;
        }

        // Resolve any interrupted transfer touching this exact player/barrel pair before allowing
        // another mutation. Unknown mixed states are deliberately blocked instead of guessed.
        if (!reconcilePendingForPair(player, selected)) {
            player.sendSystemMessage(Component.literal(
                    "A previous stockpile transfer needs review. Run /ancientbuilders stockpile journal before transferring again."));
            return 0;
        }

        // Drop only old terminal history before allocating a fresh PREPARED entry.
        pruneJournal(data);

        List<ItemStack> playerBeforeSlots = copyInventory(player.getInventory(), Math.min(36, player.getInventory().getContainerSize()));
        List<ItemStack> stockpileBeforeSlots = copyContainer(selected.container());
        CompoundTag journal = createPreparedJournal(player, level, nearby, selected, resource,
                deposit, moved, playerBeforeSlots, stockpileBeforeSlots, plan);
        String journalKey = journal.getString("journalId");
        if (!data.put("stockpile_transfer_journal", journalKey, journal)) {
            player.sendSystemMessage(Component.literal(
                    "Stockpile transfer cancelled: the persistent recovery journal is at capacity. No items were moved."));
            return 0;
        }

        // Apply a complete single-barrel plan only after both sides have been simulated and a
        // persistent recovery record has been written. The journal can classify both-before,
        // both-after and mixed states after reconnect; it does not claim cross-file atomicity.
        applyPlan(player, selected.container(), plan);
        String playerAfter = fingerprint(copyInventory(player.getInventory(), Math.min(36, player.getInventory().getContainerSize())));
        String stockpileAfter = fingerprint(copyContainer(selected.container()));
        StockpileTransactionJournalPolicy.Resolution resolution = StockpileTransactionJournalPolicy.classify(
                playerAfter, stockpileAfter,
                journal.getString("playerBefore"), journal.getString("playerAfter"),
                journal.getString("stockpileBefore"), journal.getString("stockpileAfter"));
        journal.putString("status", resolution == StockpileTransactionJournalPolicy.Resolution.COMMITTED_BOTH_APPLIED
                ? "COMMITTED" : "REVIEW_REQUIRED");
        journal.putLong("completedTick", level.getGameTime());
        journal.putString("playerObservedAfter", playerAfter);
        journal.putString("stockpileObservedAfter", stockpileAfter);
        if (!data.put("stockpile_transfer_journal", journalKey, journal)) {
            // The key already exists, so this can only indicate an unexpected storage failure.
            // Leave the durable PREPARED record in place; it will block another transfer until reviewed.
            player.sendSystemMessage(Component.literal(
                    "Transfer applied, but its completion could not be recorded. The journal now requires review."));
            return moved;
        }
        pruneJournal(data);
        refreshPhysicalStock(level, data, nearby.settlement());
        data.put("civilization_settlement", nearby.key(), nearby.settlement());
        player.getInventory().setChanged();
        QuestService.recordEvent(player, QuestEventType.STOCKPILE_USED, deposit ? "deposit" : "withdraw");
        player.sendSystemMessage(Component.literal((deposit ? "Deposited " : "Withdrew ") + moved
                + " " + resource + " item(s) " + (deposit ? "into " : "from ")
                + nearby.settlement().getString("faction") + "'s physical stockpile."));
        player.sendSystemMessage(Component.literal(
                "Physical stock is tracked separately from abstract reserves and caravan cargo."));
        return moved;
    }

    /** Displays and conservatively reconciles this player's unfinished physical transfers. */
    public static int showJournalStatus(ServerPlayer player) {
        if (player == null || player.getServer() == null) return 0;
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        int reconciled = 0;
        for (CompoundTag record : data.list("stockpile_transfer_journal")) {
            if (!player.getUUID().toString().equals(record.getString("playerUuid"))) continue;
            if (!"PREPARED".equals(record.getString("status"))) continue;
            if (!player.serverLevel().dimension().location().toString().equals(record.getString("dimension"))) continue;
            BlockPos pos = BlockPos.of(record.getLong("stockpilePos"));
            if (!player.serverLevel().hasChunkAt(pos)
                    || !(player.serverLevel().getBlockEntity(pos) instanceof Container container)) continue;
            reconcileRecord(data, record, player, container);
            reconciled++;
        }

        List<CompoundTag> records = data.list("stockpile_transfer_journal").stream()
                .filter(record -> player.getUUID().toString().equals(record.getString("playerUuid")))
                .sorted(java.util.Comparator.comparingLong((CompoundTag record) -> record.getLong("createdTick")).reversed())
                .toList();
        player.sendSystemMessage(Component.literal("--- Stockpile Transfer Journal ---"));
        player.sendSystemMessage(Component.literal("Persistent ledger: " + data.recordCount() + "/"
                + data.maximumRecordCount() + " records · " + data.remainingCapacity() + " free"));
        if (data.remainingCapacity() < 128) {
            player.sendSystemMessage(Component.literal(
                    "Warning: persistent ledger capacity is low. New item transactions will stop rather than run without a journal."));
        }
        int shown = 0;
        int unresolved = 0;
        for (CompoundTag record : records) {
            String status = record.getString("status");
            if ("PREPARED".equals(status) || "REVIEW_REQUIRED".equals(status)) unresolved++;
            if (shown >= 8) continue;
            player.sendSystemMessage(Component.literal("#" + record.getString("journalId")
                    + " · " + record.getString("operation") + " " + record.getInt("amount")
                    + " " + record.getString("resource") + " · "
                    + (status.isBlank() ? "UNKNOWN" : status)
                    + " · " + record.getString("dimension") + " @ " + BlockPos.of(record.getLong("stockpilePos")).toShortString()));
            shown++;
        }
        player.sendSystemMessage(Component.literal("Unresolved: " + unresolved + " · Reconciled now: " + reconciled));
        player.sendSystemMessage(Component.literal(
                "Journal fingerprints include slot order, item IDs, counts and data-component hashes. Mixed/unknown states are never auto-corrected."));
        if (records.isEmpty()) player.sendSystemMessage(Component.literal("No stockpile transfer history is recorded for you."));
        if (player.hasPermissions(2)) {
            List<CompoundTag> production = data.list("builder_production_journal").stream()
                    .filter(record -> "PREPARED".equals(record.getString("status")
                            ) || "REVIEW_REQUIRED".equals(record.getString("status")))
                    .sorted(java.util.Comparator.comparingLong((CompoundTag record) -> record.getLong("createdTick")).reversed())
                    .limit(8).toList();
            for (CompoundTag record : production) {
                player.sendSystemMessage(Component.literal("Resident batch " + record.getString("journalId")
                        + " · " + record.getString("occupation") + " -> " + record.getString("outputItem")
                        + " · " + record.getString("status") + " · Builder " + record.getString("builderUuid")));
            }
        }
        return shown;
    }

    /** Explicitly closes a reviewed mismatch without altering either inventory endpoint. */
    public static int acknowledgeJournal(ServerPlayer player, String rawId) {
        if (player == null || player.getServer() == null || rawId == null || rawId.isBlank()) return 0;
        if (!player.hasPermissions(2)) {
            player.sendSystemMessage(Component.literal("Only a server operator can acknowledge an ambiguous transfer record."));
            return 0;
        }
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String id = rawId.strip();
        String journalType = "stockpile_transfer_journal";
        CompoundTag record = data.get(journalType, id).orElse(null);
        if (record == null) {
            journalType = "builder_production_journal";
            record = data.get(journalType, id).orElse(null);
        }
        if (record == null) {
            player.sendSystemMessage(Component.literal("No transfer or production journal entry exists with that ID."));
            return 0;
        }
        if (!"REVIEW_REQUIRED".equals(record.getString("status"))
                && !"PREPARED".equals(record.getString("status"))) {
            player.sendSystemMessage(Component.literal("That transfer record is already resolved."));
            return 0;
        }
        record.putString("status", "MANUALLY_REVIEWED");
        record.putString("reviewedBy", player.getUUID().toString());
        record.putLong("reviewedTick", player.serverLevel().getGameTime());
        if (!data.put(journalType, id, record)) {
            player.sendSystemMessage(Component.literal("Could not persist the acknowledgement. The journal remains unresolved."));
            return 0;
        }
        if ("builder_production_journal".equals(journalType)) {
            CompoundTag marker = data.get("settlement_production_applied", id).orElse(null);
            if (marker != null) {
                marker.putString("status", "MANUALLY_REVIEWED");
                marker.putString("reviewedBy", player.getUUID().toString());
                marker.putLong("reviewedTick", player.serverLevel().getGameTime());
                data.put("settlement_production_applied", id, marker);
            }
        }
        player.sendSystemMessage(Component.literal(
                "Journal entry acknowledged. No items were changed; verify the affected inventories manually."));
        return 1;
    }

    private static boolean reconcilePendingForPair(ServerPlayer player, ContainerRef selected) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        boolean safe = true;
        for (CompoundTag record : data.list("stockpile_transfer_journal")) {
            if (!player.getUUID().toString().equals(record.getString("playerUuid"))
                    || !player.serverLevel().dimension().location().toString().equals(record.getString("dimension"))
                    || record.getLong("stockpilePos") != selected.pos().asLong()) continue;
            String status = record.getString("status");
            if ("REVIEW_REQUIRED".equals(status)) {
                safe = false;
            } else if ("PREPARED".equals(status)) {
                StockpileTransactionJournalPolicy.Resolution resolution = reconcileRecord(
                        data, record, player, selected.container());
                if (StockpileTransactionJournalPolicy.blocksFurtherTransfers(resolution)) safe = false;
            }
        }
        return safe;
    }

    private static StockpileTransactionJournalPolicy.Resolution reconcileRecord(
            LivingSocietyData data, CompoundTag record, ServerPlayer player, Container stockpile) {
        String playerNow = fingerprint(copyInventory(player.getInventory(), Math.min(36, player.getInventory().getContainerSize())));
        String stockpileNow = fingerprint(copyContainer(stockpile));
        StockpileTransactionJournalPolicy.Resolution resolution = StockpileTransactionJournalPolicy.classify(
                playerNow, stockpileNow,
                record.getString("playerBefore"), record.getString("playerAfter"),
                record.getString("stockpileBefore"), record.getString("stockpileAfter"));
        switch (resolution) {
            case ABORTED_BOTH_UNCHANGED -> record.putString("status", "ABORTED_UNCHANGED");
            case COMMITTED_BOTH_APPLIED -> record.putString("status", "RECOVERED_COMMITTED");
            case REVIEW_REQUIRED -> record.putString("status", "REVIEW_REQUIRED");
            case WAITING_FOR_ENDPOINT -> record.putString("status", "PREPARED");
        }
        record.putString("recoveryResolution", resolution.name());
        record.putLong("lastRecoveryCheckTick", player.serverLevel().getGameTime());
        record.putString("playerObservedAtRecovery", playerNow);
        record.putString("stockpileObservedAtRecovery", stockpileNow);
        data.put("stockpile_transfer_journal", record.getString("journalId"), record);
        return resolution;
    }

    private static CompoundTag createPreparedJournal(ServerPlayer player, ServerLevel level,
                                                       NearbyStockpile nearby, ContainerRef selected,
                                                       String resource, boolean deposit, int moved,
                                                       List<ItemStack> playerBefore,
                                                       List<ItemStack> stockpileBefore,
                                                       TransferPlan plan) {
        CompoundTag record = new CompoundTag();
        String journalId = UUID.randomUUID().toString();
        record.putString("journalId", journalId);
        record.putString("status", "PREPARED");
        record.putString("playerUuid", player.getUUID().toString());
        record.putString("dimension", level.dimension().location().toString());
        record.putLong("stockpilePos", selected.pos().asLong());
        record.putString("settlementKey", nearby.key());
        record.putString("operation", deposit ? "deposit" : "withdraw");
        record.putString("resource", resource);
        record.putInt("amount", moved);
        record.putLong("createdTick", level.getGameTime());
        record.putString("fingerprintVersion", "slot_item_count_components_v1");
        record.putString("playerBefore", fingerprint(playerBefore));
        record.putString("playerAfter", fingerprint(plan.playerAfter()));
        record.putString("stockpileBefore", fingerprint(stockpileBefore));
        record.putString("stockpileAfter", fingerprint(plan.stockpileAfter()));
        return record;
    }

    private static String fingerprint(List<ItemStack> slots) {
        StringBuilder canonical = new StringBuilder(slots.size() * 48);
        for (int index = 0; index < slots.size(); index++) {
            ItemStack stack = slots.get(index);
            canonical.append(index).append('|');
            if (stack.isEmpty()) {
                canonical.append("empty");
            } else {
                var itemKey = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
                canonical.append(itemKey == null ? "unknown" : itemKey.toString()).append('|')
                        .append(stack.getCount()).append('|').append(stack.getComponents().hashCode());
            }
            canonical.append(';');
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is required by the Java runtime", impossible);
        }
    }

    private static void pruneJournal(LivingSocietyData data) {
        List<CompoundTag> records = data.list("stockpile_transfer_journal").stream()
                .sorted(java.util.Comparator.comparingLong(record -> record.getLong("createdTick")))
                .toList();
        int excess = records.size() - 512;
        if (excess <= 0) return;
        for (CompoundTag record : records) {
            if (excess <= 0) break;
            String status = record.getString("status");
            if (!"COMMITTED".equals(status) && !"RECOVERED_COMMITTED".equals(status)
                    && !"ABORTED_UNCHANGED".equals(status) && !"MANUALLY_REVIEWED".equals(status)) continue;
            data.remove("stockpile_transfer_journal", record.getString("journalId"));
            excess--;
        }
    }

    private static NearbyStockpile findNearbyStockpile(ServerPlayer player, LivingSocietyData data,
                                                         ServerLevel level) {
        String dimension = level.dimension().location().toString();
        CompoundTag nearestSettlement = null;
        String nearestKey = null;
        List<ContainerRef> nearestContainers = List.of();
        double nearestDistance = INTERACTION_RANGE_SQUARED + 1.0D;

        for (CompoundTag settlement : data.list("civilization_settlement")) {
            if (!dimension.equals(settlement.getString("dimension"))) continue;
            List<ContainerRef> containers = SettlementStockpileRegistry.containers(level, data, settlement).stream()
                    .map(ref -> new ContainerRef(ref.pos(), ref.container())).toList();
            for (ContainerRef ref : containers) {
                double distance = player.blockPosition().distSqr(ref.pos());
                if (distance > INTERACTION_RANGE_SQUARED || distance >= nearestDistance) continue;
                nearestDistance = distance;
                nearestSettlement = settlement;
                nearestKey = CivilizationSettlementLogisticsService.recordKey(settlement);
                nearestContainers = containers;
            }
        }
        if (nearestSettlement == null || nearestKey == null) return null;
        return new NearbyStockpile(nearestKey, nearestSettlement, List.copyOf(nearestContainers));
    }

    private static TransferPlan planDeposit(ServerPlayer player, Container stockpile,
                                            int resourceIndex, int requested) {
        var inventory = player.getInventory();
        int playerSlots = Math.min(36, inventory.getContainerSize());
        List<ItemStack> playerAfter = copyInventory(inventory, playerSlots);
        List<ItemStack> stockpileAfter = copyContainer(stockpile);
        int moved = 0;
        for (int slot = 0; slot < playerAfter.size() && moved < requested; slot++) {
            ItemStack source = playerAfter.get(slot);
            if (source.isEmpty() || CivilizationInfrastructureService.classifyResource(source) != resourceIndex) continue;
            ItemStack offered = source.copy();
            offered.setCount(Math.min(offered.getCount(), requested - moved));
            int accepted = insertIntoStockpile(stockpileAfter, stockpile, offered);
            if (accepted <= 0) continue;
            source.shrink(accepted);
            if (source.isEmpty()) playerAfter.set(slot, ItemStack.EMPTY);
            moved += accepted;
        }
        return moved <= 0 ? null : new TransferPlan(playerAfter, stockpileAfter, moved);
    }

    private static TransferPlan planWithdraw(ServerPlayer player, Container stockpile,
                                             int resourceIndex, int requested) {
        var inventory = player.getInventory();
        int playerSlots = Math.min(36, inventory.getContainerSize());
        List<ItemStack> playerAfter = copyInventory(inventory, playerSlots);
        List<ItemStack> stockpileAfter = copyContainer(stockpile);
        int moved = 0;
        for (int slot = 0; slot < stockpileAfter.size() && moved < requested; slot++) {
            ItemStack stored = stockpileAfter.get(slot);
            if (stored.isEmpty() || CivilizationInfrastructureService.classifyResource(stored) != resourceIndex) continue;
            ItemStack offered = stored.copy();
            offered.setCount(Math.min(offered.getCount(), requested - moved));
            int accepted = insertIntoInventory(playerAfter, offered, inventory.getMaxStackSize());
            if (accepted <= 0) continue;
            stored.shrink(accepted);
            if (stored.isEmpty()) stockpileAfter.set(slot, ItemStack.EMPTY);
            moved += accepted;
        }
        return moved <= 0 ? null : new TransferPlan(playerAfter, stockpileAfter, moved);
    }

    private static List<ItemStack> copyInventory(net.minecraft.world.entity.player.Inventory inventory, int size) {
        List<ItemStack> result = new ArrayList<>(size);
        for (int slot = 0; slot < size; slot++) result.add(inventory.getItem(slot).copy());
        return result;
    }

    private static List<ItemStack> copyContainer(Container container) {
        List<ItemStack> result = new ArrayList<>(container.getContainerSize());
        for (int slot = 0; slot < container.getContainerSize(); slot++) result.add(container.getItem(slot).copy());
        return result;
    }

    private static int insertIntoStockpile(List<ItemStack> slots, Container container, ItemStack offered) {
        int original = offered.getCount();
        for (int slot = 0; slot < slots.size() && !offered.isEmpty(); slot++) {
            if (!container.canPlaceItem(slot, offered)) continue;
            ItemStack stored = slots.get(slot);
            if (stored.isEmpty() || !ItemStack.isSameItemSameComponents(stored, offered)) continue;
            int capacity = Math.min(Math.min(stored.getMaxStackSize(), offered.getMaxStackSize()),
                    container.getMaxStackSize()) - stored.getCount();
            int placed = Math.min(Math.max(0, capacity), offered.getCount());
            if (placed <= 0) continue;
            stored.grow(placed);
            offered.shrink(placed);
        }
        for (int slot = 0; slot < slots.size() && !offered.isEmpty(); slot++) {
            if (!slots.get(slot).isEmpty() || !container.canPlaceItem(slot, offered)) continue;
            int placed = Math.min(Math.min(offered.getCount(), offered.getMaxStackSize()), container.getMaxStackSize());
            if (placed <= 0) continue;
            ItemStack copy = offered.copy();
            copy.setCount(placed);
            slots.set(slot, copy);
            offered.shrink(placed);
        }
        return original - offered.getCount();
    }

    private static int insertIntoInventory(List<ItemStack> slots, ItemStack offered, int inventoryMax) {
        int original = offered.getCount();
        for (ItemStack stored : slots) {
            if (offered.isEmpty()) break;
            if (stored.isEmpty() || !ItemStack.isSameItemSameComponents(stored, offered)) continue;
            int capacity = Math.min(Math.min(stored.getMaxStackSize(), offered.getMaxStackSize()), inventoryMax)
                    - stored.getCount();
            int placed = Math.min(Math.max(0, capacity), offered.getCount());
            if (placed <= 0) continue;
            stored.grow(placed);
            offered.shrink(placed);
        }
        for (int slot = 0; slot < slots.size() && !offered.isEmpty(); slot++) {
            if (!slots.get(slot).isEmpty()) continue;
            int placed = Math.min(Math.min(offered.getCount(), offered.getMaxStackSize()), inventoryMax);
            if (placed <= 0) break;
            ItemStack copy = offered.copy();
            copy.setCount(placed);
            slots.set(slot, copy);
            offered.shrink(placed);
        }
        return original - offered.getCount();
    }

    private static void applyPlan(ServerPlayer player, Container stockpile, TransferPlan plan) {
        for (int slot = 0; slot < plan.stockpileAfter().size(); slot++) {
            stockpile.setItem(slot, plan.stockpileAfter().get(slot).copy());
        }
        for (int slot = 0; slot < plan.playerAfter().size(); slot++) {
            player.getInventory().setItem(slot, plan.playerAfter().get(slot).copy());
        }
        stockpile.setChanged();
        player.getInventory().setChanged();
    }

    private record TransferPlan(List<ItemStack> playerAfter, List<ItemStack> stockpileAfter, int moved) {
        private TransferPlan {
            playerAfter = playerAfter.stream().map(ItemStack::copy).toList();
            stockpileAfter = stockpileAfter.stream().map(ItemStack::copy).toList();
            moved = Math.max(0, moved);
        }
    }

    private static void refreshPhysicalStock(ServerLevel level, LivingSocietyData data, CompoundTag settlement) {
        List<StockpileSnapshotPlanner.StackSample> samples = new ArrayList<>();
        // A partial loaded view must never overwrite a previous complete physical stock snapshot.
        List<BlockPos> sites = SettlementStockpileRegistry.positions(data, settlement);
        for (BlockPos pos : sites) {
            if (!level.hasChunkAt(pos)) {
                settlement.putBoolean("physicalStockSnapshotStale", true);
                data.put("civilization_settlement",
                        CivilizationSettlementLogisticsService.recordKey(settlement), settlement);
                return;
            }
            if (!level.getBlockState(pos).is(Blocks.BARREL)
                    || !(level.getBlockEntity(pos) instanceof Container container)) continue;
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                ItemStack stack = container.getItem(slot);
                if (stack.isEmpty()) continue;
                var itemKey = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
                if (itemKey == null) continue;
                samples.add(new StockpileSnapshotPlanner.StackSample(itemKey.toString(), stack.getCount(),
                        CivilizationInfrastructureService.classifyResource(stack)));
            }
        }
        settlement.putInt("registeredStockpileCount", SettlementStockpileRegistry.registeredCount(data, settlement));
        String key = CivilizationSettlementLogisticsService.recordKey(settlement);
        SettlementStockpileAuditService.recordCompleteSnapshot(data, key, settlement,
                StockpileSnapshotPlanner.build(samples), level.getServer().getTickCount(), 0);
    }

    private record ContainerRef(BlockPos pos, Container container) {}
    private record NearbyStockpile(String key, CompoundTag settlement, List<ContainerRef> containers) {}
}
