package com.ancientbuilders.civilization;

/** Pure route geometry shared by visible caravan actors and regression tests. */
public final class CaravanRouteGeometry {
    private CaravanRouteGeometry() {}

    public record Point(double x, double z, float yaw) {}

    /** Progress is bounded and safe for old, malformed or zero-duration shipment records. */
    public static double progress(long departureGameTime, long arrivalGameTime, long nowGameTime) {
        double duration = Math.max(1.0D, (double) arrivalGameTime - (double) departureGameTime);
        double value = ((double) nowGameTime - (double) departureGameTime) / duration;
        if (!Double.isFinite(value)) return 0.0D;
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    /** Returns a deterministic straight-line route point. Terrain height is resolved by the loaded world. */
    public static Point sample(int sourceX, int sourceZ, int destinationX, int destinationZ,
                               double progress) {
        double t = Double.isFinite(progress) ? Math.max(0.0D, Math.min(1.0D, progress)) : 0.0D;
        double dx = (double) destinationX - sourceX;
        double dz = (double) destinationZ - sourceZ;
        double x = sourceX + 0.5D + dx * t;
        double z = sourceZ + 0.5D + dz * t;
        float yaw = (float) Math.toDegrees(Math.atan2(dx, dz));
        return new Point(x, z, yaw);
    }

    public static int progressPercent(long departureGameTime, long arrivalGameTime, long nowGameTime) {
        return (int) Math.round(progress(departureGameTime, arrivalGameTime, nowGameTime) * 100.0D);
    }

    public static long remainingTicks(long arrivalGameTime, long nowGameTime) {
        if (arrivalGameTime <= nowGameTime) return 0L;
        try {
            return Math.subtractExact(arrivalGameTime, nowGameTime);
        } catch (ArithmeticException overflow) {
            // Malformed/extreme legacy timestamps should saturate, never wrap to zero/negative.
            return Long.MAX_VALUE;
        }
    }

    public static long remainingDays(long arrivalGameTime, long nowGameTime) {
        long ticks = remainingTicks(arrivalGameTime, nowGameTime);
        return ticks == 0L ? 0L : 1L + (ticks - 1L) / 24_000L;
    }

    public static double horizontalDistance(int sourceX, int sourceZ, int destinationX, int destinationZ) {
        return Math.hypot((double) destinationX - sourceX, (double) destinationZ - sourceZ);
    }
}
