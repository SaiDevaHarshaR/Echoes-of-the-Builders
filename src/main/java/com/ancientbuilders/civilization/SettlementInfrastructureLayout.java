package com.ancientbuilders.civilization;

import java.util.List;

/**
 * Shared, Minecraft-independent coordinate contract for the generated settlement prefab.
 * World generation, surveys, and physical stockpile transactions use these same offsets.
 */
public final class SettlementInfrastructureLayout {
    public record Offset(int x, int y, int z) {}
    public record Plot(int x, int z) {}

    private static final List<Plot> FARMS = List.of(
            new Plot(-8, -20), new Plot(8, -20), new Plot(-8, 20), new Plot(8, 20));
    private static final List<Offset> WORKSTATIONS = List.of(
            new Offset(-13, 1, 0), new Offset(13, 1, 0),
            new Offset(0, 1, -13), new Offset(0, 1, 13),
            new Offset(-15, 1, -15), new Offset(15, 1, -15),
            new Offset(-15, 1, 15), new Offset(15, 1, 15),
            new Offset(-21, 1, -6), new Offset(21, 1, -6),
            new Offset(-21, 1, 6), new Offset(21, 1, 6),
            // One supplemental crafting surface inside each of the eight homes.
            new Offset(-16, 1, -14), new Offset(14, 1, -14),
            new Offset(-16, 1, 16), new Offset(14, 1, 16),
            new Offset(-22, 1, -5), new Offset(20, 1, -5),
            new Offset(-22, 1, 7), new Offset(20, 1, 7));
    private static final List<Offset> STORAGE = List.of(
            new Offset(0, 1, 13),
            new Offset(-7, 1, -12), new Offset(-7, 1, 12),
            new Offset(7, 1, -12), new Offset(7, 1, 12),
            new Offset(-15, 1, 15), new Offset(21, 1, -6));

    private SettlementInfrastructureLayout() {}

    public static List<Plot> farms() { return FARMS; }
    public static List<Offset> workstations() { return WORKSTATIONS; }
    public static List<Offset> storage() { return STORAGE; }

    public static int expectedFarmTiles() {
        // Each plot has one central water column and four five-block farmland rows.
        return FARMS.size() * 4 * 5;
    }
}
