package com.ancientbuilders.simulation;

import java.util.UUID;

/**
 * Six original save-compatible roles plus ten specialist roles. Newly generated residents use
 * the full sixteen-role visual roster; visualIndex keeps the role and its regalia in sync.
 */
public enum BuilderOccupation {
    CRAFTSPERSON, GROWER, SCHOLAR, STONEWORKER, SCOUT, CARETAKER,
    ARCHIVIST, CARTOGRAPHER, HERBALIST, SENTINEL, ENVOY, SCRIBE,
    RELIC_KEEPER, WEAVER, ASTRONOMER, TRADER;

    private static final BuilderOccupation[] ROSTER = {
            ARCHIVIST, SCOUT, STONEWORKER, CARTOGRAPHER,
            HERBALIST, SENTINEL, CRAFTSPERSON, ENVOY,
            SCRIBE, RELIC_KEEPER, GROWER, WEAVER,
            ASTRONOMER, TRADER, CARETAKER, SCHOLAR
    };

    public static BuilderOccupation generatedFor(UUID id, BuilderPersonality personality) {
        if (id == null) throw new IllegalArgumentException("builder id is required");
        if (personality == null) throw new IllegalArgumentException("personality is required");
        long mixed = id.getMostSignificantBits()
                ^ Long.rotateLeft(id.getLeastSignificantBits(), 13)
                ^ (long) personality.curiosity() * 0x9E3779B9L
                ^ (long) personality.diligence() * 0x85EBCA6BL
                ^ (long) personality.patience() * 0xC2B2AE35L;
        return ROSTER[Math.floorMod((int) (mixed ^ (mixed >>> 32)), ROSTER.length)];
    }

    /** Stable index into BuilderModel's sixteen profession regalia layers. */
    public int visualIndex() {
        return switch (this) {
            case ARCHIVIST -> 0;
            case SCOUT -> 1;
            case STONEWORKER -> 2;
            case CARTOGRAPHER -> 3;
            case HERBALIST -> 4;
            case SENTINEL -> 5;
            case CRAFTSPERSON -> 6;
            case ENVOY -> 7;
            case SCRIBE -> 8;
            case RELIC_KEEPER -> 9;
            case GROWER -> 10;
            case WEAVER -> 11;
            case ASTRONOMER -> 12;
            case TRADER -> 13;
            case CARETAKER -> 14;
            case SCHOLAR -> 15;
        };
    }

    public String displayName() {
        return name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
    }
}
