package com.ancientbuilders.civilization;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Pure planner that moves existing reserve units between settlements without creating stock. */
public final class SettlementCaravanPlanner {
    public static final int MAX_UNITS_PER_ROUTE = 16;
    public static final int MAX_UNITS_PER_RESOURCE_PER_DAY = 32;

    private SettlementCaravanPlanner() {}

    /** One abstract travel day per 512 blocks, bounded to keep remote routes manageable. */
    public static int travelDays(long distanceBlocks) {
        long nonNegative = Math.max(0L, distanceBlocks);
        return (int) Math.max(1L, Math.min(7L, (nonNegative + 511L) / 512L));
    }

    public record StockSite(String id, int population, Map<String, Integer> stocks,
                            Map<String, Integer> pendingIncoming) {
        public StockSite(String id, int population, Map<String, Integer> stocks) {
            this(id, population, stocks, Map.of());
        }

        public StockSite {
            if (id == null || id.isBlank()) throw new IllegalArgumentException("site id is required");
            population = Math.max(1, Math.min(100_000, population));
            stocks = cleanAmounts(stocks);
            pendingIncoming = cleanAmounts(pendingIncoming);
        }

        private static Map<String, Integer> cleanAmounts(Map<String, Integer> values) {
            Map<String, Integer> clean = new HashMap<>();
            if (values != null) values.forEach((key, value) -> {
                if (key != null && !key.isBlank()) clean.put(key,
                        Math.max(0, Math.min(1_000_000, value == null ? 0 : value)));
            });
            return Map.copyOf(clean);
        }

        public int stock(String resource) {
            return stocks.getOrDefault(resource, 0);
        }

        public int committedIncoming(String resource) {
            return pendingIncoming.getOrDefault(resource, 0);
        }

        public int projectedStock(String resource) {
            return (int) Math.min(1_000_000L, (long) stock(resource) + committedIncoming(resource));
        }
    }

    public record Transfer(String sourceId, String destinationId, String resource, int amount) {
        public Transfer {
            if (sourceId == null || destinationId == null || sourceId.equals(destinationId)
                    || resource == null || resource.isBlank() || amount < 1) {
                throw new IllegalArgumentException("Invalid settlement transfer");
            }
        }
    }

    /**
     * Balances each resource toward population-weighted reserve shares. The caller must group
     * sites by the same faction and dimension before calling this method.
     */
    public static List<Transfer> plan(List<StockSite> input, List<String> resources) {
        if (input == null || input.size() < 2 || resources == null || resources.isEmpty()) return List.of();
        List<StockSite> sites = input.stream().filter(java.util.Objects::nonNull)
                .sorted(Comparator.comparing(StockSite::id)).toList();
        if (sites.size() < 2) return List.of();
        List<Transfer> transfers = new ArrayList<>();

        for (String resource : resources) {
            if (resource == null || resource.isBlank()) continue;
            long totalPopulation = sites.stream().mapToLong(StockSite::population).sum();
            long totalStock = sites.stream().mapToLong(site -> site.projectedStock(resource)).sum();
            Map<String, Integer> balances = new HashMap<>();
            Map<String, Integer> physicalBalances = new HashMap<>();
            Map<String, Integer> targets = new HashMap<>();
            long assignedTarget = 0L;
            for (StockSite site : sites) {
                int projected = site.projectedStock(resource);
                int target = (int) Math.min(1_000_000L, totalStock * site.population() / totalPopulation);
                targets.put(site.id(), target);
                balances.put(site.id(), projected);
                physicalBalances.put(site.id(), site.stock(resource));
                assignedTarget += target;
            }
            // Deterministically distribute integer division remainder to the earliest sites.
            long remainder = totalStock - assignedTarget;
            for (StockSite site : sites) {
                if (remainder <= 0L) break;
                targets.put(site.id(), targets.get(site.id()) + 1);
                remainder--;
            }

            List<String> sources = sites.stream().map(StockSite::id)
                    .sorted(Comparator.<String>comparingInt(id -> balances.get(id) - targets.get(id)).reversed()
                            .thenComparing(Comparator.naturalOrder())).toList();
            List<String> destinations = sites.stream().map(StockSite::id)
                    .sorted(Comparator.<String>comparingInt(id -> targets.get(id) - balances.get(id)).reversed()
                            .thenComparing(Comparator.naturalOrder())).toList();
            int dailyBudget = MAX_UNITS_PER_RESOURCE_PER_DAY;
            for (String source : sources) {
                int excess = Math.min(Math.max(0, balances.get(source) - targets.get(source)),
                        physicalBalances.get(source));
                if (excess == 0 || dailyBudget == 0) continue;
                for (String destination : destinations) {
                    if (dailyBudget == 0 || excess == 0) break;
                    if (source.equals(destination)) continue;
                    int deficit = Math.max(0, targets.get(destination) - balances.get(destination));
                    if (deficit == 0) continue;
                    int moved = Math.min(Math.min(Math.min(excess, deficit), MAX_UNITS_PER_ROUTE), dailyBudget);
                    if (moved < 1) continue;
                    transfers.add(new Transfer(source, destination, resource, moved));
                    balances.put(source, balances.get(source) - moved);
                    balances.put(destination, balances.get(destination) + moved);
                    physicalBalances.put(source, physicalBalances.get(source) - moved);
                    excess -= moved;
                    dailyBudget -= moved;
                }
            }
        }
        return List.copyOf(transfers);
    }
}
