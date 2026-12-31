package com.ancientbuilders.simulation;

import java.util.UUID;

/** Stable, generated non-lore identity labels for procedural Builder residents. */
public final class BuilderIdentity {
    private static final String[] GIVEN = {
            "Aren", "Belor", "Ceryn", "Dalen", "Eris", "Faron", "Galen", "Halen",
            "Ilyr", "Joren", "Kelan", "Lorin", "Maren", "Neris", "Oren", "Pelor",
            "Quorin", "Ralen", "Sorin", "Taren", "Ulen", "Varin", "Weylan", "Yorin", "Zeran"
    };
    private static final String[] FAMILY = {
            "Ashvale", "Brightmere", "Cloudrest", "Dawnford", "Everwold", "Frostwell",
            "Goldleaf", "Highstone", "Ironvale", "Junebrook", "Kingshollow", "Longmere",
            "Moonridge", "Northwind", "Oakenshield", "Palecrest", "Quietwater", "Riverfall",
            "Stonebrook", "Thornfield", "Umberwell", "Valewood", "Westreach", "Yarrowmere", "Zephyrfall"
    };

    private BuilderIdentity() {}

    public static String generatedName(UUID id) {
        long mixed = id.getMostSignificantBits() ^ Long.rotateLeft(id.getLeastSignificantBits(), 29);
        int first = Math.floorMod((int) mixed, GIVEN.length);
        int second = Math.floorMod((int) (mixed >>> 32), FAMILY.length);
        return GIVEN[first] + " " + FAMILY[second];
    }
}
