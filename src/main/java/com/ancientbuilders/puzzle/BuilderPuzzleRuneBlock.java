package com.ancientbuilders.puzzle;

import com.ancientbuilders.worldgen.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.server.level.ServerPlayer;

/** One of three numbered runes in a generated, two-stage ancient mechanism. */
public final class BuilderPuzzleRuneBlock extends Block {
    public static final IntegerProperty RUNE_INDEX = IntegerProperty.create("rune_index", 0, 2);
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");

    public BuilderPuzzleRuneBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(RUNE_INDEX, 0).setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RUNE_INDEX, POWERED);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.CONSUME;
        BlockPos core = findPuzzleCore(level, pos);
        if (core == null) {
            serverPlayer.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "This rune is dormant. No linked mechanism can be found nearby."));
            return InteractionResult.CONSUME;
        }
        PuzzleService.pressRune(serverPlayer, core, state.getValue(RUNE_INDEX), pos);
        return InteractionResult.CONSUME;
    }

    private static BlockPos findPuzzleCore(Level level, BlockPos rune) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -5; dz <= 5; dz++) {
                    cursor.set(rune.getX() + dx, rune.getY() + dy, rune.getZ() + dz);
                    if (level.getBlockState(cursor).is(ModBlocks.ANCIENT_PUZZLE_CORE.get())) return cursor.immutable();
                }
            }
        }
        return null;
    }
}
