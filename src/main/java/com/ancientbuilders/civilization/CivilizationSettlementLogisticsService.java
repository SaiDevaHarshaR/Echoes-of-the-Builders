package com.ancientbuilders.civilization;

import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Persistent inter-settlement reserve allocation and caravan simulation.
 * Shipments move existing reserve units only. PhysicalCaravanService may add an empty visual
 * minecart actor; the shipment record remains the sole cargo ledger and no chunks are force-loaded.
 */
public final class CivilizationSettlementLogisticsService {
    private static final String LOGISTICS = "settlement_logistics";
    private static final String CLOCK = "settlement_logistics_clock";
    private static final String TRANSIT = "settlement_logistics_transit";
    private static final String GLOBAL = "global";
    private static final List<String> RESOURCES = List.of("food", "timber", "stone", "metal", "arcane");
    private static final int MAX_RECENT_ROUTES = 8;
    private static final int MAX_TRANSIT_SHIPMENTS = 2_048;

    private CivilizationSettlementLogisticsService() {}

    public static void simulate(MinecraftServer server, LivingSocietyData data) {
        if (server == null || data == null) return;
        long day = Math.max(0L, server.overworld().getDayTime() / 24_000L);
        CompoundTag clock = data.get(CLOCK, GLOBAL).orElseGet(CompoundTag::new);
        if (day <= clock.getLong("day")) return;

        CompoundTag transit = data.get(TRANSIT, GLOBAL).orElseGet(CompoundTag::new);
        ListTag shipments = transit.getList("shipments", Tag.TAG_COMPOUND);
        List<CompoundTag> factions = data.list("civilization_faction").stream()
                .sorted(Comparator.comparing(tag -> tag.getString("dimension") + "|" + tag.getString("name")))
                .toList();
        int dispatchedRoutes = 0;
        int arrivedRoutes = 0;

        for (CompoundTag faction : factions) {
            String dimension = faction.getString("dimension");
            String factionName = faction.getString("name");
            String factionKey = dimension + "|" + factionName;
            List<CompoundTag> settlements = data.list("civilization_settlement").stream()
                    .filter(tag -> dimension.equals(tag.getString("dimension"))
                            && factionName.equals(tag.getString("faction")))
                    .sorted(Comparator.comparing(CivilizationSettlementLogisticsService::recordKey))
                    .toList();
            if (settlements.isEmpty()) continue;

            Map<String, CompoundTag> ledgers = ensureLedgers(server, data, faction, settlements, shipments);
            processRouteEvents(shipments, dimension, factionName, day, server.overworld().getSeed());
            int arrivedForFaction = arriveDueShipments(server, shipments, ledgers, dimension, factionName, day, server.overworld().getDayTime());
            arrivedRoutes += arrivedForFaction;

            Map<String, CompoundTag> settlementByKey = new HashMap<>();
            List<SettlementCaravanPlanner.StockSite> sites = new ArrayList<>();
            for (CompoundTag settlement : settlements) {
                String key = recordKey(settlement);
                settlementByKey.put(key, settlement);
                CompoundTag ledger = ledgers.get(key);
                if (ledger == null) continue;
                Map<String, Integer> stocks = new HashMap<>();
                Map<String, Integer> incoming = new HashMap<>();
                for (String resource : RESOURCES) {
                    stocks.put(resource, ledger.getInt(resource));
                    incoming.put(resource, transitIncomingTotal(shipments, dimension, factionName, key, resource));
                }
                sites.add(new SettlementCaravanPlanner.StockSite(key,
                        Math.max(1, settlement.getInt("residentCount")), stocks, incoming));
            }

            List<SettlementCaravanPlanner.Transfer> transfers = SettlementCaravanPlanner.plan(sites, RESOURCES);
            int dispatchedForFaction = 0;
            for (SettlementCaravanPlanner.Transfer transfer : transfers) {
                if (shipments.size() >= MAX_TRANSIT_SHIPMENTS) break;
                CompoundTag source = ledgers.get(transfer.sourceId());
                CompoundTag destination = ledgers.get(transfer.destinationId());
                CompoundTag sourceSettlement = settlementByKey.get(transfer.sourceId());
                CompoundTag destinationSettlement = settlementByKey.get(transfer.destinationId());
                if (source == null || destination == null || sourceSettlement == null || destinationSettlement == null) continue;

                String resourceKey = transfer.resource();
                int available = Math.max(0, source.getInt(resourceKey));
                int moved = Math.min(transfer.amount(), available);
                if (moved < 1) continue;
                long distance = distanceBlocks(sourceSettlement, destinationSettlement);
                int travelDays = SettlementCaravanPlanner.travelDays(distance);

                source.putInt(resourceKey, available - moved);
                recordRoute(source, day, transfer.destinationId(), resourceKey, moved, "dispatched");
                shipments.add(createShipment(transit, dimension, factionName, transfer,
                        moved, day, travelDays, distance, sourceSettlement, destinationSettlement,
                        server.overworld().getDayTime()));
                ledgers.put(transfer.sourceId(), source);
                dispatchedForFaction++;
                dispatchedRoutes++;
            }

            for (Map.Entry<String, CompoundTag> ledgerEntry : ledgers.entrySet()) {
                CompoundTag ledger = ledgerEntry.getValue();
                ledger.putLong("lastSimulatedDay", day);
                data.put(LOGISTICS, ledgerEntry.getKey(), ledger);
            }
            for (String resource : RESOURCES) {
                long total = ledgers.values().stream().mapToLong(ledger -> Math.max(0, ledger.getInt(resource))).sum()
                        + transitTotal(shipments, dimension, factionName, resource);
                int aggregate = (int) Math.min(resourceCap(resource), total);
                // Aggregate reserves include stock in storage ledgers and cargo currently in transit.
                faction.putInt("supply_" + resource, aggregate);
                faction.putInt("distributed_" + resource, aggregate);
            }
            faction.putLong("lastCaravanDay", day);
            faction.putInt("lastCaravanTransfers", dispatchedForFaction);
            faction.putInt("lastCaravanArrivals", arrivedForFaction);
            data.put("civilization_faction", factionKey, faction);
        }

        transit.put("shipments", shipments);
        transit.putLong("lastSimulationDay", day);
        transit.putInt("pendingShipments", shipments.size());
        data.put(TRANSIT, GLOBAL, transit);
        clock.putLong("day", day);
        clock.putInt("lastDispatchedRouteCount", dispatchedRoutes);
        clock.putInt("lastArrivedRouteCount", arrivedRoutes);
        data.put(CLOCK, GLOBAL, clock);
    }

