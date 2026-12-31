package com.ancientbuilders.simulation;

import java.util.SplittableRandom;
import java.util.UUID;

/** Stable, individually generated behavioural traits. No narrative identity is stored here. */
public record BuilderPersonality(
        int sociability,
        int curiosity,
        int diligence,
        int caution,
        int patience
) {
    public BuilderPersonality {
        sociability = clamp(sociability);
        curiosity = clamp(curiosity);
        diligence = clamp(diligence);
        caution = clamp(caution);
        patience = clamp(patience);
    }

    public static BuilderPersonality generatedFor(UUID builderId) {
        long seed = builderId.getMostSignificantBits()
                ^ Long.rotateLeft(builderId.getLeastSignificantBits(), 23);
        SplittableRandom random = new SplittableRandom(seed);
        return new BuilderPersonality(
                random.nextInt(101),
                random.nextInt(101),
                random.nextInt(101),
                random.nextInt(101),
                random.nextInt(101)
        );
    }

    /** Compact neutral description suitable for bounded dialogue context. */
    public String description() {
        return "sociability=" + band(sociability)
                + ", curiosity=" + band(curiosity)
                + ", diligence=" + band(diligence)
                + ", caution=" + band(caution)
                + ", patience=" + band(patience);
    }

    private static String band(int value) {
        if (value < 34) return "low";
        if (value > 66) return "high";
        return "moderate";
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }
}
