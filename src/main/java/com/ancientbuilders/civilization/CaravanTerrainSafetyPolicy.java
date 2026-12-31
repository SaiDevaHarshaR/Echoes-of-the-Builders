package com.ancientbuilders.civilization;

import java.util.Set;

/** Pure block-id safety policy for visible caravan route sampling. */
public final class CaravanTerrainSafetyPolicy {
    private static final Set<String> HAZARDOUS_BLOCKS = Set.of(
            "minecraft:fire",
            "minecraft:soul_fire",
            "minecraft:cactus",
            "minecraft:sweet_berry_bush",
            "minecraft:wither_rose",
            "minecraft:magma_block",
            "minecraft:campfire",
            "minecraft:soul_campfire",
            "minecraft:powder_snow",
            "minecraft:pointed_dripstone",
            "minecraft:hopper"
    );

    private CaravanTerrainSafetyPolicy() {}

    public static boolean isHazardousBlock(String blockId) {
        return blockId != null && HAZARDOUS_BLOCKS.contains(blockId);
    }
}
