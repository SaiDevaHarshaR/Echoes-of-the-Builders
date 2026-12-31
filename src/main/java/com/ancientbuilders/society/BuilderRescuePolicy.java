package com.ancientbuilders.society;

/** Pure relationship policy for rare rescue/refusal events; kept independent for deterministic testing. */
public final class BuilderRescuePolicy {
    private BuilderRescuePolicy() {}

    public static boolean eligible(boolean builderAlive, boolean hostile, int affinity, int trust) {
        return builderAlive && !hostile && affinity >= -25 && trust >= 10;
    }

    public static double chance(int affinity, int trust, boolean rival) {
        double chance = Math.max(0.08D, Math.min(0.88D,
                0.08D + affinity * 0.0035D + trust * 0.0065D));
        if (rival || affinity <= -20) chance *= 0.05D;
        return chance;
    }
}