    private static Map<String, CompoundTag> ensureLedgers(MinecraftServer server, LivingSocietyData data, CompoundTag faction,
                                                           List<CompoundTag> settlements, ListTag shipments) {
        Map<String, CompoundTag> ledgers = new HashMap<>();
        boolean anyExisting = false;
        for (CompoundTag settlement : settlements) {
            String key = recordKey(settlement);
            CompoundTag existing = data.get(LOGISTICS, key).orElse(null);
            if (existing != null) anyExisting = true;
            else {
                existing = new CompoundTag();
                existing.putString("dimension", settlement.getString("dimension"));
                existing.putString("faction", settlement.getString("faction"));
                existing.putLong("center", settlement.getLong("center"));
                existing.putInt("population", Math.max(1, settlement.getInt("residentCount")));
                for (String resource : RESOURCES) existing.putInt(resource, 0);
            }
            existing.putInt("population", Math.max(1, settlement.getInt("residentCount")));
            ledgers.put(key, existing);
        }

        String dimension = faction.getString("dimension");
        String factionName = faction.getString("name");
        if (!anyExisting) {
            for (String resource : RESOURCES) {
                long inTransit = transitTotal(shipments, dimension, factionName, resource);
                long availableToDistribute = Math.max(0L, faction.getInt("supply_" + resource) - inTransit);
                distributeInitial(ledgers, settlements, resource, availableToDistribute);
            }
        } else {
            for (String resource : RESOURCES) {
                long currentTotal = ledgers.values().stream().mapToLong(tag -> Math.max(0, tag.getInt(resource))).sum()
                        + transitTotal(shipments, dimension, factionName, resource);
                long desiredTotal = Math.max(0, faction.getInt("supply_" + resource));
                long delta = desiredTotal - currentTotal;
                if (delta > 0L) {
                    distributeAdditional(ledgers, settlements, resource, delta);
                } else if (delta < 0L) {
                    long remaining = withdraw(ledgers, resource, -delta);
                    if (remaining > 0L) withdrawTransit(server, shipments, dimension, factionName, resource, remaining);
                }
            }
        }
        return ledgers;
    }

