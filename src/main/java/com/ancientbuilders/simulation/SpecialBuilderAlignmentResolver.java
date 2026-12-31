package com.ancientbuilders.simulation;

import java.util.UUID;

/** Deterministic alignment rules: player choices matter and a world never rerolls a figure on reload. */
public final class SpecialBuilderAlignmentResolver {
    private SpecialBuilderAlignmentResolver() {}

    public static BuilderAlignment resolve(SpecialBuilderCharacter character, UUID playerId, int conductScore) {
        return resolve(character, playerId, conductScore, 0L);
    }

    public static BuilderAlignment resolve(SpecialBuilderCharacter character, UUID playerId,
                                           int conductScore, long worldSeed) {
        int score = Math.max(-100, Math.min(100, conductScore));
        return switch (character) {
            case NOTCH, INDRA, APAM_NAPAT, TRITA_APTYA, AHI_BUDHNYA, RBHUS -> BuilderAlignment.DIVINE;
            case PRE_HEROBRINE -> BuilderAlignment.GOOD;
            case DREADLORD -> BuilderAlignment.NEUTRAL; // Honour-bound; hostility is circumstance-dependent.
            case JESSE, PETRA, OLIVIA, AXEL, LUKAS, GABRIEL, ELLEGAARD, MAGNUS, SOREN, IVOR -> BuilderAlignment.GOOD;
            case HEROBRINE -> {
                if (score >= 16) yield BuilderAlignment.GOOD;
                if (score <= -16) yield BuilderAlignment.HOSTILE;
                long seed = playerId.getMostSignificantBits()
                        ^ Long.rotateLeft(playerId.getLeastSignificantBits(), 17)
                        ^ worldSeed;
                yield (seed & 1L) == 0L ? BuilderAlignment.GOOD : BuilderAlignment.HOSTILE;
            }
            case ENTITY_303 -> score >= 16 ? BuilderAlignment.GOOD
                    : score <= -16 ? BuilderAlignment.HOSTILE : BuilderAlignment.NEUTRAL;
        };
    }

    public static boolean preHerobrineEligible(boolean herobrineEncountered, int conductScore) {
        return herobrineEncountered || conductScore >= 24;
    }
}
