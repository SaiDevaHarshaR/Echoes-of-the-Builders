package com.ancientbuilders.civilization;

/** Pure policy for reusing bounded, loaded-terrain caravan route segments without over-scanning. */
public final class CaravanRoutePlanPolicy {
    private CaravanRoutePlanPolicy() {}

    public record SegmentTarget(int x, int z) {}

    /** Selects a bounded intermediate goal so long journeys advance through local loaded terrain. */
    public static SegmentTarget nextSegmentTarget(int startX, int startZ, int targetX, int targetZ,
                                                  int maxSpan) {
        if (maxSpan < 1) throw new IllegalArgumentException("maxSpan must be positive");
        long dx = (long) targetX - startX;
        long dz = (long) targetZ - startZ;
        long maxDelta = Math.max(Math.abs(dx), Math.abs(dz));
        if (maxDelta <= maxSpan) return new SegmentTarget(targetX, targetZ);
        double scale = (double) maxSpan / (double) maxDelta;
        long stepX = Math.round(dx * scale);
        long stepZ = Math.round(dz * scale);
        if (stepX == 0L && dx != 0L) stepX = Long.signum(dx);
        if (stepZ == 0L && dz != 0L) stepZ = Long.signum(dz);
        int nextX = (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, (long) startX + stepX));
        int nextZ = (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, (long) startZ + stepZ));
        return new SegmentTarget(nextX, nextZ);
    }

    /** A saved entity in an unloaded chunk must be allowed to load before a replacement is spawned. */
    public static boolean shouldWaitForSavedActor(boolean hasSavedActor, boolean savedChunkLoaded,
                                                   boolean actorResolved) {
        return hasSavedActor && !savedChunkLoaded && !actorResolved;
    }

    public static boolean canReuse(String status, long currentTick, long plannedTick,
                                   int targetX, int targetZ, int plannedTargetX, int plannedTargetZ,
                                   int nextWaypointIndex, int waypointCount,
                                   long maxAgeTicks, int maxTargetDrift) {
        if (!"local_terrain_path".equals(status) || currentTick < plannedTick
                || maxAgeTicks < 1 || maxTargetDrift < 0 || nextWaypointIndex < 1
                || waypointCount < 2 || nextWaypointIndex >= waypointCount) return false;
        if (currentTick - plannedTick >= maxAgeTicks) return false;
        long drift = Math.abs((long) targetX - plannedTargetX)
                + Math.abs((long) targetZ - plannedTargetZ);
        return drift <= maxTargetDrift;
    }

    /** Saved route cursors are reusable only when the cart is still at the prior waypoint. */
    public static boolean cursorMatchesActor(int actorX, int actorZ, int previousX, int previousZ) {
        return actorX == previousX && actorZ == previousZ;
    }

    /** Cargo movement executes one horizontal cell at a time and never skips an A* waypoint. */
    public static boolean isAdjacentStep(int fromX, int fromZ, int toX, int toZ) {
        int dx = (int) Math.min(Integer.MAX_VALUE, Math.abs((long) toX - fromX));
        int dz = (int) Math.min(Integer.MAX_VALUE, Math.abs((long) toZ - fromZ));
        return Math.max(dx, dz) == 1;
    }

    public static boolean shouldRetry(long currentTick, long lastAttemptTick, long cooldownTicks) {
        if (currentTick < 0 || lastAttemptTick < 0 || cooldownTicks < 1) return false;
        // Server tick counters reset across a restart; a persisted future tick is stale, not a reason
        // to leave a blocked route waiting indefinitely.
        if (currentTick < lastAttemptTick) return true;
        return currentTick - lastAttemptTick >= cooldownTicks;
    }
}
