package com.ancientbuilders.civilization;

import com.ancientbuilders.quest.QuestEventType;
import com.ancientbuilders.quest.QuestService;
import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/**
 * Player-authorised, real-item caravan shipments between settlement stockpiles.
 * Unlike abstract reserve shipments, these carts are chest minecarts containing the exact
 * ItemStacks removed from the source barrel. Delivery credits the destination barrel only after
 * the cart reaches it. Every source debit and destination handoff is journalled conservatively.
 * Routing samples only naturally loaded terrain and never requests chunk tickets.
 */
@EventBusSubscriber(modid = "ancientbuilders", bus = EventBusSubscriber.Bus.GAME)
public final class PhysicalCargoCaravanService {
    private static final String SHIPMENTS = "physical_cargo_shipment";
    private static final String DISPATCH_JOURNAL = "physical_cargo_dispatch_journal";
    private static final String DELIVERY_JOURNAL = "physical_cargo_delivery_journal";
    private static final String TAG_PREFIX = "ancientbuilders_cargo_";
    private static final int MAX_AMOUNT = 64;
    private static final int MAX_PER_PULSE = 12;
    private static final int MAX_ACTIVE_SHIPMENTS = 256;
    private static int scanCursor;
    private static final int PULSE_TICKS = 10;
    private static final int MAX_ROUTE_SAMPLES = 289;
    private static final int LOCAL_ROUTE_SPAN = 12;
    private static final long ROUTE_REPLAN_INTERVAL_TICKS = 200L;
    private static final long BLOCKED_ROUTE_RETRY_TICKS = 100L;
    private static final int MAX_TARGET_DRIFT_BLOCKS = 4;
    private static final long MOVE_INTERVAL = 10L;
    private static final double SOURCE_RANGE_SQUARED = 36.0D;
    private static final double DELIVERY_RANGE_SQUARED = 16.0D;