    private static void distributeInitial(Map<String, CompoundTag> ledgers, List<CompoundTag> settlements,
                                           String resource, long total) {
        long population = Math.max(1L, settlements.stream()
                .mapToLong(tag -> Math.max(1, tag.getInt("residentCount"))).sum());
        long remaining = total;
        for (int index = 0; index < settlements.size(); index++) {
            CompoundTag settlement = settlements.get(index);
            CompoundTag ledger = ledgers.get(recordKey(settlement));
            long share = index == settlements.size() - 1 ? remaining
                    : total * Math.max(1, settlement.getInt("residentCount")) / population;
            int amount = (int) Math.min(1_000_000L, Math.max(0L, share));
            ledger.putInt(resource, amount);
            remaining -= amount;
        }
    }

    private static void distributeAdditional(Map<String, CompoundTag> ledgers, List<CompoundTag> settlements,
                                              String resource, long amount) {
        long population = Math.max(1L, settlements.stream()
                .mapToLong(tag -> Math.max(1, tag.getInt("residentCount"))).sum());
        long remaining = amount;
        for (int index = 0; index < settlements.size(); index++) {
            CompoundTag settlement = settlements.get(index);
            CompoundTag ledger = ledgers.get(recordKey(settlement));
            long share = index == settlements.size() - 1 ? remaining
                    : amount * Math.max(1, settlement.getInt("residentCount")) / population;
            int add = (int) Math.min(1_000_000L - ledger.getInt(resource), Math.max(0L, share));
            ledger.putInt(resource, ledger.getInt(resource) + add);
            remaining -= add;
        }
        if (remaining > 0L && !settlements.isEmpty()) {
            CompoundTag last = ledgers.get(recordKey(settlements.get(settlements.size() - 1)));
            long capacity = 1_000_000L - last.getInt(resource);
            int add = (int) Math.min(capacity, remaining);
            last.putInt(resource, last.getInt(resource) + add);
        }
    }

    /** Returns the amount still to withdraw after all physical ledger balances are exhausted. */
    private static long withdraw(Map<String, CompoundTag> ledgers, String resource, long amount) {
        long remaining = amount;
        List<Map.Entry<String, CompoundTag>> ordered = ledgers.entrySet().stream()
                .sorted(Map.Entry.comparingByKey()).toList();
        while (remaining > 0L) {
            int availableSites = (int) ordered.stream().filter(entry -> entry.getValue().getInt(resource) > 0).count();
            if (availableSites == 0) break;
            long perSite = Math.max(1L, remaining / availableSites);
            boolean changed = false;
            for (Map.Entry<String, CompoundTag> entry : ordered) {
                CompoundTag ledger = entry.getValue();
                int stock = ledger.getInt(resource);
                if (stock <= 0) continue;
                int remove = (int) Math.min(stock, Math.min(perSite, remaining));
                ledger.putInt(resource, stock - remove);
                remaining -= remove;
                changed = true;
                if (remaining <= 0L) break;
            }
            if (!changed) break;
        }
        return remaining;
    }

    private static void withdrawTransit(MinecraftServer server, ListTag shipments, String dimension, String faction,
                                        String resource, long amount) {
        long remaining = amount;
        for (int index = 0; index < shipments.size() && remaining > 0L; index++) {
            CompoundTag shipment = shipments.getCompound(index);
            if (!dimension.equals(shipment.getString("dimension"))
                    || !faction.equals(shipment.getString("faction"))
                    || !resource.equals(shipment.getString("resource"))) continue;
            int cargo = Math.max(0, shipment.getInt("amount"));
            int removed = (int) Math.min(cargo, remaining);
            shipment.putInt("amount", cargo - removed);
            remaining -= removed;
            if (shipment.getInt("amount") <= 0) {
                PhysicalCaravanService.discardLoadedActor(server, shipment);
                shipments.remove(index--);
            } else {
                shipments.set(index, shipment);
            }
        }
    }

