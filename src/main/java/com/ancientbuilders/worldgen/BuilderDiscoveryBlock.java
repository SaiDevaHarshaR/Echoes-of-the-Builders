package com.ancientbuilders.worldgen;

import com.ancientbuilders.quest.DiscoveryService;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.BlockHitResult;

/** A world-generated point of interest that records a discovery when examined. */
public final class BuilderDiscoveryBlock extends Block {
    private final String discoveryKey;

    public BuilderDiscoveryBlock(BlockBehaviour.Properties properties, String discoveryKey) {
        super(properties);
        this.discoveryKey = discoveryKey;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            DiscoveryService.record(serverPlayer, discoveryKey, pos);
            if ("ancient_inscription".equals(discoveryKey)) {
                serverPlayer.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "Inscription: 'Let the answer pass from the western mark to the eastern mark; the second answer must return along the same path.'"));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
