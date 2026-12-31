package com.ancientbuilders.civilization;

import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Visible, best-effort physical manifestations of persistent same-dimension shipments.
 * The shipment ledger remains authoritative for cargo; the minecart is deliberately empty.
 * Marker movement uses bounded A* over safe columns in naturally loaded chunks only. Long targets
 * are approached through successive local segments, and saved actors in unloaded chunks are not
 * duplicated. This service never requests a chunk ticket or treats unloaded terrain as traversable.
 */
@EventBusSubscriber(modid = "ancientbuilders", bus = EventBusSubscriber.Bus.GAME)
public final class PhysicalCaravanService {
    private static final String TRANSIT = "settlement_logistics_transit";
    private static final String GLOBAL = "global";
    private static final String TAG_PREFIX = "ancientbuilders_caravan_";
    private static final int PULSE_TICKS = 20;
    private static final int MAX_ACTORS_PER_LEVEL_PULSE = 24;
    private static final int MAX_LOCAL_ROUTE_SAMPLES = 289;
    private static final int MAX_LOCAL_ROUTE_SPAN = 12;
    private static final long ROUTE_REPLAN_INTERVAL_TICKS = 100L;
    private static final long BLOCKED_ROUTE_RETRY_TICKS = 100L;
    private static final int MAX_TARGET_DRIFT_BLOCKS = 4;
    private static int scanCursor;