    /** Applies deterministic daily incidents without deleting cargo or requiring loaded chunks. */
    private static void processRouteEvents(ListTag shipments, String dimension, String faction,
                                           long day, long worldSeed) {
        for (int index = 0; index < shipments.size(); index++) {
            CompoundTag shipment = shipments.getCompound(index);
            if (!dimension.equals(shipment.getString("dimension"))
                    || !faction.equals(shipment.getString("faction"))
                    || shipment.getLong("lastRouteCheckDay") >= day
                    || shipment.getLong("departureDay") >= day) continue;
            boolean delayed = "delayed".equals(shipment.getString("routeStatus"));
            CaravanRouteEventPlanner.Event event = CaravanRouteEventPlanner.evaluate(worldSeed,
                    shipment.getLong("id"), day, dimension, shipment.getLong("distanceBlocks"),
                    shipment.getInt("delayCount"), delayed);
            shipment.putLong("lastRouteCheckDay", day);
            if (event == CaravanRouteEventPlanner.Event.DELAY) {
                shipment.putLong("arrivalDay", shipment.getLong("arrivalDay") + 1L);
                if (shipment.contains("arrivalGameTime")) {
                    shipment.putLong("arrivalGameTime", shipment.getLong("arrivalGameTime") + 24_000L);
                }
                shipment.putInt("delayCount", shipment.getInt("delayCount") + 1);
                shipment.putString("routeStatus", "delayed");
                shipment.putString("lastRouteEvent", "weather_or_route_hazard");
            } else if (event == CaravanRouteEventPlanner.Event.RECOVER) {
                shipment.putString("routeStatus", "recovered");
                shipment.putString("lastRouteEvent", "route_recovered");
            }
            shipments.set(index, shipment);
        }
    }

    private static int arriveDueShipments(MinecraftServer server, ListTag shipments,
                                          Map<String, CompoundTag> ledgers, String dimension,
                                          String faction, long day, long gameTime) {
        int arrived = 0;
        for (int index = shipments.size() - 1; index >= 0; index--) {
            CompoundTag shipment = shipments.getCompound(index);
            long arrivalTime = shipment.contains("arrivalGameTime")
                    ? shipment.getLong("arrivalGameTime") : shipment.getLong("arrivalDay") * 24_000L;
            if (!dimension.equals(shipment.getString("dimension"))
                    || !faction.equals(shipment.getString("faction"))
                    || arrivalTime > gameTime) continue;
            String destinationKey = shipment.getString("destination");
            CompoundTag destination = ledgers.get(destinationKey);
            if (destination == null) {
                destinationKey = shipment.getString("source");
                destination = ledgers.get(destinationKey);
            }
            if (destination == null) continue;
            String resource = shipment.getString("resource");
            int cargo = Math.max(0, shipment.getInt("amount"));
            int room = Math.max(0, 1_000_000 - destination.getInt(resource));
            int delivered = Math.min(cargo, room);
            if (delivered > 0) {
                destination.putInt(resource, destination.getInt(resource) + delivered);
                recordRoute(destination, day, shipment.getString("source"), resource, delivered, "arrived");
                ledgers.put(destinationKey, destination);
                arrived++;
            }
            int remaining = cargo - delivered;
            if (remaining <= 0) {
                PhysicalCaravanService.discardLoadedActor(server, shipment);
                shipments.remove(index);
            } else {
                shipment.putInt("amount", remaining);
                shipment.putLong("arrivalDay", day + 1L);
                shipment.putLong("arrivalGameTime", Math.max(gameTime + 1L, arrivalTime + 24_000L));
                shipment.putString("routeStatus", "awaiting_capacity");
                shipments.set(index, shipment);
            }
        }
        return arrived;
    }

    private static CompoundTag createShipment(CompoundTag transit, String dimension, String faction,
                                              SettlementCaravanPlanner.Transfer transfer, int amount,
                                              long day, int travelDays, long distanceBlocks,
                                              CompoundTag sourceSettlement, CompoundTag destinationSettlement,
                                              long departureGameTime) {
        long sequence = Math.max(0L, transit.getLong("nextSequence")) + 1L;
        transit.putLong("nextSequence", sequence);
        CompoundTag shipment = new CompoundTag();
        shipment.putLong("id", sequence);
        shipment.putString("dimension", dimension);
        shipment.putString("faction", faction);
        shipment.putString("source", transfer.sourceId());
        shipment.putString("destination", transfer.destinationId());
        shipment.putString("resource", transfer.resource());
        shipment.putInt("amount", amount);
        shipment.putLong("departureDay", day);
        shipment.putLong("arrivalDay", day + Math.max(1, Math.min(7, travelDays)));
        shipment.putLong("departureGameTime", departureGameTime);
        shipment.putLong("arrivalGameTime", departureGameTime
                + (long) Math.max(1, Math.min(7, travelDays)) * 24_000L);
        shipment.putLong("sourceCenter", sourceSettlement.getLong("center"));
        shipment.putLong("destinationCenter", destinationSettlement.getLong("center"));
        shipment.putInt("travelDays", Math.max(1, Math.min(7, travelDays)));
        shipment.putLong("distanceBlocks", Math.max(0L, distanceBlocks));
        shipment.putInt("delayCount", 0);
        shipment.putString("routeStatus", "in_transit");
        shipment.putLong("lastRouteCheckDay", day);
        return shipment;
    }

