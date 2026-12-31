package com.ancientbuilders.simulation;

import java.util.UUID;

/**
 * Deterministic per-entity scheduling to spread Builder work across ticks.
 * This avoids large populations all running society scans on the same server tick.
 */
public final class BuilderSimulationBudget {
    private BuilderSimulationBudget() {}

    public static int routineInterval(boolean lowMemory) {
        return lowMemory ? 40 : 20;
    }

    public static int societyInterval(boolean lowMemory) {
        return lowMemory ? 2_400 : 1_200;
    }

    public static int directoryInterval(boolean lowMemory) {
        return lowMemory ? 400 : 200;
    }

    public static boolean shouldRun(UUID entityId, int entityTick, int interval) {
        if (entityId == null) throw new IllegalArgumentException("entityId is required");
        if (interval < 1) throw new IllegalArgumentException("interval must be positive");
        int phase = Math.floorMod(entityId.hashCode(), interval);
        return Math.floorMod(entityTick - phase, interval) == 0;
    }
}
