package com.ancientbuilders.worldgen;

import com.ancientbuilders.AncientBuilders;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import com.ancientbuilders.puzzle.BuilderPuzzleCoreBlock;
import com.ancientbuilders.puzzle.BuilderPuzzleRuneBlock;
import com.ancientbuilders.society.BuilderMemoryAnchorBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(BuiltInRegistries.BLOCK, AncientBuilders.MOD_ID);

    public static final Supplier<Block> ANCIENT_INSCRIPTION = BLOCKS.register("ancient_inscription",
            () -> new BuilderDiscoveryBlock(BlockBehaviour.Properties.of().strength(4.0F, 6.0F)
                    .requiresCorrectToolForDrops(), "ancient_inscription"));
    public static final Supplier<Block> ANCIENT_MARKER = BLOCKS.register("ancient_marker",
            () -> new BuilderDiscoveryBlock(BlockBehaviour.Properties.of().strength(4.0F, 6.0F)
                    .requiresCorrectToolForDrops(), "ancient_ruin"));
    public static final Supplier<Block> ANCIENT_PUZZLE_CORE = BLOCKS.register("ancient_puzzle_core",
            () -> new BuilderPuzzleCoreBlock(BlockBehaviour.Properties.of().strength(5.0F, 8.0F)
                    .requiresCorrectToolForDrops()));
    public static final Supplier<Block> ANCIENT_RUNE = BLOCKS.register("ancient_rune",
            () -> new BuilderPuzzleRuneBlock(BlockBehaviour.Properties.of().strength(4.0F, 6.0F)
                    .requiresCorrectToolForDrops()));
    public static final Supplier<Block> BUILDER_MEMORY_ANCHOR = BLOCKS.register("builder_memory_anchor",
            () -> new BuilderMemoryAnchorBlock(BlockBehaviour.Properties.of().strength(5.0F, 8.0F)
                    .requiresCorrectToolForDrops().lightLevel(state -> 5)));
    public static final Supplier<Block> BUILDER_TRAIL_MARKER = BLOCKS.register("builder_trail_marker",
            () -> new BuilderDiscoveryBlock(BlockBehaviour.Properties.of().strength(2.5F, 4.0F), "builder_trail"));

    private ModBlocks() {}
}
