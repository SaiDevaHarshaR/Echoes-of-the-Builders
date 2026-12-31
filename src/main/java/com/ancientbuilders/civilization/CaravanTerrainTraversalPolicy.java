package com.ancientbuilders.civilization;

import java.util.Map;

/**
 * Small deterministic surface-cost table for caravan route selection. Lower values are preferred;
 * the route planner still rejects unsafe/unloaded columns before this policy is consulted.
 */
public final class CaravanTerrainTraversalPolicy {
    private static final Map<String, Integer> COSTS = Map.ofEntries(
            Map.entry("minecraft:dirt_path", 0),
            Map.entry("minecraft:rail", 0),
            Map.entry("minecraft:powered_rail", 0),
            Map.entry("minecraft:detector_rail", 0),
            Map.entry("minecraft:activator_rail", 0),
            Map.entry("minecraft:gravel", 1),
            Map.entry("minecraft:packed_mud", 1),
            Map.entry("minecraft:stone_bricks", 1),
            Map.entry("minecraft:polished_andesite", 1),
            Map.entry("minecraft:andesite", 2),
            Map.entry("minecraft:cobblestone", 2),
            Map.entry("minecraft:stone", 2),
            Map.entry("minecraft:deepslate_bricks", 2),
            Map.entry("minecraft:deepslate_tiles", 2),
            Map.entry("minecraft:grass_block", 4),
            Map.entry("minecraft:dirt", 4),
            Map.entry("minecraft:coarse_dirt", 5),
            Map.entry("minecraft:rooted_dirt", 6),
            Map.entry("minecraft:sand", 8),
            Map.entry("minecraft:soul_sand", 18),
            Map.entry("minecraft:soul_soil", 14),
            Map.entry("minecraft:mud", 12),
            Map.entry("minecraft:clay", 8),
            Map.entry("minecraft:honey_block", 24)
    );

    private CaravanTerrainTraversalPolicy() {}

    /** Unknown safe blocks get a neutral cost; malformed IDs get the same safe fallback. */
    public static int cost(String blockId) {
        if (blockId == null || blockId.isBlank()) return 4;
        return Math.max(0, Math.min(40, COSTS.getOrDefault(blockId, 4)));
    }

    public static boolean isPreferredSurface(String blockId) {
        return cost(blockId) <= 2;
    }
}
