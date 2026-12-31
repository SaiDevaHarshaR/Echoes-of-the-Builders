package com.ancientbuilders.civilization;

/** Deterministic, bounded route incidents for abstract caravans. Cargo is never destroyed. */
public final class CaravanRouteEventPlanner {
    public enum Event { CLEAR, DELAY, RECOVER }

    private CaravanRouteEventPlanner() {}

    /**
     * Produces the same result after reload for the same shipment/day. More dangerous realms
     * have a slightly higher chance of delay; a delayed caravan can recover on a later day.
     */
    public static Event evaluate(long worldSeed, long shipmentId, long day, String dimension,
                                 long distanceBlocks, int previousDelays, boolean wasDelayed) {
        if (shipmentId < 0L || day < 0L) return Event.CLEAR;
        long hash = mix(worldSeed ^ (shipmentId * 0x9E3779B97F4A7C15L)
                ^ (day * 0xC2B2AE3D27D4EB4FL)
                ^ (Math.max(0L, distanceBlocks) * 0x165667B19E3779F9L)
                ^ (dimension == null ? 0L : dimension.hashCode()));
        int roll = (int) Math.floorMod(hash, 100L);
        if (wasDelayed) return roll < 42 ? Event.RECOVER : Event.CLEAR;
        if (previousDelays >= 2) return Event.CLEAR;
        int risk = 2;
        if (dimension != null && dimension.contains("the_nether")) risk += 5;
        else if (dimension != null && dimension.contains("the_end")) risk += 4;
        risk += (int) Math.min(3L, Math.max(0L, distanceBlocks) / 8_000L);
        return roll < risk ? Event.DELAY : Event.CLEAR;
    }

    private static long mix(long value) {
        value ^= value >>> 30;
        value *= 0xBF58476D1CE4E5B9L;
        value ^= value >>> 27;
        value *= 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }
}