    private static long distanceBlocks(CompoundTag first, CompoundTag second) {
        BlockPos a = BlockPos.of(first.getLong("center"));
        BlockPos b = BlockPos.of(second.getLong("center"));
        long dx = (long) a.getX() - b.getX();
        long dy = (long) a.getY() - b.getY();
        long dz = (long) a.getZ() - b.getZ();
        return (long) Math.ceil(Math.sqrt((double) dx * dx + (double) dy * dy + (double) dz * dz));
    }

    private static int transitIncomingTotal(ListTag shipments, String dimension, String faction,
                                            String destination, String resource) {
        long total = 0L;
        for (int index = 0; index < shipments.size(); index++) {
            CompoundTag shipment = shipments.getCompound(index);
            if (dimension.equals(shipment.getString("dimension"))
                    && faction.equals(shipment.getString("faction"))
                    && destination.equals(shipment.getString("destination"))
                    && resource.equals(shipment.getString("resource"))) {
                total += Math.max(0, shipment.getInt("amount"));
            }
        }
        return (int) Math.min(1_000_000L, total);
    }

    private static long transitTotal(ListTag shipments, String dimension, String faction, String resource) {
        long total = 0L;
        for (int index = 0; index < shipments.size(); index++) {
            CompoundTag shipment = shipments.getCompound(index);
            if (dimension.equals(shipment.getString("dimension"))
                    && faction.equals(shipment.getString("faction"))
                    && resource.equals(shipment.getString("resource"))) {
                total += Math.max(0, shipment.getInt("amount"));
            }
        }
        return total;
    }

    private static int resourceCap(String resource) {
        return switch (resource) {
            case "food" -> 10_000;
            case "timber", "stone" -> 6_000;
            case "metal" -> 4_000;
            case "arcane" -> 2_000;
            default -> 0;
        };
    }

    private static void recordRoute(CompoundTag ledger, long day, String otherSettlement,
                                    String resource, int amount, String direction) {
        ListTag routes = ledger.getList("recentRoutes", Tag.TAG_COMPOUND);
        CompoundTag route = new CompoundTag();
        route.putLong("day", day);
        route.putString("otherSettlement", otherSettlement);
        route.putString("resource", resource);
        route.putInt("amount", amount);
        route.putString("direction", direction);
        routes.add(route);
        while (routes.size() > MAX_RECENT_ROUTES) routes.remove(0);
        ledger.put("recentRoutes", routes);
        if ("arrived".equals(direction)) {
            ledger.putInt("caravansCompleted", Math.min(1_000_000, ledger.getInt("caravansCompleted") + 1));
        }
    }

    /** Called after a successful inventory-to-ledger donation; no items are created by this method. */
    public static void creditDonation(LivingSocietyData data, String dimension, String faction,
                                      BlockPos center, String resource, int amount, int population) {
        if (data == null || center == null || !RESOURCES.contains(resource) || amount < 1) return;
        String key = dimension + "|" + center.getX() + "|" + center.getY() + "|" + center.getZ();
        CompoundTag ledger = data.get(LOGISTICS, key).orElseGet(CompoundTag::new);
        ledger.putString("dimension", dimension);
        ledger.putString("faction", faction);
        ledger.putLong("center", center.asLong());
        ledger.putInt("population", Math.max(1, population));
        ledger.putInt(resource, Math.min(1_000_000, ledger.getInt(resource) + amount));
        data.put(LOGISTICS, key, ledger);
    }

    public static String recordKey(CompoundTag settlement) {
        BlockPos center = BlockPos.of(settlement.getLong("center"));
        return settlement.getString("dimension") + "|" + center.getX() + "|" + center.getY() + "|" + center.getZ();
    }

    private static String shortSettlementKey(String key, String dimension) {
        String prefix = dimension + "|";
        return key.startsWith(prefix) ? key.substring(prefix.length()) : key;
    }

