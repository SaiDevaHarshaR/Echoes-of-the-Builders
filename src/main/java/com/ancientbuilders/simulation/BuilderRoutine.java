package com.ancientbuilders.simulation;

import java.util.UUID;

/** Pure deterministic daily-routine selector, independent of Minecraft classes. */
public final class BuilderRoutine {
    private static final long TICKS_PER_DAY = 24_000L;

    private BuilderRoutine() {}

    public static BuilderActivity determine(UUID builderId,
                                            BuilderPersonality personality,
                                            long worldDayTime,
                                            boolean raining,
                                            boolean thundering,
                                            float healthFraction) {
        if (personality == null) throw new IllegalArgumentException("personality is required");
        if (builderId == null) throw new IllegalArgumentException("builderId is required");

        if (Float.isFinite(healthFraction) && healthFraction <= 0.35F) {
            return BuilderActivity.REST;
        }
        if (thundering || (raining && personality.caution() >= 78)) {
            return BuilderActivity.SEEK_SHELTER;
        }

        long day = Math.floorDiv(worldDayTime, TICKS_PER_DAY);
        int time = (int) Math.floorMod(worldDayTime, TICKS_PER_DAY);
        int wakeTime = bounded(500 + (personality.diligence() - 50) * 4, 250, 750);
        int workEnd = bounded(6_000 + (personality.diligence() - 50) * 8, 5_600, 6_400);
        int socialEnd = bounded(9_000 + (personality.sociability() - 50) * 8, 8_600, 9_400);
        int travelEnd = bounded(11_500 + (personality.curiosity() - 50) * 8, 11_100, 11_900);
        int sleepTime = bounded(13_000 + (personality.caution() - 50) * 8, 12_600, 13_400);

        if (time < wakeTime || time >= sleepTime) return BuilderActivity.REST;
        if (time < workEnd) {
            return shouldExplore(builderId, day, personality.curiosity(), 4)
                    ? BuilderActivity.EXPLORE : BuilderActivity.WORK;
        }
        if (time < socialEnd) {
            return personality.sociability() >= 35
                    ? BuilderActivity.SOCIALIZE : BuilderActivity.WORK;
        }
        if (time < travelEnd) {
            return personality.curiosity() >= 45
                    ? BuilderActivity.EXPLORE : BuilderActivity.TRAVEL;
        }
        return BuilderActivity.REST;
    }

    private static boolean shouldExplore(UUID id, long day, int curiosity, int denominator) {
        if (curiosity < 60) return false;
        long mixed = id.getMostSignificantBits()
                ^ Long.rotateLeft(id.getLeastSignificantBits(), 17)
                ^ (day * 0x9E3779B97F4A7C15L);
        return Math.floorMod(mixed, denominator) < 1 + (curiosity - 60) / 20;
    }

    private static int bounded(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