    private PhysicalCaravanService() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % PULSE_TICKS != 0L) return;
        tick(server);
    }

    public static void tick(MinecraftServer server) {
        if (server == null) return;
        LivingSocietyData data = LivingSocietyData.get(server);
        CompoundTag transit = data.get(TRANSIT, GLOBAL).orElse(null);
        if (transit == null) return;
        ListTag shipments = transit.getList("shipments", Tag.TAG_COMPOUND);
        if (shipments.isEmpty()) return;

        long now = server.overworld().getDayTime();
        boolean changed = false;
        int start = shipments.isEmpty() ? 0 : Math.floorMod(scanCursor, shipments.size());
        for (ServerLevel level : server.getAllLevels()) {
            String dimension = level.dimension().location().toString();
            int processed = 0;
            for (int offset = 0; offset < shipments.size() && processed < MAX_ACTORS_PER_LEVEL_PULSE; offset++) {
                int index = (start + offset) % shipments.size();
                CompoundTag shipment = shipments.getCompound(index);
                if (!dimension.equals(shipment.getString("dimension"))) continue;
                if (shipment.getInt("amount") <= 0) continue;
                processed++;

                BlockPos source = settlementCenter(data, shipment, "source", "sourceCenter");
                BlockPos destination = settlementCenter(data, shipment, "destination", "destinationCenter");
                if (source == null || destination == null || source.equals(destination)) continue;

                long departure = shipment.contains("departureGameTime")
                        ? shipment.getLong("departureGameTime")
                        : shipment.getLong("departureDay") * 24_000L;
                long arrival = shipment.contains("arrivalGameTime")
                        ? shipment.getLong("arrivalGameTime")
                        : shipment.getLong("arrivalDay") * 24_000L;
                double progress = CaravanRouteGeometry.progress(departure, arrival, now);
                CaravanRouteGeometry.Point point = CaravanRouteGeometry.sample(
                        source.getX(), source.getZ(), destination.getX(), destination.getZ(), progress);
                int x = floor(point.x());
                int z = floor(point.z());
                String actorId = shipment.getString("physicalActorUuid");
                UUID actorUuid = parseUuid(actorId);
                Entity actor = actorUuid == null ? null : level.getEntity(actorUuid);
                BlockPos savedActorPosition = actorUuid == null ? null : BlockPos.containing(
                        shipment.getDouble("physicalX"), shipment.getDouble("physicalY"),
                        shipment.getDouble("physicalZ"));
                BlockPos routeOrigin = actor instanceof Minecart cart ? cart.blockPosition() : savedActorPosition;
                if (actor == null && actorUuid != null && savedActorPosition != null
                        && CaravanRoutePlanPolicy.shouldWaitForSavedActor(
                        true, level.hasChunkAt(savedActorPosition), false)) {
                    // The entity is still in an unloaded chunk. Do not create a second marker at
                    // the abstract route point while the original entity is waiting to load.
                    continue;
                }

                // Prefer the current abstract route point when its terrain is loaded. When that
                // point lies beyond loaded terrain, choose a bounded intermediate goal from the
                // actual cart/last-saved position so the marker can keep moving through local
                // segments without loading or teleporting across unknown chunks.
                RouteSurface surface = findSafeSurface(level, x, z);
                if (surface == null && routeOrigin != null) {
                    CaravanRoutePlanPolicy.SegmentTarget localGoal = CaravanRoutePlanPolicy.nextSegmentTarget(
                            routeOrigin.getX(), routeOrigin.getZ(), x, z, MAX_LOCAL_ROUTE_SPAN);
                    surface = findSafeSurface(level, localGoal.x(), localGoal.z());
                }
                if (surface == null) continue;
                boolean recoveringSavedActor = false;
                if (actor instanceof Minecart cart) {
                    // Only route through terrain that is already loaded. If the local segment is
                    // blocked or incomplete, leave the actor in place and retry on a later pulse.
                    RouteSurface planned = planLoadedSegment(level, cart.blockPosition(), surface,
                            shipment, server.getTickCount());
                    if (planned == null) continue;
                    surface = planned;
                } else if (actorUuid != null) {
                    // The previous cart may simply be saved in an unloaded chunk. Never create a
                    // second marker at the abstract progress point while the original chunk is
                    // still unloaded: allow Minecraft to load its saved entity first.
                    BlockPos previous = savedActorPosition;
                    if (previous == null) continue;
                    RouteSurface recovered = findSafeSurface(level, previous.getX(), previous.getZ());
                    if (recovered == null) continue;
                    surface = planLoadedSegment(level, previous, surface, shipment, server.getTickCount());
                    if (surface == null) continue;
                    recoveringSavedActor = true;
                }
                double routeX = surface.x() + 0.5D;
                double routeZ = surface.z() + 0.5D;
                double y = Math.max(level.getMinBuildHeight() + 1.0D, surface.y() + 0.10D);
                float routeYaw = actor instanceof Minecart cart
                        ? yawTowards(cart.blockPosition(), surface, point.yaw())
                        : recoveringSavedActor && savedActorPosition != null
                        ? yawTowards(savedActorPosition, surface, point.yaw()) : point.yaw();

                if (actor instanceof Minecart cart) {
                    moveCart(cart, routeX, y, routeZ, routeYaw);
                    advanceStoredRouteIndex(shipment);
                    recordWitnesses(level, cart, shipment, data);
                    shipment.putDouble("physicalX", routeX);
                    shipment.putDouble("physicalY", y);
                    shipment.putDouble("physicalZ", routeZ);
                    shipment.putLong("physicalLastTick", server.getTickCount());
                    shipments.set(index, shipment);
                    changed = true;
                } else {
                    Minecart cart = EntityType.MINECART.create(level);
                    if (cart == null) continue;
                    cart.setPos(routeX, y, routeZ);
                    cart.setNoGravity(true);
                    cart.setInvulnerable(true);
                    cart.setSilent(true);
                    cart.setDeltaMovement(Vec3.ZERO);
                    cart.setYRot(point.yaw());
                    cart.setCustomName(Component.literal(displayName(shipment)));
                    cart.setCustomNameVisible(true);
                    cart.addTag(tagFor(shipment.getLong("id")));

                    // Record the replacement UUID before publishing the entity. If an older
                    // copy later loads from an unloaded chunk, its join hook rejects it.
                    shipment.putString("physicalActorUuid", cart.getUUID().toString());
                    shipment.putDouble("physicalX", routeX);
                    shipment.putDouble("physicalY", y);
                    shipment.putDouble("physicalZ", routeZ);
                    shipment.putLong("physicalLastTick", server.getTickCount());
                    shipment.putInt("physicalSpawnCount", Math.min(1_000_000,
                            shipment.getInt("physicalSpawnCount") + 1));
                    shipments.set(index, shipment);
                    changed = true;
                    data.put(TRANSIT, GLOBAL, transit);
                    if (!level.addFreshEntity(cart)) {
                        shipment.remove("physicalActorUuid");
                        shipments.set(index, shipment);
                    } else {
                        if (recoveringSavedActor) {
                            shipment.putInt("physicalActorRecoveryCount", Math.min(1_000_000,
                                    shipment.getInt("physicalActorRecoveryCount") + 1));
                            advanceStoredRouteIndex(shipment);
                            shipments.set(index, shipment);
                        }
                        recordWitnesses(level, cart, shipment, data);
                    }
                }
            }
        }
        scanCursor = shipments.isEmpty() ? 0 : (start + MAX_ACTORS_PER_LEVEL_PULSE) % shipments.size();
        if (changed) {
            transit.put("shipments", shipments);
            data.put(TRANSIT, GLOBAL, transit);
        }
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

    /** Checks exactly one column, and only after confirming its chunk is already loaded. */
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
                || !feetState.getFluidState().isEmpty()
                || !headState.getFluidState().isEmpty()
                || isHazardous(groundState) || isHazardous(feetState) || isHazardous(headState)) return null;
        String groundId = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(groundState.getBlock()).toString();
        return new RouteSurface(x, y, z, CaravanTerrainTraversalPolicy.cost(groundId));
    }

    private static boolean isHazardous(net.minecraft.world.level.block.state.BlockState state) {
        var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id != null && CaravanTerrainSafetyPolicy.isHazardousBlock(id.toString());
    }

    /**
     * Uses a bounded A* search over a small local window. This is deliberately not a global
     * chunk-scanning route graph: absent/unloaded columns are treated as unknown, not as air.
     */
    private static RouteSurface planLoadedSegment(ServerLevel level, BlockPos actorPosition,
                                                   RouteSurface target, CompoundTag shipment, long nowTick) {
        if (level == null || actorPosition == null || target == null) return null;
        int startX = actorPosition.getX();
        int startZ = actorPosition.getZ();
        if (startX == target.x() && startZ == target.z()) return target;

        ListTag savedRoute = shipment.getList("physicalRouteWaypoints", Tag.TAG_COMPOUND);
        int savedIndex = shipment.getInt("physicalRouteIndex");
        if (CaravanRoutePlanPolicy.canReuse(shipment.getString("physicalRoutePlanStatus"), nowTick,
                shipment.getLong("physicalRoutePlanTick"), target.x(), target.z(),
                shipment.getInt("physicalRouteTargetX"), shipment.getInt("physicalRouteTargetZ"),
                savedIndex, savedRoute.size(), ROUTE_REPLAN_INTERVAL_TICKS, MAX_TARGET_DRIFT_BLOCKS)) {
            CompoundTag waypoint = savedRoute.getCompound(savedIndex);
            int waypointX = waypoint.getInt("x");
            int waypointZ = waypoint.getInt("z");
            RouteSurface safe = findSafeSurfaceAt(level, waypointX, waypointZ);
            if (safe != null && safe.y() == waypoint.getInt("y")) return safe;
            // A block changed or its chunk unloaded after planning. Discard the stale segment;
            // the planner below will sample only the currently loaded safe columns again.
            shipment.remove("physicalRouteWaypoints");
            shipment.putInt("physicalRouteIndex", 0);
            shipment.putString("physicalRoutePlanStatus", "invalidated_loaded_path");
        }
        if ("waiting_for_loaded_safe_path".equals(shipment.getString("physicalRoutePlanStatus"))
                && !CaravanRoutePlanPolicy.shouldRetry(nowTick, shipment.getLong("physicalRoutePlanTick"),
                BLOCKED_ROUTE_RETRY_TICKS)) return null;

        CaravanRoutePlanPolicy.SegmentTarget segment = CaravanRoutePlanPolicy.nextSegmentTarget(
                startX, startZ, target.x(), target.z(), MAX_LOCAL_ROUTE_SPAN);
        RouteSurface segmentTarget = findSafeSurface(level, segment.x(), segment.z());
        if (segmentTarget == null) {
            shipment.putString("physicalRoutePlanStatus", "waiting_for_loaded_safe_path");
            shipment.putLong("physicalRoutePlanTick", nowTick);
            return null;
        }

        RouteSurface start = findSafeSurface(level, startX, startZ);
        if (start == null) {
            shipment.putString("physicalRoutePlanStatus", "waiting_for_loaded_safe_path");
            shipment.putLong("physicalRoutePlanTick", nowTick);
            return null;
        }
        int minX = Math.min(start.x(), segmentTarget.x()) - 2;
        int maxX = Math.max(start.x(), segmentTarget.x()) + 2;
        int minZ = Math.min(start.z(), segmentTarget.z()) - 2;
        int maxZ = Math.max(start.z(), segmentTarget.z()) + 2;
        long sampleArea = (long) (maxX - minX + 1) * (maxZ - minZ + 1);
        if (sampleArea > MAX_LOCAL_ROUTE_SAMPLES) {
            shipment.putString("physicalRoutePlanStatus", "waiting_for_loaded_safe_path");
            shipment.putLong("physicalRoutePlanTick", nowTick);
            return null;
        }

        List<CaravanTerrainRoutePlanner.Cell> cells = new ArrayList<>((int) sampleArea);
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                RouteSurface candidate = findSafeSurfaceAt(level, x, z);
                if (candidate != null) {
                    cells.add(new CaravanTerrainRoutePlanner.Cell(candidate.x(), candidate.y(), candidate.z(),
                            true, candidate.traversalCost()));
                }
            }
        }
        // The exact target was already proven safe by findSafeSurface. Keep it in the graph even
        // if the narrow sample loop changed between checks; never invent a safe cell.
        if (cells.stream().noneMatch(cell -> cell.x() == segmentTarget.x() && cell.z() == segmentTarget.z())) {
            cells.add(new CaravanTerrainRoutePlanner.Cell(segmentTarget.x(), segmentTarget.y(), segmentTarget.z(),
                    true, segmentTarget.traversalCost()));
        }
        if (cells.stream().noneMatch(cell -> cell.x() == start.x() && cell.z() == start.z())) {
            cells.add(new CaravanTerrainRoutePlanner.Cell(start.x(), start.y(), start.z(),
                    true, start.traversalCost()));
        }
        CaravanTerrainRoutePlanner.Plan plan = CaravanTerrainRoutePlanner.plan(cells,
                new CaravanTerrainRoutePlanner.Point(start.x(), start.y(), start.z()),
                new CaravanTerrainRoutePlanner.Point(segmentTarget.x(), segmentTarget.y(), segmentTarget.z()), 384, 1);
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
        // Advance only to the next adjacent cell. A distant shipment target is approached in
        // bounded local segments; a loaded cart never teleports across an unloaded interval.
        CaravanTerrainRoutePlanner.Point next = plan.waypoints().size() > 1
                ? plan.waypoints().get(1) : plan.waypoints().get(0);
        return findSafeSurfaceAt(level, next.x(), next.z());
    }

    private static void advanceStoredRouteIndex(CompoundTag shipment) {
        ListTag route = shipment.getList("physicalRouteWaypoints", Tag.TAG_COMPOUND);
        int next = shipment.getInt("physicalRouteIndex");
        if (next > 0 && next < route.size()) shipment.putInt("physicalRouteIndex", next + 1);
    }

    private static float yawTowards(BlockPos from, RouteSurface destination, float fallback) {
        if (from == null || destination == null) return fallback;
        double dx = destination.x() - from.getX();
        double dz = destination.z() - from.getZ();
        if (dx == 0.0D && dz == 0.0D) return fallback;
        return (float) (Math.atan2(dz, dx) * (180.0D / Math.PI) - 90.0D);
    }

    private record RouteSurface(int x, int y, int z, int traversalCost) {
        private RouteSurface {
            traversalCost = Math.max(0, Math.min(40, traversalCost));
        }
    }

    /** A player receives one durable witness event per visible shipment marker. */
    private static void recordWitnesses(ServerLevel level, Minecart cart, CompoundTag shipment,
                                        LivingSocietyData data) {
        long shipmentId = shipment.getLong("id");
        String shipmentKey = Long.toUnsignedString(shipmentId);
        String resource = shipment.getString("resource");
        for (var player : level.getServer().getPlayerList().getPlayers()) {
            if (player.serverLevel() != level || player.distanceToSqr(cart) > 24.0D * 24.0D) continue;
            String key = player.getUUID() + "|" + shipmentKey;
            CompoundTag record = new CompoundTag();
            record.putLong("shipmentId", shipmentId);
            record.putString("dimension", level.dimension().location().toString());
            record.putString("resource", resource);
            record.putLong("witnessedTick", level.getServer().getTickCount());
            if (data.putIfAbsent("caravan_observed", key, record)) {
                com.ancientbuilders.quest.QuestService.recordEvent(player,
                        com.ancientbuilders.quest.QuestEventType.CARAVAN_WITNESSED, resource);
            }
        }
    }

    /** Removes an actor immediately when its shipment is consumed while its entity is loaded. */
    public static void discardLoadedActor(MinecraftServer server, CompoundTag shipment) {
        if (server == null || shipment == null) return;
        UUID id = parseUuid(shipment.getString("physicalActorUuid"));
        if (id == null) return;
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(id);
            if (entity != null) {
                entity.discard();
                return;
            }
        }
    }

    /** Route markers are scenery, not player vehicles or destructible loot sources. */
    @SubscribeEvent
    public static void onMarkerInteract(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!isCaravanMarker(event.getTarget())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
    }

    @SubscribeEvent
    public static void onMarkerInteract(PlayerInteractEvent.EntityInteract event) {
        if (!isCaravanMarker(event.getTarget())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
    }

    @SubscribeEvent
    public static void onMarkerAttack(AttackEntityEvent event) {
        if (isCaravanMarker(event.getTarget())) event.setCanceled(true);
    }

    private static boolean isCaravanMarker(Entity entity) {
        return entity instanceof Minecart
                && entity.getTags().stream().anyMatch(tag -> tag.startsWith(TAG_PREFIX));
    }

    /** Stale, duplicated or completed cart entities are removed when their chunks naturally load. */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Entity entity = event.getEntity();
        if (!(entity instanceof Minecart)) return;
        String actorTag = entity.getTags().stream().filter(tag -> tag.startsWith(TAG_PREFIX)).findFirst().orElse(null);
        if (actorTag == null) return;
        long shipmentId;
        try {
            shipmentId = Long.parseUnsignedLong(actorTag.substring(TAG_PREFIX.length()), 36);
        } catch (NumberFormatException invalidTag) {
            entity.discard();
            return;
        }
        ListTag shipments = LivingSocietyData.get(level.getServer())
                .get(TRANSIT, GLOBAL).map(tag -> tag.getList("shipments", Tag.TAG_COMPOUND)).orElseGet(ListTag::new);
        for (int index = 0; index < shipments.size(); index++) {
            CompoundTag shipment = shipments.getCompound(index);
            if (shipment.getLong("id") != shipmentId
                    || !level.dimension().location().toString().equals(shipment.getString("dimension"))) continue;
            if (shipment.getInt("amount") > 0
                    && entity.getUUID().toString().equals(shipment.getString("physicalActorUuid"))) return;
            entity.discard();
            return;
        }
        // The shipment has already arrived, been cancelled or been compacted from the ledger.
        entity.discard();
    }

    private static void moveCart(Minecart cart, double x, double y, double z, float yaw) {
        cart.setNoGravity(true);
        cart.setInvulnerable(true);
        cart.setSilent(true);
        cart.setDeltaMovement(Vec3.ZERO);
        cart.setPos(x, y, z);
        cart.setYRot(yaw);
        cart.setXRot(0.0F);
    }

    private static BlockPos settlementCenter(LivingSocietyData data, CompoundTag shipment,
                                             String keyField, String centerField) {
        if (shipment.contains(centerField)) return BlockPos.of(shipment.getLong(centerField));
        String wanted = shipment.getString(keyField);
        for (CompoundTag settlement : data.list("civilization_settlement")) {
            if (wanted.equals(CivilizationSettlementLogisticsService.recordKey(settlement))) {
                return BlockPos.of(settlement.getLong("center"));
            }
        }
        return null;
    }

    private static String displayName(CompoundTag shipment) {
        String faction = shipment.getString("faction");
        String resource = shipment.getString("resource");
        int amount = Math.max(0, shipment.getInt("amount"));
        String cleanFaction = faction.length() > 28 ? faction.substring(0, 28) : faction;
        return cleanFaction + " Caravan · " + resource + " ×" + amount;
    }

    private static String tagFor(long id) {
        return TAG_PREFIX + Long.toUnsignedString(id, 36);
    }

    private static UUID parseUuid(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    private static int floor(double value) {
        return (int) Math.floor(value);
    }
}
