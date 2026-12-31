package com.ancientbuilders.puzzle;

import com.ancientbuilders.quest.DiscoveryService;
import com.ancientbuilders.data.SpecialBuilderWorldData;
import com.ancientbuilders.quest.QuestEventType;
import com.ancientbuilders.quest.QuestService;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** Validates rune input on the logical server and records two-stage solutions. */
public final class PuzzleService {
    private PuzzleService() {}

    public static void inspect(ServerPlayer player, BlockPos core) {
        PuzzleProgressRecord progress = getProgress(player, core);
        if (progress.solved()) {
            com.ancientbuilders.boss.BossCampaignService.trySpawnNext(player, core);
            player.sendSystemMessage(Component.literal("The mechanism is silent. Its sequence has already been completed."));
            return;
        }
        player.sendSystemMessage(Component.literal(progress.stage() == 0
                ? "The mechanism waits for the three runes to answer from west to east."
                : "The first seal has opened. The second sequence returns from east to west."));
        player.sendSystemMessage(Component.literal("Progress: stage " + (progress.stage() + 1)
                + ", rune " + (progress.nextIndex() + 1) + "/3."));
    }

    public static void pressRune(ServerPlayer player, BlockPos core, int runeIndex, BlockPos runePosition) {
        if (runeIndex < 0 || runeIndex > 2) return;
        String key = puzzleKey(player.serverLevel(), core);
        PuzzleProgressData data = PuzzleProgressData.get(player.getServer());
        PuzzleProgressRecord current = data.find(key)
                .orElse(new PuzzleProgressRecord(key, 0, 0, false, player.getServer().getTickCount()));
        if (current.solved()) {
            player.sendSystemMessage(Component.literal("This mechanism has already been solved."));
            return;
        }

        int expected = expectedRune(player.serverLevel(), core, current.stage(), current.nextIndex());
        long tick = player.getServer().getTickCount();
        if (runeIndex != expected) {
            data.put(current.withProgress(current.stage(), 0, false, tick));
            resetRunes(player.serverLevel(), core);
            player.sendSystemMessage(Component.literal("The sequence breaks. The runes fall silent; begin this stage again."));
            return;
        }

        player.serverLevel().setBlock(runePosition,
                player.serverLevel().getBlockState(runePosition).setValue(BuilderPuzzleRuneBlock.POWERED, true), 3);
        int next = current.nextIndex() + 1;
        if (next < 3) {
            data.put(current.withProgress(current.stage(), next, false, tick));
            player.sendSystemMessage(Component.literal("The rune resonates. " + (3 - next) + " remain."));
            return;
        }

        if (current.stage() == 0) {
            data.put(current.withProgress(1, 0, false, tick));
            resetRunes(player.serverLevel(), core);
            player.sendSystemMessage(Component.literal("The first seal opens. The second sequence reverses the first."));
            return;
        }

        data.put(current.withProgress(2, 3, true, tick));
        player.sendSystemMessage(Component.literal("The mechanism releases its final resonance. Puzzle solved."));
        SpecialBuilderWorldData.get(player.getServer()).adjustConduct(player.getUUID(), 3);
        QuestService.recordEvent(player, QuestEventType.PUZZLE, "ancient_rune_sequence");
        DiscoveryService.record(player, "ancient_puzzle", core);
        com.ancientbuilders.boss.BossCampaignService.trySpawnNext(player, core);
    }

    private static PuzzleProgressRecord getProgress(ServerPlayer player, BlockPos core) {
        String key = puzzleKey(player.serverLevel(), core);
        return PuzzleProgressData.get(player.getServer()).find(key)
                .orElse(new PuzzleProgressRecord(key, 0, 0, false, player.getServer().getTickCount()));
    }

    private static void resetRunes(Level level, BlockPos core) {
        BlockPos[] positions = new BlockPos[]{core.offset(-2, 0, -2), core.offset(0, 0, -2), core.offset(2, 0, -2)};
        for (BlockPos position : positions) {
            var state = level.getBlockState(position);
            if (state.getBlock() instanceof BuilderPuzzleRuneBlock && state.getValue(BuilderPuzzleRuneBlock.POWERED)) {
                level.setBlock(position, state.setValue(BuilderPuzzleRuneBlock.POWERED, false), 3);
            }
        }
    }

    private static int expectedRune(Level level, BlockPos core, int stage, int nextIndex) {
        return RuneSequence.expectedRune(stage, nextIndex);
    }

    private static String puzzleKey(Level level, BlockPos core) {
        return level.dimension().location() + ":" + core.asLong();
    }
}
