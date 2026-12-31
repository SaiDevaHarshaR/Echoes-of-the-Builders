package com.ancientbuilders.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Rare, district-based ancient settlement. The layout is deterministic in shape but
 * palette-aware for each dimension. It deliberately places no entities during worldgen.
 */
public final class CivilizationSiteFeature extends Feature<NoneFeatureConfiguration> {
    private static final int RADIUS = 24;

    public CivilizationSiteFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        LevelAccessor level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        var dimension = level.getLevel().dimension();
        BlockState ground = level.getBlockState(origin.below());
        if (ground.isAir() || !ground.getFluidState().isEmpty()) return false;

        Palette palette = paletteFor(dimension);
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();

        // Keep structures on a reasonably flat, dry, obstruction-free footprint.
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                int wx = origin.getX() + x;
                int wz = origin.getZ() + z;
                int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, wz);
                if (Math.abs(surface - origin.getY()) > 2) return false;
                mutable.set(wx, origin.getY() - 1, wz);
                BlockState floor = level.getBlockState(mutable);
                if (floor.isAir() || !floor.getFluidState().isEmpty()) return false;
                for (int y = 0; y <= 9; y++) {
                    mutable.set(wx, origin.getY() + y, wz);
                    BlockState existing = level.getBlockState(mutable);
                    if (!existing.isAir() && !existing.canBeReplaced()) return false;
                }
            }
        }

        // Settlement floor, central plaza and the four principal roads.
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                boolean road = (Math.abs(x) <= 1 || Math.abs(z) <= 1)
                        && Math.abs(x) + Math.abs(z) <= RADIUS + 1;
                boolean plaza = Math.abs(x) <= 5 && Math.abs(z) <= 5;
                if (road || plaza) put(level, mutable, origin, x, 0, z,
                        random.nextFloat() < 0.08F ? palette.detail : palette.base);
            }
        }

        // Defensive ring, four gates and corner watchtowers.
        for (int edge = -RADIUS; edge <= RADIUS; edge++) {
            if (Math.abs(edge) > 2) {
                for (int y = 1; y <= 2; y++) {
                    put(level, mutable, origin, edge, y, -RADIUS, palette.wall);
                    put(level, mutable, origin, edge, y, RADIUS, palette.wall);
                    put(level, mutable, origin, -RADIUS, y, edge, palette.wall);
                    put(level, mutable, origin, RADIUS, y, edge, palette.wall);
                }
            }
        }
        for (int[] corner : new int[][]{{-RADIUS,-RADIUS},{-RADIUS,RADIUS},{RADIUS,-RADIUS},{RADIUS,RADIUS}}) {
            tower(level, mutable, origin, corner[0], corner[1], palette);
        }
        for (int[] gate : new int[][]{{0,-RADIUS},{0,RADIUS},{-RADIUS,0},{RADIUS,0}}) {
            for (int y = 1; y <= 3; y++) {
                put(level, mutable, origin, gate[0], y, gate[1], palette.pillar);
            }
            put(level, mutable, origin, gate[0], 4, gate[1], Blocks.LANTERN.defaultBlockState());
        }

        // Central civic hall and public memory plaza.
        building(level, mutable, origin, 0, 0, 9, 4, palette,
                ModBlocks.BUILDER_MEMORY_ANCHOR.get().defaultBlockState(), true);
        put(level, mutable, origin, 0, 1, -5, ModBlocks.ANCIENT_INSCRIPTION.get().defaultBlockState());
        put(level, mutable, origin, 0, 1, 5, ModBlocks.ANCIENT_MARKER.get().defaultBlockState());
        put(level, mutable, origin, -4, 1, 0, Blocks.BELL.defaultBlockState());

        // Four civic districts: sanctuary, archive, forge/workshop and common hall.
        building(level, mutable, origin, 0, -13, 9, 6, palette, palette.ceremony, true);
        building(level, mutable, origin, 13, 0, 9, 6, palette,
                Blocks.BOOKSHELF.defaultBlockState(), true);
        building(level, mutable, origin, -13, 0, 9, 6, palette,
                dimension == Level.NETHER ? Blocks.BLAST_FURNACE.defaultBlockState() : Blocks.CRAFTING_TABLE.defaultBlockState(), true);
        building(level, mutable, origin, 0, 13, 9, 6, palette,
                Blocks.BARREL.defaultBlockState(), true);

        // Eight homes form a residential ring around the civic districts.
        int[][] homes = {{-15,-15},{15,-15},{-15,15},{15,15},{-21,-6},{21,-6},{-21,6},{21,6}};
        for (int i = 0; i < homes.length; i++) {
            BlockState interior = switch (i % 3) {
                case 0 -> Blocks.BED.defaultBlockState();
                case 1 -> Blocks.CRAFTING_TABLE.defaultBlockState();
                default -> Blocks.BARREL.defaultBlockState();
            };
            smallHouse(level, mutable, origin, homes[i][0], homes[i][1], palette, interior);
            // Every household receives an accessible work surface. Keep the central bed or
            // designated storage barrel intact; station search is deliberately local to home.
            put(level, mutable, origin, homes[i][0] - 1, 1, homes[i][1] + 1,
                    Blocks.CRAFTING_TABLE.defaultBlockState());
        }
        // Durable yard pads give settlement residents safe, non-roof spawn locations.
        int[][] residentYards = {{-15,-18},{15,-18},{-15,12},{15,12},{-21,-9},{21,-9},{-21,3},{21,3}};
        for (int[] yard : residentYards) {
            put(level, mutable, origin, yard[0], 0, yard[1], palette.base);
            put(level, mutable, origin, yard[0], 0, yard[1] - 1, palette.base);
        }

        // Four protected growing plots occupy the residential quarter edges.
        for (int x : new int[]{-8, 8}) {
            farm(level, mutable, origin, x, -20, palette);
            farm(level, mutable, origin, x, 20, palette);
        }

        // Market stalls sit between the civic core and residential ring.
        for (int x : new int[]{-7, 7}) {
            for (int z : new int[]{-11, 11}) {
                put(level, mutable, origin, x, 1, z, palette.pillar);
                put(level, mutable, origin, x, 2, z, Blocks.LANTERN.defaultBlockState());
                put(level, mutable, origin, x, 1, z + (z > 0 ? 1 : -1), Blocks.BARREL.defaultBlockState());
            }
        }
        put(level, mutable, origin, -2, 1, 4, ModBlocks.ANCIENT_MARKER.get().defaultBlockState());
        put(level, mutable, origin, 2, 1, 4, ModBlocks.ANCIENT_INSCRIPTION.get().defaultBlockState());
        return true;
    }

    private static Palette paletteFor(net.minecraft.resources.ResourceKey<Level> dimension) {
        if (dimension == Level.NETHER) return new Palette(
                Blocks.POLISHED_BLACKSTONE.defaultBlockState(),
                Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(),
                Blocks.NETHER_BRICKS.defaultBlockState(),
                Blocks.BASALT.defaultBlockState(),
                Blocks.BLACKSTONE.defaultBlockState(),
                Blocks.CHAIN.defaultBlockState(),
                Blocks.GILDED_BLACKSTONE.defaultBlockState(),
                Blocks.CRYING_OBSIDIAN.defaultBlockState());
        if (dimension == Level.END) return new Palette(
                Blocks.END_STONE_BRICKS.defaultBlockState(),
                Blocks.PURPUR_BLOCK.defaultBlockState(),
                Blocks.PURPUR_PILLAR.defaultBlockState(),
                Blocks.PURPUR_BLOCK.defaultBlockState(),
                Blocks.END_STONE_BRICKS.defaultBlockState(),
                Blocks.END_ROD.defaultBlockState(),
                Blocks.PURPUR_PILLAR.defaultBlockState(),
                Blocks.END_STONE.defaultBlockState());
        return new Palette(
                Blocks.STONE_BRICKS.defaultBlockState(),
                Blocks.MOSSY_STONE_BRICKS.defaultBlockState(),
                Blocks.CHISELED_STONE_BRICKS.defaultBlockState(),
                Blocks.POLISHED_ANDESITE.defaultBlockState(),
                Blocks.COBBLESTONE.defaultBlockState(),
                Blocks.OAK_FENCE.defaultBlockState(),
                Blocks.LANTERN.defaultBlockState(),
                Blocks.AMETHYST_BLOCK.defaultBlockState());
    }

    private static void tower(LevelAccessor level, BlockPos.MutableBlockPos mutable, BlockPos origin,
                              int x, int z, Palette p) {
        for (int y = 1; y <= 6; y++) {
            put(level, mutable, origin, x, y, z, p.wall);
            if (y <= 4) {
                put(level, mutable, origin, x + 1, y, z, p.wall);
                put(level, mutable, origin, x - 1, y, z, p.wall);
                put(level, mutable, origin, x, y, z + 1, p.wall);
                put(level, mutable, origin, x, y, z - 1, p.wall);
            }
        }
        put(level, mutable, origin, x, 7, z, p.detail);
        put(level, mutable, origin, x, 8, z, ModBlocks.ANCIENT_MARKER.get().defaultBlockState());
        put(level, mutable, origin, x, 7, z + 1, Blocks.LANTERN.defaultBlockState());
    }

    private static void building(LevelAccessor level, BlockPos.MutableBlockPos mutable, BlockPos origin,
                                 int cx, int cz, int width, int wallHeight, Palette p,
                                 BlockState interior, boolean roof) {
        int half = width / 2;
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                boolean edge = Math.abs(x) == half || Math.abs(z) == half;
                if (edge) {
                    for (int y = 1; y <= wallHeight; y++) {
                        if (z == -half && x == 0 && y <= 2) continue;
                        put(level, mutable, origin, cx + x, y, cz + z, p.wall);
                    }
                }
                if (roof) put(level, mutable, origin, cx + x, wallHeight + 1, cz + z, p.roof);
            }
        }
        put(level, mutable, origin, cx, 1, cz, interior);
        put(level, mutable, origin, cx, wallHeight + 2, cz, p.pillar);
        put(level, mutable, origin, cx, wallHeight + 3, cz, p.detail);
        put(level, mutable, origin, cx, wallHeight + 1, cz - half, Blocks.AIR.defaultBlockState());
    }

    private static void smallHouse(LevelAccessor level, BlockPos.MutableBlockPos mutable, BlockPos origin,
                                   int cx, int cz, Palette p, BlockState interior) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) == 2 || Math.abs(z) == 2) {
                    put(level, mutable, origin, cx + x, 1, cz + z, p.wall);
                    put(level, mutable, origin, cx + x, 2, cz + z, p.wall);
                }
                put(level, mutable, origin, cx + x, 3, cz + z, p.roof);
            }
        }
        put(level, mutable, origin, cx, 1, cz, interior);
        put(level, mutable, origin, cx, 1, cz - 2, Blocks.AIR.defaultBlockState());
        put(level, mutable, origin, cx, 2, cz - 2, Blocks.AIR.defaultBlockState());
        put(level, mutable, origin, cx + 1, 1, cz + 1, Blocks.LANTERN.defaultBlockState());
    }

    private static void farm(LevelAccessor level, BlockPos.MutableBlockPos mutable, BlockPos origin,
                             int cx, int cz, Palette p) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (x == 0) put(level, mutable, origin, cx + x, 0, cz + z, Blocks.WATER.defaultBlockState());
                else {
                    put(level, mutable, origin, cx + x, 0, cz + z, Blocks.FARMLAND.defaultBlockState());
                    put(level, mutable, origin, cx + x, 1, cz + z, Blocks.WHEAT.defaultBlockState());
                }
            }
        }
        put(level, mutable, origin, cx - 3, 1, cz, p.pillar);
        put(level, mutable, origin, cx + 3, 1, cz, p.pillar);
    }

    private static void put(LevelAccessor level, BlockPos.MutableBlockPos mutable, BlockPos origin,
                            int dx, int dy, int dz, BlockState state) {
        mutable.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
        level.setBlock(mutable, state, 2);
    }

    private record Palette(BlockState base, BlockState wall, BlockState detail, BlockState roof,
                           BlockState pillar, BlockState fence, BlockState ceremony, BlockState accent) {}
}
