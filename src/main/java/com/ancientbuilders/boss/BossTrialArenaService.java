package com.ancientbuilders.boss;

import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Builds a small, non-destructive, variant-specific trial ring around a solved mechanism. */
public final class BossTrialArenaService {
    private static final int[][] PYLONS = {{-9,-9},{9,-9},{-9,9},{9,9}};
    private static final String ARENA = "boss_trial_arena";

    private BossTrialArenaService() {}

    public static int prepare(ServerLevel level, BlockPos core, int variant) {
        String key = level.dimension().location() + "|" + core.asLong() + "|" + variant;
        LivingSocietyData data = LivingSocietyData.get(level.getServer());
        if (data.get(ARENA, key).isPresent()) return 4;

        BlockState column = switch (Math.floorMod(variant, 6)) {
            case 0 -> Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
            case 1 -> Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
            case 2 -> Blocks.AMETHYST_BLOCK.defaultBlockState();
            case 3 -> Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            case 4 -> Blocks.PRISMARINE_BRICKS.defaultBlockState();
            default -> Blocks.END_STONE_BRICKS.defaultBlockState();
        };
        BlockState crown = switch (Math.floorMod(variant, 6)) {
            case 0 -> Blocks.REDSTONE_LAMP.defaultBlockState();
            case 1 -> Blocks.SOUL_LANTERN.defaultBlockState();
            case 2 -> Blocks.END_ROD.defaultBlockState();
            case 3 -> Blocks.REDSTONE_LAMP.defaultBlockState();
            case 4 -> Blocks.SEA_LANTERN.defaultBlockState();
            default -> Blocks.END_ROD.defaultBlockState();
        };

        int built = 0;
        for (int[] offset : PYLONS) {
            BlockPos ground = core.offset(offset[0], -1, offset[1]);
            BlockPos base = ground.above();
            if (!level.hasChunkAt(ground) || !level.getBlockState(ground).blocksMotion()
                    || !replaceableColumn(level, base)) continue;
            level.setBlock(base, column, 3);
            level.setBlock(base.above(), column, 3);
            level.setBlock(base.above(2), crown, 3);
            built++;
        }
        if (built > 0) {
            CompoundTag record = new CompoundTag();
            record.putString("dimension", level.dimension().location().toString());
            record.putLong("core", core.asLong());
            record.putInt("variant", variant);
            record.putInt("pylons", built);
            record.putLong("createdTick", level.getServer().getTickCount());
            data.put(ARENA, key, record);
        }
        return built;
    }

    private static boolean replaceableColumn(ServerLevel level, BlockPos base) {
        for (int y = 0; y < 3; y++) {
            BlockState state = level.getBlockState(base.above(y));
            if (!state.isAir() && !state.canBeReplaced()) return false;
        }
        return true;
    }
}