    public static int showStatus(ServerPlayer player) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String dimension = player.serverLevel().dimension().location().toString();
        List<CompoundTag> settlements = data.list("civilization_settlement").stream()
                .filter(tag -> dimension.equals(tag.getString("dimension")))
                .sorted(Comparator.comparing(CivilizationSettlementLogisticsService::recordKey)).limit(10).toList();
        player.sendSystemMessage(Component.literal("--- Settlement Reserves & Caravan Routes ---"));
        if (settlements.isEmpty()) {
            player.sendSystemMessage(Component.literal("No activated settlements have logistics ledgers in this realm yet."));
            return 0;
        }
        int routesShown = 0;
        for (CompoundTag settlement : settlements) {
            String key = recordKey(settlement);
            CompoundTag ledger = data.get(LOGISTICS, key).orElseGet(CompoundTag::new);
            player.sendSystemMessage(Component.literal(settlement.getString("faction") + " · residents "
                    + settlement.getInt("residentCount") + " · food " + ledger.getInt("food")
                    + " · timber " + ledger.getInt("timber") + " · stone " + ledger.getInt("stone")
                    + " · metal " + ledger.getInt("metal") + " · arcane " + ledger.getInt("arcane")));
            ListTag routes = ledger.getList("recentRoutes", Tag.TAG_COMPOUND);
            for (int index = routes.size() - 1; index >= 0 && routesShown < 10; index--) {
                CompoundTag route = routes.getCompound(index);
                player.sendSystemMessage(Component.literal("  Day " + route.getLong("day") + " · "
                        + route.getString("direction") + " " + route.getInt("amount") + " "
                        + route.getString("resource") + " · route " + route.getString("otherSettlement")));
                routesShown++;
            }
        }
        CompoundTag transit = data.get(TRANSIT, GLOBAL).orElseGet(CompoundTag::new);
        ListTag shipments = transit.getList("shipments", Tag.TAG_COMPOUND);
        int pending = 0;
        long cargo = 0L;
        for (int index = 0; index < shipments.size(); index++) {
            CompoundTag shipment = shipments.getCompound(index);
            if (!dimension.equals(shipment.getString("dimension"))) continue;
            pending++;
            cargo += Math.max(0, shipment.getInt("amount"));
        }
        player.sendSystemMessage(Component.literal("In transit: " + pending + " shipment(s), " + cargo
                + " reserve unit(s). Arrivals are saved and processed by in-game day."));
        long now = player.getServer().overworld().getDayTime();
        int shownTransit = 0;
        for (int index = 0; index < shipments.size() && shownTransit < 8; index++) {
            CompoundTag shipment = shipments.getCompound(index);
            if (!dimension.equals(shipment.getString("dimension"))) continue;
            long departureTime = shipment.contains("departureGameTime")
                    ? shipment.getLong("departureGameTime") : shipment.getLong("departureDay") * 24_000L;
            long arrivalTime = shipment.contains("arrivalGameTime")
                    ? shipment.getLong("arrivalGameTime") : shipment.getLong("arrivalDay") * 24_000L;
            int percent = CaravanRouteGeometry.progressPercent(departureTime, arrivalTime, now);
            long remainingDays = CaravanRouteGeometry.remainingDays(arrivalTime, now);
            player.sendSystemMessage(Component.literal("  " + shipment.getString("faction") + " · "
                    + shortSettlementKey(shipment.getString("source"), dimension) + " → "
                    + shortSettlementKey(shipment.getString("destination"), dimension) + " · "
                    + shipment.getInt("amount") + " " + shipment.getString("resource")
                    + " · " + (shipment.getString("routeStatus").isBlank() ? "in transit" : shipment.getString("routeStatus").replace('_', ' '))
                    + " · " + percent + "% travelled"
                    + " · " + (remainingDays == 0L ? "arrival due" : "~" + remainingDays + " day(s) remaining")
                    + " · arrival day " + shipment.getLong("arrivalDay")
                    + (shipment.getInt("delayCount") > 0 ? " · delays " + shipment.getInt("delayCount") : "")));
            shownTransit++;
        }
        player.sendSystemMessage(Component.literal("Caravans conserve existing reserves and connect only same-faction settlements in the same dimension. Visible empty minecart actors track saved route progress when their terrain is naturally loaded; cargo remains in the shipment ledger."));
        return settlements.size();
    }
}