    private PhysicalCargoCaravanService() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % PULSE_TICKS != 0L) return;
        tick(server);
    }

    /** Lists stable, one-based settlement indices for the player's current dimension. */
    public static int showDestinations(ServerPlayer player) {
        if (player == null || player.getServer() == null) return 0;
        List<CompoundTag> settlements = settlementsInDimension(
                LivingSocietyData.get(player.getServer()), player.serverLevel());
        player.sendSystemMessage(Component.literal("--- Physical Cargo Destinations ---"));
        if (settlements.isEmpty()) {
            player.sendSystemMessage(Component.literal("No activated settlements are recorded in this dimension."));
            return 0;
        }
        for (int i = 0; i < settlements.size(); i++) {
            CompoundTag settlement = settlements.get(i);
            BlockPos center = BlockPos.of(settlement.getLong("center"));
            int barrels = SettlementStockpileRegistry.positions(
                    LivingSocietyData.get(player.getServer()), settlement).size();
            player.sendSystemMessage(Component.literal((i + 1) + ". " + settlement.getString("faction")
                    + " · residents " + settlement.getInt("residentCount") + " · stockpile endpoints " + barrels
                    + " · " + center.getX() + ", " + center.getY() + ", " + center.getZ()));
        }
        player.sendSystemMessage(Component.literal("Use /ancientbuilders stockpile dispatch <destination_index> <item_id> <amount> while standing beside a source stockpile barrel."));
        return settlements.size();
    }

    /**
     * Starts an actual item shipment. The destination index is the same stable ordering shown by
     * showDestinations. The player must stand beside a source settlement barrel; both settlements
     * must be in the same dimension and faction.
     */
    public static int dispatch(ServerPlayer player, int destinationIndex, String rawItemId, int amount) {
        if (player == null || player.getServer() == null || player.level().isClientSide) return 0;
        if (amount < 1 || amount > MAX_AMOUNT) {
            player.sendSystemMessage(Component.literal("Physical cargo shipments are limited to 1–64 items."));
            return 0;
        }
        ResourceLocation itemId = ResourceLocation.tryParse(rawItemId == null ? "" : rawItemId.strip());
        if (itemId == null) {
            player.sendSystemMessage(Component.literal("Use a valid item identifier, such as minecraft:iron_ingot."));
            return 0;
        }
        Item item = BuiltInRegistries.ITEM.getOptional(itemId).orElse(null);
        if (item == null || item == Items.AIR) {
            player.sendSystemMessage(Component.literal("That item does not exist or cannot be shipped."));
            return 0;
        }

        ServerLevel level = player.serverLevel();
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        List<CompoundTag> settlements = settlementsInDimension(data, level);
        if (destinationIndex < 1 || destinationIndex > settlements.size()) {
            player.sendSystemMessage(Component.literal("Destination index is invalid. Run /ancientbuilders stockpile destinations."));
            return 0;
        }

        CompoundTag destination = settlements.get(destinationIndex - 1);
        String destinationKey = CivilizationSettlementLogisticsService.recordKey(destination);
        SourceEndpoint source = findSource(player, data, settlements, destination, item, amount);
        if (source == null) {
            player.sendSystemMessage(Component.literal("No unlocked, loaded barrel within six blocks in a different settlement of the destination faction contains the requested quantity. Check /ancientbuilders stockpile journal and /ancientbuilders stockpile cargo for unresolved transfers."));
            return 0;
        }
        String sourceKey = CivilizationSettlementLogisticsService.recordKey(source.settlement());
        if (sourceKey.equals(destinationKey)) {
            player.sendSystemMessage(Component.literal("Choose a different settlement from the source stockpile."));
            return 0;
        }
        if (!source.settlement().getString("faction").equals(destination.getString("faction"))) {
            player.sendSystemMessage(Component.literal("Physical cargo currently travels only between settlements of the same faction."));
            return 0;
        }

        if (hasUnresolvedSourceDebit(data, level.dimension().location().toString(), source.pos())) {
            player.sendSystemMessage(Component.literal("This source barrel is locked by an unresolved earlier cargo dispatch. Review that shipment before changing the same endpoint."));
            return 0;
        }
        List<ItemStack> before = copyContainer(source.container());
        List<ItemStack> after = copyStacks(before);
        int[] matchingCounts = new int[after.size()];
        for (int slot = 0; slot < after.size(); slot++) {
            ItemStack stack = after.get(slot);
            if (!stack.isEmpty() && stack.getItem() == item) matchingCounts[slot] = stack.getCount();
        }
        PhysicalCargoManifestPlanner.Plan extraction = PhysicalCargoManifestPlanner.plan(
                matchingCounts, amount, source.container().getContainerSize());
        if (extraction == null) {
            player.sendSystemMessage(Component.literal("The source barrel cannot supply the requested all-or-nothing cargo manifest."));
            return 0;
        }
        List<ItemStack> manifest = new ArrayList<>();
        for (PhysicalCargoManifestPlanner.SlotWithdrawal withdrawal : extraction.withdrawals()) {
            ItemStack stack = after.get(withdrawal.slot());
            ItemStack cargo = stack.copy();
            cargo.setCount(withdrawal.count());
            manifest.add(cargo);
            stack.shrink(withdrawal.count());
        }
        String sourceBefore = fingerprint(before, level);
        String sourceAfter = fingerprint(after, level);
        String shipmentId = UUID.randomUUID().toString();
        ListTag encodedManifest = encodeManifest(manifest, level);
        if (encodedManifest.isEmpty()) {
            player.sendSystemMessage(Component.literal("The requested cargo could not be encoded safely; no items were moved."));
            return 0;
        }
        BlockPos destinationPos = selectDestinationEndpoint(level, data, destination, source.pos(), manifest);
        if (destinationPos == null) {
            player.sendSystemMessage(Component.literal("Every destination stockpile endpoint is locked for review or unavailable. Resolve its earlier transfer before dispatching more cargo."));
            return 0;
        }

        CompoundTag shipment = new CompoundTag();
        shipment.putString("id", shipmentId);
        shipment.putString("status", "PREPARED");
        shipment.putString("ownerUuid", player.getUUID().toString());
        shipment.putString("dimension", level.dimension().location().toString());
        shipment.putString("sourceSettlement", sourceKey);
        shipment.putString("destinationSettlement", destinationKey);
        shipment.putLong("sourcePos", source.pos().asLong());
        shipment.putLong("destinationPos", destinationPos.asLong());
        shipment.putString("itemId", itemId.toString());
        shipment.putInt("amount", amount);
        shipment.put("manifest", encodedManifest.copy());
        shipment.putString("sourceBefore", sourceBefore);
        shipment.putString("sourceAfter", sourceAfter);
        shipment.putLong("createdGameTime", level.getGameTime());
        shipment.putLong("lastMoveTick", 0L);

        CompoundTag journal = new CompoundTag();
        journal.putString("shipmentId", shipmentId);
        journal.putString("status", "PREPARED");
        journal.putString("ownerUuid", player.getUUID().toString());
        journal.putString("dimension", level.dimension().location().toString());
        journal.putLong("sourcePos", source.pos().asLong());
        journal.putString("sourceBefore", sourceBefore);
        journal.putString("sourceAfter", sourceAfter);
        journal.putLong("createdGameTime", level.getGameTime());

        pruneTerminalRecords(data);
        long activeShipments = data.list(SHIPMENTS).stream()
                .filter(record -> !terminal(record.getString("status"))).count();
        if (activeShipments >= MAX_ACTIVE_SHIPMENTS) {
            player.sendSystemMessage(Component.literal("Physical cargo dispatch is at its active-shipment limit. Allow existing deliveries to finish first."));
            return 0;
        }
        if (!data.canFitNewRecords(2)
                || !data.put(SHIPMENTS, shipmentId, shipment)
                || !data.put(DISPATCH_JOURNAL, shipmentId, journal)) {
            data.remove(SHIPMENTS, shipmentId);
            player.sendSystemMessage(Component.literal("Dispatch cancelled: persistent cargo journal capacity is unavailable. No items were moved."));
            return 0;
        }

        applyContainer(source.container(), after);
        String observed = fingerprint(copyContainer(source.container()), level);
        if (!sourceAfter.equals(observed)) {
            shipment.putString("status", "REVIEW_REQUIRED");
            shipment.putString("recoveryResolution", "SOURCE_DEBIT_FINGERPRINT_MISMATCH");
            journal.putString("status", "REVIEW_REQUIRED");
            data.put(SHIPMENTS, shipmentId, shipment);
            data.put(DISPATCH_JOURNAL, shipmentId, journal);
            player.sendSystemMessage(Component.literal("Source inventory changed unexpectedly. Cargo dispatch is blocked for review; no cart was spawned."));
            return 0;
        }
        source.container().setChanged();
        journal.putString("status", "SOURCE_DEBITED");
        journal.putString("sourceObservedAfter", observed);
        data.put(DISPATCH_JOURNAL, shipmentId, journal);
        shipment.putBoolean("sourceDebitVerified", true);
        shipment.putString("status", "READY_TO_SPAWN");
        data.put(SHIPMENTS, shipmentId, shipment);
        level.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.ITEM_PICKUP,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.45F, 0.8F);
        player.sendSystemMessage(Component.literal("Physical cargo dispatched: " + amount + " × " + itemId
                + " from " + source.settlement().getString("faction") + " to settlement #" + destinationIndex + "."));
        player.sendSystemMessage(Component.literal("The chest minecart carries the actual items. Delivery waits for the destination barrel to be naturally loaded and have enough space."));
        tick(player.getServer());
        return 1;
    }

    public static int showStatus(ServerPlayer player) {
        if (player == null || player.getServer() == null) return 0;
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String dimension = player.serverLevel().dimension().location().toString();
        List<CompoundTag> records = data.list(SHIPMENTS).stream()
                .filter(record -> dimension.equals(record.getString("dimension")))
                .sorted(Comparator.comparingLong(record -> record.getLong("createdGameTime")))
                .toList();
        player.sendSystemMessage(Component.literal("--- Physical Cargo Caravans ---"));
        if (records.isEmpty()) {
            player.sendSystemMessage(Component.literal("No physical cargo shipments are recorded in this dimension."));
            return 0;
        }
        for (CompoundTag record : records.stream().limit(12).toList()) {
            String id = record.getString("id");
            String shortId = id.length() > 8 ? id.substring(0, 8) : id;
            String recovery = record.getString("recoveryResolution");
            String actorPosition = record.contains("physicalX")
                    ? " · cart " + Math.round(record.getDouble("physicalX")) + ","
                    + Math.round(record.getDouble("physicalY")) + "," + Math.round(record.getDouble("physicalZ"))
                    + " · steps " + record.getInt("waypointSteps") : " · cart not materialized";
            player.sendSystemMessage(Component.literal(shortId + " · " + record.getString("itemId") + " ×" + record.getInt("amount")
                    + " · " + record.getString("status") + " · "
                    + BlockPos.of(record.getLong("sourcePos")).toShortString() + " → "
                    + BlockPos.of(record.getLong("destinationPos")).toShortString() + actorPosition
                    + (recovery.isBlank() ? "" : " · review: " + recovery)));
        }
        long active = records.stream().filter(record -> !terminal(record.getString("status"))).count();
        player.sendSystemMessage(Component.literal("Active physical shipments: " + active
                + ". Cargo is held by chest minecarts until the destination stockpile accepts the full transfer."));
        return records.size();
    }

    public static void tick(MinecraftServer server) {
        if (server == null) return;
        LivingSocietyData data = LivingSocietyData.get(server);
        List<CompoundTag> allShipments = data.list(SHIPMENTS);
        int start = allShipments.isEmpty() ? 0 : Math.floorMod(scanCursor, allShipments.size());
        int visited = 0;
        for (ServerLevel level : server.getAllLevels()) {
            String dimension = level.dimension().location().toString();
            int processed = 0;
            for (int offset = 0; offset < allShipments.size() && processed < MAX_PER_PULSE; offset++) {
                CompoundTag snapshot = allShipments.get((start + offset) % allShipments.size());
                visited = Math.max(visited, offset + 1);
                if (!dimension.equals(snapshot.getString("dimension")) || terminal(snapshot.getString("status"))) continue;
                processed++;
                String id = snapshot.getString("id");
                CompoundTag shipment = data.get(SHIPMENTS, id).orElse(null);
                if (shipment == null) continue;
                if ("REVIEW_REQUIRED".equals(shipment.getString("status"))) continue;

                Entity actor = resolveActor(level, data, shipment);
                if (actor == null) continue;
                if (!(actor instanceof Container cargo)) {
                    shipment.putString("status", "REVIEW_REQUIRED");
                    shipment.putString("recoveryResolution", "CARGO_ACTOR_HAS_NO_CONTAINER");
                    data.put(SHIPMENTS, id, shipment);
                    continue;
                }
                if (!hasPreparedDeliveryJournal(data, shipment)) {
                    String expectedManifest = shipment.getString("manifestFingerprint");
                    String observedManifest = fingerprint(copyContainer(cargo), level);
                    if (!PhysicalCargoShipmentPolicy.manifestMatches(expectedManifest, observedManifest)) {
                        shipment.putString("status", "CARGO_REVIEW_REQUIRED");
                        shipment.putString("recoveryResolution", "CARGO_MANIFEST_FINGERPRINT_MISMATCH");
                        data.put(SHIPMENTS, id, shipment);
                        continue;
                    }
                }
                if ("CARGO_REVIEW_REQUIRED".equals(shipment.getString("status"))) continue;

                BlockPos destinationPos = BlockPos.of(shipment.getLong("destinationPos"));
                if (level.hasChunkAt(destinationPos)
                        && actor.distanceToSqr(destinationPos.getX() + 0.5D,
                        destinationPos.getY() + 0.5D, destinationPos.getZ() + 0.5D) <= DELIVERY_RANGE_SQUARED) {
                    attemptDelivery(level, data, shipment, actor, cargo, destinationPos);
                    continue;
                }

                long now = server.getTickCount();
                long last = shipment.getLong("lastMoveTick");
                if (last > now || now - last < MOVE_INTERVAL) continue;
                RouteSurface next = nextLoadedWaypoint(level, actor.blockPosition(), destinationPos, shipment, now);
                if (next == null) {
                    shipment.putString("status", "WAITING_FOR_LOADED_ROUTE");
                    shipment.putLong("lastMoveTick", now);
                    data.put(SHIPMENTS, id, shipment);
                    continue;
                }
                actor.setNoGravity(true);
                actor.setInvulnerable(true);
                actor.setSilent(true);
                actor.setDeltaMovement(Vec3.ZERO);
                actor.setPos(next.x() + 0.5D, Math.max(level.getMinBuildHeight() + 1.0D, next.y() + 0.10D), next.z() + 0.5D);
                actor.setYRot(yawTowards(actor.blockPosition(), next));
                shipment.putString("status", "IN_TRANSIT");
                shipment.putDouble("physicalX", actor.getX());
                shipment.putDouble("physicalY", actor.getY());
                shipment.putDouble("physicalZ", actor.getZ());
                shipment.putLong("lastMoveTick", now);
                shipment.putInt("waypointSteps", Math.min(1_000_000, shipment.getInt("waypointSteps") + 1));
                advanceStoredRouteIndex(shipment);
                data.put(SHIPMENTS, id, shipment);
            }
        }
        scanCursor = allShipments.isEmpty() ? 0 : (start + Math.max(1, visited)) % allShipments.size();
        recordPendingQuestEvents(server, data);
        pruneTerminalRecords(data);
    }

    private static boolean hasPreparedDeliveryJournal(LivingSocietyData data, CompoundTag shipment) {
        int attempt = Math.max(0, shipment.getInt("deliveryAttempt"));
        if (attempt == 0) return false;
        CompoundTag journal = data.get(DELIVERY_JOURNAL, shipment.getString("id") + "_" + attempt).orElse(null);
        return journal != null && "PREPARED".equals(journal.getString("status"));
    }

    private static Entity resolveActor(ServerLevel level, LivingSocietyData data, CompoundTag shipment) {
        String id = shipment.getString("id");
        String actorId = shipment.getString("actorUuid");
        UUID uuid = parseUuid(actorId);
        if (uuid != null) {
            Entity actor = level.getEntity(uuid);
            if (actor != null) return actor;
            BlockPos previous = shipment.contains("actorPos") ? BlockPos.of(shipment.getLong("actorPos"))
                    : BlockPos.of(shipment.getLong("sourcePos"));
            if (!level.hasChunkAt(previous)) return null;
            if (!shipment.getBoolean("sourceDebitVerified")) {
                String dispatchState = verifySourceDebit(level, data, shipment);
                if (!"DEBITED".equals(dispatchState)) {
                    if ("UNCHANGED".equals(dispatchState)) markAborted(data, shipment, "SOURCE_NOT_DEBITED");
                    else if (!"WAITING".equals(dispatchState)) markReview(data, shipment, "SOURCE_STATE_UNKNOWN");
                    return null;
                }
                shipment.putBoolean("sourceDebitVerified", true);
                data.put(SHIPMENTS, id, shipment);
            }
            return spawnCargoActor(level, data, shipment, previous);
        }

        BlockPos source = BlockPos.of(shipment.getLong("sourcePos"));
        if (!level.hasChunkAt(source)) return null;
        String dispatchState = verifySourceDebit(level, data, shipment);
        if ("UNCHANGED".equals(dispatchState)) {
            markAborted(data, shipment, "SOURCE_NOT_DEBITED");
            return null;
        }
        if (!"DEBITED".equals(dispatchState)) {
            if (!"WAITING".equals(dispatchState)) markReview(data, shipment, "SOURCE_STATE_UNKNOWN");
            return null;
        }
        shipment.putBoolean("sourceDebitVerified", true);
        data.put(SHIPMENTS, id, shipment);
        return spawnCargoActor(level, data, shipment, source);
    }

    private static String verifySourceDebit(ServerLevel level, LivingSocietyData data, CompoundTag shipment) {
        BlockPos source = BlockPos.of(shipment.getLong("sourcePos"));
        if (!level.hasChunkAt(source) || !(level.getBlockEntity(source) instanceof Container container)) return "WAITING";
        String current = fingerprint(copyContainer(container), level);
        return PhysicalCargoShipmentPolicy.classifySourceDebit(true, current,
                shipment.getString("sourceBefore"), shipment.getString("sourceAfter")).name();
    }

    private static Entity spawnCargoActor(ServerLevel level, LivingSocietyData data, CompoundTag shipment,
                                          BlockPos near) {
        RouteSurface surface = findSafeSurface(level, near.getX(), near.getZ());
        if (surface == null) return null;
        Entity entity = EntityType.CHEST_MINECART.create(level);
        if (entity == null || !(entity instanceof Container cargo)) return null;
        if (!loadManifest(level, shipment.getList("manifest", Tag.TAG_COMPOUND), cargo)) {
            entity.discard();
            markReview(data, shipment, "MANIFEST_COULD_NOT_BE_RESTORED");
            return null;
        }
        String materializedFingerprint = fingerprint(copyContainer(cargo), level);
        String storedFingerprint = shipment.getString("manifestFingerprint");
        if (!storedFingerprint.isBlank() && !PhysicalCargoShipmentPolicy.manifestMatches(
                storedFingerprint, materializedFingerprint)) {
            entity.discard();
            shipment.putString("status", "CARGO_REVIEW_REQUIRED");
            shipment.putString("recoveryResolution", "RESTORED_MANIFEST_FINGERPRINT_MISMATCH");
            data.put(SHIPMENTS, shipment.getString("id"), shipment);
            return null;
        }
        shipment.putString("manifestFingerprint", materializedFingerprint);
        entity.setPos(surface.x() + 0.5D, surface.y() + 0.10D, surface.z() + 0.5D);
        entity.setNoGravity(true);
        entity.setInvulnerable(true);
        entity.setSilent(true);
        entity.setDeltaMovement(Vec3.ZERO);
        entity.setCustomName(Component.literal("Cargo · " + shipment.getString("itemId") + " ×" + shipment.getInt("amount")));
        entity.setCustomNameVisible(true);
        entity.addTag(tagFor(shipment.getString("id")));

        shipment.putString("actorUuid", entity.getUUID().toString());
        shipment.putLong("actorPos", surfacePosition(surface).asLong());
        shipment.putString("status", "IN_TRANSIT");
        shipment.putDouble("physicalX", entity.getX());
        shipment.putDouble("physicalY", entity.getY());
        shipment.putDouble("physicalZ", entity.getZ());
        shipment.putLong("lastMoveTick", level.getServer().getTickCount());
        if (!data.put(SHIPMENTS, shipment.getString("id"), shipment)) {
            entity.discard();
            return null;
        }
        if (!level.addFreshEntity(entity)) {
            // The UUID and manifest remain durable. The next naturally loaded-chunk pulse can
            // reconstruct the entity, but only after rechecking that the source debit happened.
            entity.discard();
            return null;
        }
        CompoundTag journal = data.get(DISPATCH_JOURNAL, shipment.getString("id")).orElseGet(CompoundTag::new);
        journal.putString("status", "ACTOR_CREATED");
        journal.putString("actorUuid", entity.getUUID().toString());
        data.put(DISPATCH_JOURNAL, shipment.getString("id"), journal);
        return entity;
    }

    private static RouteSurface nextLoadedWaypoint(ServerLevel level, BlockPos from, BlockPos destination,
                                                    CompoundTag shipment, long nowTick) {
        if (level == null || from == null || destination == null || shipment == null) return null;
        RouteSurface start = findSafeSurfaceAt(level, from.getX(), from.getZ());
        if (start == null) return null;
        if (start.x() == destination.getX() && start.z() == destination.getZ()) return start;
        return planLoadedCargoSegment(level, from, start, destination, shipment, nowTick);
    }

    /** Persisted bounded A* segment; only the next adjacent step is revalidated and executed. */
    private static RouteSurface planLoadedCargoSegment(ServerLevel level, BlockPos actorPosition,
                                                        RouteSurface start, BlockPos destination,
                                                        CompoundTag shipment, long nowTick) {
        int startX = actorPosition.getX();
        int startZ = actorPosition.getZ();
        ListTag savedRoute = shipment.getList("physicalRouteWaypoints", Tag.TAG_COMPOUND);
        int savedIndex = shipment.getInt("physicalRouteIndex");
        boolean cursorMatchesActor = savedIndex > 0 && savedIndex <= savedRoute.size();
        if (cursorMatchesActor) {
            CompoundTag prior = savedRoute.getCompound(savedIndex - 1);
            cursorMatchesActor = CaravanRoutePlanPolicy.cursorMatchesActor(
                    startX, startZ, prior.getInt("x"), prior.getInt("z"));
        }
        int savedTargetX = shipment.getInt("physicalRouteTargetX");
        int savedTargetZ = shipment.getInt("physicalRouteTargetZ");
        if (cursorMatchesActor && CaravanRoutePlanPolicy.canReuse(
                shipment.getString("physicalRoutePlanStatus"), nowTick,
                shipment.getLong("physicalRoutePlanTick"), savedTargetX, savedTargetZ,
                savedTargetX, savedTargetZ, savedIndex, savedRoute.size(),
                ROUTE_REPLAN_INTERVAL_TICKS, 0)) {
            CompoundTag waypoint = savedRoute.getCompound(savedIndex);
            int waypointX = waypoint.getInt("x");
            int waypointZ = waypoint.getInt("z");
            RouteSurface safe = findSafeSurfaceAt(level, waypointX, waypointZ);
            if (safe != null && safe.y() == waypoint.getInt("y")
                    && CaravanRoutePlanPolicy.isAdjacentStep(startX, startZ, waypointX, waypointZ)) return safe;
            shipment.remove("physicalRouteWaypoints");
            shipment.putInt("physicalRouteIndex", 0);
            shipment.putString("physicalRoutePlanStatus", "invalidated_loaded_path");
        } else if (savedRoute.size() > 0 && !cursorMatchesActor) {
            shipment.remove("physicalRouteWaypoints");
            shipment.putInt("physicalRouteIndex", 0);
            shipment.putString("physicalRoutePlanStatus", "invalidated_actor_drift");
        }
        if ("waiting_for_loaded_safe_path".equals(shipment.getString("physicalRoutePlanStatus"))
                && !CaravanRoutePlanPolicy.shouldRetry(nowTick, shipment.getLong("physicalRoutePlanTick"),
                BLOCKED_ROUTE_RETRY_TICKS)) return null;

        CaravanRoutePlanPolicy.SegmentTarget segment = CaravanRoutePlanPolicy.nextSegmentTarget(
                start.x(), start.z(), destination.getX(), destination.getZ(), LOCAL_ROUTE_SPAN);
        RouteSurface target = findSafeSurface(level, segment.x(), segment.z());
        if (target == null) {
            shipment.putString("physicalRoutePlanStatus", "waiting_for_loaded_safe_path");
            shipment.putLong("physicalRoutePlanTick", nowTick);
            return null;
        }
        int minX = Math.min(start.x(), target.x()) - 2;
        int maxX = Math.max(start.x(), target.x()) + 2;
        int minZ = Math.min(start.z(), target.z()) - 2;
        int maxZ = Math.max(start.z(), target.z()) + 2;
        long sampleArea = (long) (maxX - minX + 1) * (maxZ - minZ + 1);
        if (sampleArea > MAX_ROUTE_SAMPLES) {
            shipment.putString("physicalRoutePlanStatus", "waiting_for_loaded_safe_path");
            shipment.putLong("physicalRoutePlanTick", nowTick);
            return null;
        }

        List<CaravanTerrainRoutePlanner.Cell> cells = new ArrayList<>((int) sampleArea);
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                RouteSurface candidate = findSafeSurfaceAt(level, x, z);
                if (candidate != null) cells.add(new CaravanTerrainRoutePlanner.Cell(
                        candidate.x(), candidate.y(), candidate.z(), true, candidate.cost()));
            }
        }
        if (cells.stream().noneMatch(cell -> cell.x() == target.x() && cell.z() == target.z())) {
            cells.add(new CaravanTerrainRoutePlanner.Cell(target.x(), target.y(), target.z(), true, target.cost()));
        }
        if (cells.stream().noneMatch(cell -> cell.x() == start.x() && cell.z() == start.z())) {
            cells.add(new CaravanTerrainRoutePlanner.Cell(start.x(), start.y(), start.z(), true, start.cost()));
        }
        CaravanTerrainRoutePlanner.Plan plan = CaravanTerrainRoutePlanner.plan(cells,
                new CaravanTerrainRoutePlanner.Point(start.x(), start.y(), start.z()),
                new CaravanTerrainRoutePlanner.Point(target.x(), target.y(), target.z()), 384, 1);
        if (plan == null || plan.waypoints().isEmpty()) {
            shipment.putString("physicalRoutePlanStatus", "waiting_for_loaded_safe_path");
            shipment.putLong("physicalRoutePlanTick", nowTick);
            return null;
        }

        ListTag waypoints = new ListTag();
        for (CaravanTerrainRoutePlanner.Point waypoint : plan.waypoints()) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("x", waypoint.x());
            entry.putInt("y", waypoint.y());
            entry.putInt("z", waypoint.z());
            waypoints.add(entry);
        }
        shipment.put("physicalRouteWaypoints", waypoints);
        shipment.putInt("physicalRouteCost", plan.cost());
        shipment.putInt("physicalRouteExpandedNodes", plan.expandedNodes());
        shipment.putLong("physicalRoutePlanTick", nowTick);
        shipment.putInt("physicalRouteTargetX", target.x());
        shipment.putInt("physicalRouteTargetZ", target.z());
        shipment.putInt("physicalRouteIndex", 1);
        shipment.putString("physicalRoutePlanStatus", "local_terrain_path");
        CaravanTerrainRoutePlanner.Point next = plan.waypoints().size() > 1
                ? plan.waypoints().get(1) : plan.waypoints().get(0);
        return findSafeSurfaceAt(level, next.x(), next.z());
    }

    private static void advanceStoredRouteIndex(CompoundTag shipment) {
        ListTag route = shipment.getList("physicalRouteWaypoints", Tag.TAG_COMPOUND);
        int next = shipment.getInt("physicalRouteIndex");
        if (next > 0 && next < route.size()) shipment.putInt("physicalRouteIndex", next + 1);
    }

    private static RouteSurface findSafeSurface(ServerLevel level, int targetX, int targetZ) {
        RouteSurface best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (int radius = 0; radius <= 3; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    int distance = dx * dx + dz * dz;
                    if (distance > radius * radius || distance >= bestDistance) continue;
                    RouteSurface candidate = findSafeSurfaceAt(level, targetX + dx, targetZ + dz);
                    if (candidate == null) continue;
                    bestDistance = distance;
                    best = candidate;
                }
            }
            if (best != null) return best;
        }
        return null;
    }

    private static RouteSurface findSafeSurfaceAt(ServerLevel level, int x, int z) {
        BlockPos probe = new BlockPos(x, level.getMinBuildHeight(), z);
        if (!level.hasChunkAt(probe)) return null;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos feet = new BlockPos(x, y, z);
        BlockPos head = feet.above();
        BlockPos ground = feet.below();
        if (!level.hasChunkAt(feet) || !level.hasChunkAt(head) || !level.hasChunkAt(ground)) return null;
        var groundState = level.getBlockState(ground);
        var feetState = level.getBlockState(feet);
        var headState = level.getBlockState(head);
        if (!groundState.isFaceSturdy(level, ground, Direction.UP)
                || !feetState.getCollisionShape(level, feet).isEmpty()
                || !headState.getCollisionShape(level, head).isEmpty()
                || !feetState.getFluidState().isEmpty() || !headState.getFluidState().isEmpty()
                || hazardous(groundState) || hazardous(feetState) || hazardous(headState)) return null;
        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(groundState.getBlock());
        String key = blockId == null ? "minecraft:stone" : blockId.toString();
        return new RouteSurface(x, y, z, CaravanTerrainTraversalPolicy.cost(key));
    }

    private static boolean hazardous(net.minecraft.world.level.block.state.BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id != null && CaravanTerrainSafetyPolicy.isHazardousBlock(id.toString());
    }

    private static void attemptDelivery(ServerLevel level, LivingSocietyData data, CompoundTag shipment,
                                        Entity actor, Container cargo, BlockPos destinationPos) {
        String id = shipment.getString("id");
        if (!level.hasChunkAt(destinationPos)) return;
        String destinationKey = shipment.getString("destinationSettlement");
        CompoundTag destinationSettlement = data.get("civilization_settlement", destinationKey).orElse(null);
        if (destinationSettlement == null
                || !SettlementStockpileRegistry.positions(data, destinationSettlement).contains(destinationPos)
                || !level.getBlockState(destinationPos).is(Blocks.BARREL)
                || !(level.getBlockEntity(destinationPos) instanceof Container destination)) {
            shipment.putString("status", "DESTINATION_REVIEW_REQUIRED");
            shipment.putString("recoveryResolution", "DESTINATION_ENDPOINT_MISSING_OR_UNREGISTERED");
            data.put(SHIPMENTS, id, shipment);
            return;
        }

        int previousAttempt = Math.max(0, shipment.getInt("deliveryAttempt"));
        CompoundTag pending = previousAttempt == 0 ? null
                : data.get(DELIVERY_JOURNAL, id + "_" + previousAttempt).orElse(null);
        if ((pending == null || !"PREPARED".equals(pending.getString("status")))
                && !PhysicalCargoShipmentPolicy.manifestMatches(shipment.getString("manifestFingerprint"),
                fingerprint(copyContainer(cargo), level))) {
            shipment.putString("status", "CARGO_REVIEW_REQUIRED");
            shipment.putString("recoveryResolution", "CARGO_MANIFEST_CHANGED_BEFORE_DELIVERY");
            data.put(SHIPMENTS, id, shipment);
            return;
        }
        if (pending != null) {
            String pendingStatus = pending.getString("status");
            if ("COMMITTED".equals(pendingStatus) || "RECOVERED_COMMITTED".equals(pendingStatus)) {
                completeDelivery(data, shipment, actor, pending, level.getGameTime(), "RECOVERED_COMMITTED");
                return;
            }
            if ("REVIEW_REQUIRED".equals(pendingStatus)) {
                shipment.putString("status", "DELIVERY_REVIEW_REQUIRED");
                data.put(SHIPMENTS, id, shipment);
                return;
            }
            if ("PREPARED".equals(pendingStatus)) {
                StockpileTransactionJournalPolicy.Resolution resolution = StockpileTransactionJournalPolicy.classify(
                        fingerprint(copyContainer(cargo), level), fingerprint(copyContainer(destination), level),
                        pending.getString("cargoBefore"), pending.getString("cargoAfter"),
                        pending.getString("destinationBefore"), pending.getString("destinationAfter"));
                switch (resolution) {
                    case WAITING_FOR_ENDPOINT -> { return; }
                    case REVIEW_REQUIRED -> {
                        pending.putString("status", "REVIEW_REQUIRED");
                        shipment.putString("status", "DELIVERY_REVIEW_REQUIRED");
                        data.put(DELIVERY_JOURNAL, id + "_" + previousAttempt, pending);
                        data.put(SHIPMENTS, id, shipment);
                        return;
                    }
                    case COMMITTED_BOTH_APPLIED -> {
                        completeDelivery(data, shipment, actor, pending, level.getGameTime(), "RECOVERED_COMMITTED");
                        return;
                    }
                    case ABORTED_BOTH_UNCHANGED -> {
                        pending.putString("status", "ABORTED_BOTH_UNCHANGED");
                        data.put(DELIVERY_JOURNAL, id + "_" + previousAttempt, pending);
                    }
                }
            }
        }

        if (hasDestinationReviewBlock(data, id, destinationPos)) {
            shipment.putString("status", "WAITING_FOR_DESTINATION_REVIEW");
            data.put(SHIPMENTS, id, shipment);
            return;
        }

        List<ItemStack> cargoBefore = copyContainer(cargo);
        List<ItemStack> destinationBefore = copyContainer(destination);
        if (cargoBefore.stream().allMatch(ItemStack::isEmpty)) {
            shipment.putString("status", "DELIVERY_REVIEW_REQUIRED");
            shipment.putString("recoveryResolution", "CARGO_EMPTY_BEFORE_DELIVERY_COMMIT");
            data.put(SHIPMENTS, id, shipment);
            return;
        }
        List<ItemStack> destinationAfter = copyStacks(destinationBefore);
        List<ItemStack> cargoAfter = copyStacks(cargoBefore);
        for (ItemStack offered : cargoBefore) {
            if (offered.isEmpty()) continue;
            ItemStack moving = offered.copy();
            int inserted = insert(destinationAfter, destination, moving);
            if (inserted != offered.getCount() || !moving.isEmpty()) {
                shipment.putString("status", "AWAITING_DESTINATION_CAPACITY");
                data.put(SHIPMENTS, id, shipment);
                return;
            }
        }
        for (int slot = 0; slot < cargoAfter.size(); slot++) cargoAfter.set(slot, ItemStack.EMPTY);

        int attempt = previousAttempt + 1;
        String journalKey = id + "_" + attempt;
        shipment.putInt("deliveryAttempt", attempt);
        data.put(SHIPMENTS, id, shipment);
        CompoundTag journal = new CompoundTag();
        journal.putString("shipmentId", id);
        journal.putString("status", "PREPARED");
        journal.putInt("attempt", attempt);
        journal.putLong("destinationPos", destinationPos.asLong());
        journal.putString("cargoBefore", fingerprint(cargoBefore, level));
        journal.putString("cargoAfter", fingerprint(cargoAfter, level));
        journal.putString("destinationBefore", fingerprint(destinationBefore, level));
        journal.putString("destinationAfter", fingerprint(destinationAfter, level));
        journal.putLong("createdGameTime", level.getGameTime());
        if (!data.canPut(DELIVERY_JOURNAL, journalKey)
                || !data.put(DELIVERY_JOURNAL, journalKey, journal)) {
            shipment.putString("status", "DELIVERY_JOURNAL_CAPACITY_BLOCKED");
            data.put(SHIPMENTS, id, shipment);
            return;
        }

        applyContainer(destination, destinationAfter);
        applyContainer(cargo, cargoAfter);
        destination.setChanged();
        cargo.setChanged();
        StockpileTransactionJournalPolicy.Resolution result = StockpileTransactionJournalPolicy.classify(
                fingerprint(copyContainer(cargo), level), fingerprint(copyContainer(destination), level),
                journal.getString("cargoBefore"), journal.getString("cargoAfter"),
                journal.getString("destinationBefore"), journal.getString("destinationAfter"));
        journal.putString("status", result == StockpileTransactionJournalPolicy.Resolution.COMMITTED_BOTH_APPLIED
                ? "COMMITTED" : "REVIEW_REQUIRED");
        data.put(DELIVERY_JOURNAL, journalKey, journal);
        shipment.putInt("deliveryAttempt", attempt);
        if (result == StockpileTransactionJournalPolicy.Resolution.COMMITTED_BOTH_APPLIED) {
            completeDelivery(data, shipment, actor, journal, level.getGameTime(), "COMMITTED");
        } else {
            shipment.putString("status", "DELIVERY_REVIEW_REQUIRED");
            shipment.putString("recoveryResolution", result.name());
            data.put(SHIPMENTS, id, shipment);
        }
    }

    private static void completeDelivery(LivingSocietyData data, CompoundTag shipment, Entity actor,
                                         CompoundTag journal, long now, String terminalStatus) {
        String id = shipment.getString("id");
        journal.putString("status", terminalStatus);
        journal.putLong("completedGameTime", now);
        data.put(DELIVERY_JOURNAL, id + "_" + Math.max(1, journal.getInt("attempt")), journal);
        shipment.putString("status", "DELIVERED");
        shipment.putLong("deliveredGameTime", now);
        shipment.putBoolean("questEventPending", true);
        data.put(SHIPMENTS, id, shipment);
        actor.discard();
    }

    private static int insert(List<ItemStack> slots, Container container, ItemStack offered) {
        int original = offered.getCount();
        for (int slot = 0; slot < slots.size() && !offered.isEmpty(); slot++) {
            ItemStack stored = slots.get(slot);
            if (stored.isEmpty() || !ItemStack.isSameItemSameComponents(stored, offered)
                    || !container.canPlaceItem(slot, offered)) continue;
            int capacity = Math.min(Math.min(stored.getMaxStackSize(), offered.getMaxStackSize()),
                    container.getMaxStackSize()) - stored.getCount();
            int moved = Math.min(Math.max(0, capacity), offered.getCount());
            if (moved > 0) { stored.grow(moved); offered.shrink(moved); }
        }
        for (int slot = 0; slot < slots.size() && !offered.isEmpty(); slot++) {
            if (!slots.get(slot).isEmpty() || !container.canPlaceItem(slot, offered)) continue;
            int moved = Math.min(Math.min(offered.getCount(), offered.getMaxStackSize()), container.getMaxStackSize());
            if (moved <= 0) continue;
            ItemStack placed = offered.copy();
            placed.setCount(moved);
            slots.set(slot, placed);
            offered.shrink(moved);
        }
        return original - offered.getCount();
    }

    private static boolean loadManifest(ServerLevel level, ListTag manifest, Container container) {
        if (manifest.isEmpty() || manifest.size() > container.getContainerSize()) return false;
        container.clearContent();
        for (int i = 0; i < manifest.size(); i++) {
            ItemStack stack = ItemStack.parseOptional(level.registryAccess(), manifest.getCompound(i));
            if (stack.isEmpty()) return false;
            container.setItem(i, stack);
        }
        container.setChanged();
        return true;
    }

    private static ListTag encodeManifest(List<ItemStack> stacks, ServerLevel level) {
        ListTag list = new ListTag();
        for (ItemStack stack : stacks) {
            if (stack == null || stack.isEmpty()) continue;
            Tag encoded = stack.save(level.registryAccess());
            if (!(encoded instanceof CompoundTag compound)) return new ListTag();
            list.add(compound);
        }
        return list;
    }

    /**
     * Chooses a stable destination endpoint without opening unloaded chunks. Prefer a loaded
     * barrel that can accept the entire manifest, then an unloaded endpoint (which may gain
     * capacity before arrival), and finally a loaded-but-full endpoint that can wait for space.
     */
    private static BlockPos selectDestinationEndpoint(ServerLevel level, LivingSocietyData data,
                                                       CompoundTag settlement, BlockPos source,
                                                       List<ItemStack> manifest) {
        SettlementStockpileRegistry.pruneInvalidLoaded(level, data, settlement);
        List<BlockPos> positions = SettlementStockpileRegistry.positions(data, settlement).stream()
                .filter(pos -> !pos.equals(source))
                .sorted(Comparator.comparingLong(BlockPos::asLong)).toList();
        if (positions.isEmpty()) return null;

        java.util.Map<Long, Container> loaded = new java.util.HashMap<>();
        for (SettlementStockpileRegistry.StockpileContainer ref
                : SettlementStockpileRegistry.containers(level, data, settlement)) {
            loaded.put(ref.pos().asLong(), ref.container());
        }
        List<PhysicalCargoDestinationPolicy.Candidate> candidates = new ArrayList<>(positions.size());
        for (BlockPos pos : positions) {
            Container container = loaded.get(pos.asLong());
            boolean isLoaded = container != null;
            // An authored prefab location can still be present in the registry-derived position
            // list after its barrel was replaced. A loaded non-container is invalid, not an
            // unloaded endpoint that we should dispatch cargo toward.
            if (!isLoaded && level.hasChunkAt(pos)) continue;
            boolean accepts = isLoaded && canAcceptManifest(container, manifest);
            boolean locked = hasCargoEndpointLock(data, level.dimension().location().toString(), pos);
            candidates.add(new PhysicalCargoDestinationPolicy.Candidate(pos.asLong(), isLoaded, accepts, locked));
        }
        java.util.OptionalLong selected = PhysicalCargoDestinationPolicy.select(candidates);
        return selected.isPresent() ? BlockPos.of(selected.getAsLong()) : null;
    }

    private static boolean canAcceptManifest(Container destination, List<ItemStack> manifest) {
        List<ItemStack> planned = copyContainer(destination);
        for (ItemStack offered : manifest) {
            if (offered == null || offered.isEmpty()) continue;
            ItemStack remaining = offered.copy();
            int inserted = insert(planned, destination, remaining);
            if (inserted != offered.getCount() || !remaining.isEmpty()) return false;
        }
        return true;
    }

    private static SourceEndpoint findSource(ServerPlayer player, LivingSocietyData data,
                                             List<CompoundTag> settlements, CompoundTag destination,
                                             Item requestedItem, int requestedAmount) {
        SourceEndpoint best = null;
        double bestDistance = SOURCE_RANGE_SQUARED + 1.0D;
        String dimension = player.serverLevel().dimension().location().toString();
        String destinationKey = CivilizationSettlementLogisticsService.recordKey(destination);
        String destinationFaction = destination.getString("faction");
        for (CompoundTag settlement : settlements) {
            if (destinationKey.equals(CivilizationSettlementLogisticsService.recordKey(settlement))
                    || !destinationFaction.equals(settlement.getString("faction"))) continue;
            for (SettlementStockpileRegistry.StockpileContainer ref : SettlementStockpileRegistry.containers(
                    player.serverLevel(), data, settlement)) {
                double distance = player.blockPosition().distSqr(ref.pos());
                if (distance > SOURCE_RANGE_SQUARED || distance >= bestDistance
                        || hasCargoEndpointLock(data, dimension, ref.pos())) continue;
                int available = 0;
                for (int slot = 0; slot < ref.container().getContainerSize(); slot++) {
                    ItemStack stack = ref.container().getItem(slot);
                    if (!stack.isEmpty() && stack.getItem() == requestedItem) {
                        available = (int) Math.min(MAX_AMOUNT, (long) available + stack.getCount());
                    }
                }
                if (available < requestedAmount) continue;
                bestDistance = distance;
                best = new SourceEndpoint(settlement, ref.pos(), ref.container());
            }
        }
        return best;
    }

    /** A barrel is unavailable to either side of a new shipment while any existing cargo journal is ambiguous. */
    private static boolean hasCargoEndpointLock(LivingSocietyData data, String dimension, BlockPos pos) {
        return hasUnresolvedSourceDebit(data, dimension, pos)
                || hasDestinationReviewBlock(data, "", pos);
    }

    private static boolean hasUnresolvedSourceDebit(LivingSocietyData data, String dimension, BlockPos source) {
        for (CompoundTag shipment : data.list(SHIPMENTS)) {
            if (!dimension.equals(shipment.getString("dimension"))
                    || shipment.getLong("sourcePos") != source.asLong()) continue;
            if (PhysicalCargoShipmentPolicy.locksSource(shipment.getBoolean("sourceDebitVerified"),
                    shipment.getString("status"))) return true;
        }
        return false;
    }

    private static boolean hasDestinationReviewBlock(LivingSocietyData data, String currentShipmentId,
                                                     BlockPos destination) {
        for (CompoundTag shipment : data.list(SHIPMENTS)) {
            if (currentShipmentId.equals(shipment.getString("id"))
                    || shipment.getLong("destinationPos") != destination.asLong()) continue;
            if (PhysicalCargoShipmentPolicy.locksDestination(shipment.getString("status"))) return true;
        }
        for (CompoundTag journal : data.list(DELIVERY_JOURNAL)) {
            if (currentShipmentId.equals(journal.getString("shipmentId"))
                    || journal.getLong("destinationPos") != destination.asLong()) continue;
            if (PhysicalCargoShipmentPolicy.locksDestinationJournal(journal.getString("status"))) return true;
        }
        return false;
    }

    private static List<CompoundTag> settlementsInDimension(LivingSocietyData data, ServerLevel level) {
        String dimension = level.dimension().location().toString();
        return data.list("civilization_settlement").stream()
                .filter(record -> dimension.equals(record.getString("dimension")))
                .sorted(Comparator.comparing(CivilizationSettlementLogisticsService::recordKey)).toList();
    }

    private static void recordPendingQuestEvents(MinecraftServer server, LivingSocietyData data) {
        for (CompoundTag shipment : data.list(SHIPMENTS)) {
            if (!shipment.getBoolean("questEventPending")) continue;
            UUID owner = parseUuid(shipment.getString("ownerUuid"));
            ServerPlayer player = owner == null ? null : server.getPlayerList().getPlayer(owner);
            if (player == null) continue;
            QuestService.recordEvent(player, QuestEventType.CARGO_DELIVERED, shipment.getString("itemId"));
            shipment.putBoolean("questEventPending", false);
            shipment.putLong("questEventRecordedTick", server.getTickCount());
            data.put(SHIPMENTS, shipment.getString("id"), shipment);
        }
    }

    private static void pruneTerminalRecords(LivingSocietyData data) {
        List<CompoundTag> records = data.list(SHIPMENTS).stream()
                .sorted(Comparator.comparingLong(record -> record.getLong("createdGameTime"))).toList();
        int excess = records.size() - 256;
        if (excess <= 0) return;
        for (CompoundTag record : records) {
            if (excess <= 0) break;
            if (!terminal(record.getString("status")) || record.getBoolean("questEventPending")) continue;
            String id = record.getString("id");
            data.remove(SHIPMENTS, id);
            data.remove(DISPATCH_JOURNAL, id);
            for (CompoundTag deliveryJournal : data.list(DELIVERY_JOURNAL)) {
                if (id.equals(deliveryJournal.getString("shipmentId"))) {
                    data.remove(DELIVERY_JOURNAL, id + "_" + deliveryJournal.getInt("attempt"));
                }
            }
            excess--;
        }
    }

    private static void markAborted(LivingSocietyData data, CompoundTag shipment, String reason) {
        shipment.putString("status", "ABORTED_UNCHANGED");
        shipment.putString("recoveryResolution", reason);
        data.put(SHIPMENTS, shipment.getString("id"), shipment);
        CompoundTag journal = data.get(DISPATCH_JOURNAL, shipment.getString("id")).orElseGet(CompoundTag::new);
        journal.putString("status", "ABORTED_UNCHANGED");
        journal.putString("recoveryResolution", reason);
        data.put(DISPATCH_JOURNAL, shipment.getString("id"), journal);
    }

    private static void markReview(LivingSocietyData data, CompoundTag shipment, String reason) {
        shipment.putString("status", "REVIEW_REQUIRED");
        shipment.putString("recoveryResolution", reason);
        data.put(SHIPMENTS, shipment.getString("id"), shipment);
        CompoundTag journal = data.get(DISPATCH_JOURNAL, shipment.getString("id")).orElseGet(CompoundTag::new);
        journal.putString("status", "REVIEW_REQUIRED");
        journal.putString("recoveryResolution", reason);
        data.put(DISPATCH_JOURNAL, shipment.getString("id"), journal);
    }

    private static boolean terminal(String status) {
        return PhysicalCargoShipmentPolicy.isTerminal(status);
    }

    private static List<ItemStack> copyContainer(Container container) {
        List<ItemStack> result = new ArrayList<>(container.getContainerSize());
        for (int slot = 0; slot < container.getContainerSize(); slot++) result.add(container.getItem(slot).copy());
        return result;
    }

    private static List<ItemStack> copyStacks(List<ItemStack> stacks) {
        return stacks.stream().map(ItemStack::copy).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }

    private static void applyContainer(Container container, List<ItemStack> after) {
        for (int slot = 0; slot < Math.min(container.getContainerSize(), after.size()); slot++) {
            container.setItem(slot, after.get(slot).copy());
        }
        container.setChanged();
    }

    private static String fingerprint(List<ItemStack> stacks, ServerLevel level) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (int slot = 0; slot < stacks.size(); slot++) {
                digest.update(Integer.toString(slot).getBytes(StandardCharsets.UTF_8));
                digest.update((byte) 0);
                Tag encoded = stacks.get(slot).save(level.registryAccess());
                digest.update(encoded.toString().getBytes(StandardCharsets.UTF_8));
                digest.update((byte) 0xff);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 unavailable", impossible);
        }
    }

    private static float yawTowards(BlockPos from, RouteSurface to) {
        double dx = to.x() - from.getX();
        double dz = to.z() - from.getZ();
        return dx == 0.0D && dz == 0.0D ? 0.0F
                : (float) (Math.atan2(dz, dx) * (180.0D / Math.PI) - 90.0D);
    }

    private static BlockPos surfacePosition(RouteSurface surface) {
        return new BlockPos(surface.x(), surface.y(), surface.z());
    }

    private static String tagFor(String id) { return TAG_PREFIX + id; }

    private static UUID parseUuid(String raw) {
        try { return raw == null || raw.isBlank() ? null : UUID.fromString(raw); }
        catch (IllegalArgumentException invalid) { return null; }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Entity entity = event.getEntity();
        String tag = entity.getTags().stream().filter(value -> value.startsWith(TAG_PREFIX)).findFirst().orElse(null);
        if (tag == null) return;
        String shipmentId = tag.substring(TAG_PREFIX.length());
        CompoundTag shipment = LivingSocietyData.get(level.getServer()).get(SHIPMENTS, shipmentId).orElse(null);
        if (shipment == null || terminal(shipment.getString("status"))
                || !entity.getUUID().toString().equals(shipment.getString("actorUuid"))) {
            entity.discard();
            return;
        }
    }

    /** Prevent direct player edits to a barrel while a cross-inventory recovery is unresolved. */
    @SubscribeEvent
    public static void onLockedStockpileInteract(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide) return;
        ServerLevel level = player.serverLevel();
        BlockPos pos = event.getPos();
        LivingSocietyData data = LivingSocietyData.get(level.getServer());
        String dimension = level.dimension().location().toString();
        boolean locked = hasUnresolvedSourceDebit(data, dimension, pos)
                || hasDestinationReviewBlock(data, "", pos);
        if (!locked) return;
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
        player.sendSystemMessage(Component.literal("That settlement barrel is temporarily locked while an interrupted cargo transfer awaits review."));
    }

    @SubscribeEvent
    public static void onCargoInteract(PlayerInteractEvent.EntityInteract event) {
        if (isCargoCart(event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public static void onCargoInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (isCargoCart(event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public static void onCargoAttack(AttackEntityEvent event) {
        if (isCargoCart(event.getTarget())) event.setCanceled(true);
    }

    private static boolean isCargoCart(Entity entity) {
        return entity.getTags().stream().anyMatch(tag -> tag.startsWith(TAG_PREFIX));
    }

    private record SourceEndpoint(CompoundTag settlement, BlockPos pos, Container container) {}
    private record RouteSurface(int x, int y, int z, int cost) {}

}
