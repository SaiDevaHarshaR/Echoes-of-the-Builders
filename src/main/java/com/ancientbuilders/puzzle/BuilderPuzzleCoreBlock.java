package com.ancientbuilders.puzzle;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Inspects a nearby puzzle and records the ruin discovery. */
public final class BuilderPuzzleCoreBlock extends Block {
    public BuilderPuzzleCoreBlock(BlockBehaviour.Properties properties) { super(properties); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer serverPlayer) {
            com.ancientbuilders.quest.DiscoveryService.record(serverPlayer, "ancient_ruin", pos);
            PuzzleService.inspect(serverPlayer, pos);
        }
        return InteractionResult.CONSUME;
    }
}
