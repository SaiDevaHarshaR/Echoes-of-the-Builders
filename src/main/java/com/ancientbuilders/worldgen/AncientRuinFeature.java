package com.ancientbuilders.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Procedural, spoiler-neutral surface ruin composed from vanilla blocks. */
public final class AncientRuinFeature extends Feature<NoneFeatureConfiguration> {
    public AncientRuinFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        LevelAccessor level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        var dimension = context.level().getLevel().dimension();

        // The heightmap places this at the surface. Reject water, lava and unsupported terrain.
        BlockState ground = level.getBlockState(origin.below());
        if (ground.isAir() || !ground.getFluidState().isEmpty()) return false;
        if (!level.getBlockState(origin).isAir()) return false;

        boolean placedAny = false;
        int archetype = random.nextInt(4);
        int rotation = random.nextInt(4);
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                int[] rotated = rotate(x, z, rotation);
                if (Math.max(Math.abs(x), Math.abs(z)) <= 3 && floorMask(archetype, rotated[0], rotated[1])
                        && random.nextFloat() > 0.13F) {
                    mutable.set(origin.getX() + x, origin.getY(), origin.getZ() + z);
                    set(level, mutable, weathered(random, dimension));
                    placedAny = true;
                }
            }
        }

        // Broken perimeter walls with deliberate gaps for entrances.
        for (int y = 0; y <= 3; y++) {
            for (int edge = -4; edge <= 4; edge++) {
                if (Math.abs(edge) <= 1 && y <= 1) continue;
                if (random.nextFloat() < (archetype == 3 ? 0.42F : 0.24F) && y > 0) continue;
                if (archetype == 1 && Math.floorMod(edge + y, 3) == 0) continue;
                mutable.set(origin.getX() + edge, origin.getY() + y, origin.getZ() - 4);
                set(level, mutable, weathered(random, dimension));
                if (archetype != 2 || y == 0 || Math.abs(edge) == 4) {
                    mutable.set(origin.getX() + edge, origin.getY() + y, origin.getZ() + 4);
                    set(level, mutable, weathered(random, dimension));
                    mutable.set(origin.getX() - 4, origin.getY() + y, origin.getZ() + edge);
                    set(level, mutable, weathered(random, dimension));
                    mutable.set(origin.getX() + 4, origin.getY() + y, origin.getZ() + edge);
                    set(level, mutable, weathered(random, dimension));
                }
                placedAny = true;
            }
        }

        // Four broken corner columns and a central marker pedestal.
        for (int[] corner : new int[][]{{-4,-4},{-4,4},{4,-4},{4,4}}) {
            int height = 2 + random.nextInt(3);
            for (int y = 1; y < height; y++) {
                mutable.set(origin.getX() + corner[0], origin.getY() + y, origin.getZ() + corner[1]);
                set(level, mutable, weathered(random, dimension));
            }
        }
        // The focal point is a two-stage rune mechanism; nearby inscriptions and markers
        // provide separate discovery records without exposing any narrative identity.
        mutable.set(origin.getX(), origin.getY() + 1, origin.getZ());
        set(level, mutable, ModBlocks.ANCIENT_PUZZLE_CORE.get().defaultBlockState());
        mutable.set(origin.getX() - 2, origin.getY() + 1, origin.getZ() - 2);
        set(level, mutable, ModBlocks.ANCIENT_RUNE.get().defaultBlockState()
                .setValue(com.ancientbuilders.puzzle.BuilderPuzzleRuneBlock.RUNE_INDEX, 0));
        mutable.set(origin.getX(), origin.getY() + 1, origin.getZ() - 2);
        set(level, mutable, ModBlocks.ANCIENT_RUNE.get().defaultBlockState()
                .setValue(com.ancientbuilders.puzzle.BuilderPuzzleRuneBlock.RUNE_INDEX, 1));
        mutable.set(origin.getX() + 2, origin.getY() + 1, origin.getZ() - 2);
        set(level, mutable, ModBlocks.ANCIENT_RUNE.get().defaultBlockState()
                .setValue(com.ancientbuilders.puzzle.BuilderPuzzleRuneBlock.RUNE_INDEX, 2));
        mutable.set(origin.getX(), origin.getY() + 1, origin.getZ() + 2);
        set(level, mutable, ModBlocks.ANCIENT_INSCRIPTION.get().defaultBlockState());
        mutable.set(origin.getX() + 2, origin.getY() + 1, origin.getZ() + 2);
        set(level, mutable, ModBlocks.ANCIENT_MARKER.get().defaultBlockState());
        if (archetype == 2) {
            // A short circular-court ring makes this variant read differently at a distance.
            for (int[] point : new int[][]{{-2,0},{0,-2},{2,0},{0,2}}) {
                mutable.set(origin.getX() + point[0], origin.getY() + 2, origin.getZ() + point[1]);
                set(level, mutable, weathered(random, dimension));
            }
        } else if (archetype == 3 && random.nextFloat() < 0.6F) {
            mutable.set(origin.getX(), origin.getY() + 2, origin.getZ() + 3);
            set(level, mutable, Blocks.CHAIN.defaultBlockState());
            mutable.set(origin.getX(), origin.getY() + 3, origin.getZ() + 3);
            set(level, mutable, Blocks.LANTERN.defaultBlockState());
        }
        if (random.nextFloat() < 0.42F) {
            mutable.set(origin.getX() - 3, origin.getY() + 1, origin.getZ() + 2);
            set(level, mutable, ModBlocks.BUILDER_MEMORY_ANCHOR.get().defaultBlockState());
        }
        return placedAny;
    }

    private static boolean floorMask(int archetype, int x, int z) {
        return switch (archetype) {
            case 1 -> Math.abs(x) <= 1 || Math.abs(z) <= 1; // cross-shaped hall
            case 2 -> x * x + z * z <= 13; // circular court
            case 3 -> z == 0 || (Math.abs(x) <= 1 && z >= -1 && z <= 3)
                    || (x == 3 && z >= 0 && z <= 2); // offset approach and side gallery
            default -> true; // broken square courtyard
        };
    }

    private static int[] rotate(int x, int z, int rotation) {
        return switch (rotation) {
            case 1 -> new int[]{-z, x};
            case 2 -> new int[]{-x, -z};
            case 3 -> new int[]{z, -x};
            default -> new int[]{x, z};
        };
    }

    private static BlockState weathered(RandomSource random, net.minecraft.resources.ResourceKey<Level> dimension) {
        float roll = random.nextFloat();
        if (dimension == Level.NETHER) {
            if (roll < 0.16F) return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
            if (roll < 0.29F) return Blocks.NETHER_BRICKS.defaultBlockState();
            return Blocks.BLACKSTONE.defaultBlockState();
        }
        if (dimension == Level.END) {
            if (roll < 0.16F) return Blocks.PURPUR_BLOCK.defaultBlockState();
            if (roll < 0.29F) return Blocks.PURPUR_PILLAR.defaultBlockState();
            return Blocks.END_STONE_BRICKS.defaultBlockState();
        }
        if (roll < 0.16F) return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        if (roll < 0.29F) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        return Blocks.STONE_BRICKS.defaultBlockState();
    }

    private static void set(LevelAccessor level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
    }
}
