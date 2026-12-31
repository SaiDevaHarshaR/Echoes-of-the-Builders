package com.ancientbuilders.society;

/** Gameplay probabilities and thresholds, centralised for easy balance passes. */
public final class SocietyTuning {
    public static final int CAMP_MIN_BUILDERS = 3;
    public static final int CAMP_RADIUS = 18;
    public static final int CAMP_ABANDON_DAYS = 5;
    public static final int JOURNAL_INTERVAL_TICKS = 24_000;
    public static final int OBSERVATION_TICKS = 120;
    public static final int LANGUAGE_THRESHOLD = 5;
    public static final int TRAIL_AFFINITY_THRESHOLD = 55;
    public static final int TRAIL_HARM_THRESHOLD = -55;
    public static final double ERRAND_CHANCE = 0.018D;
    public static final double MISSING_CHANCE_PER_DAY = 0.002D;
    public static final double AMBIENT_EVENT_CHANCE = 0.025D;
    public static final double PRIVATE_LANGUAGE_CHANCE = 0.004D;
    private SocietyTuning() {}
}
