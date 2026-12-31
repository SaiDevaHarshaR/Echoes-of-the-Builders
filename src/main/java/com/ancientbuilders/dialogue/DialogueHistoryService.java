package com.ancientbuilders.dialogue;

import com.ancientbuilders.entity.BuilderEntity;
import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Bounded per-player transcript of completed Builder conversations. */
public final class DialogueHistoryService {
    private static final String RECORD = "player_dialogue_history";
    private static final int MAX_TURNS = 40;
    private static final int MAX_SHOWN = 8;

    private DialogueHistoryService() {}

    public static void recordTurn(ServerPlayer player, BuilderEntity builder,
                                  String playerLine, String builderLine, long tick) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String key = player.getUUID().toString();
        CompoundTag history = data.get(RECORD, key).orElseGet(CompoundTag::new);
        ListTag turns = history.getList("turns", Tag.TAG_COMPOUND);
        CompoundTag turn = new CompoundTag();
        turn.putString("builder", bounded(builder.getProfileLabel(), 64));
        turn.putString("builderId", builder.getUUID().toString());
        turn.putString("player", bounded(playerLine, 280));
        turn.putString("reply", bounded(builderLine, 512));
        turn.putLong("tick", Math.max(0L, tick));
        while (turns.size() >= MAX_TURNS) turns.remove(0);
        turns.add(turn);
        history.put("turns", turns);
        data.put(RECORD, key, history);
    }


    /** Compact continuity snippets for one Builder/player pair; never mixes other residents' transcripts. */
    public static java.util.List<String> recentForBuilder(ServerPlayer player, java.util.UUID builderId, int limit) {
        CompoundTag history = LivingSocietyData.get(player.getServer())
                .get(RECORD, player.getUUID().toString()).orElseGet(CompoundTag::new);
        ListTag turns = history.getList("turns", Tag.TAG_COMPOUND);
        java.util.ArrayList<String> selected = new java.util.ArrayList<>();
        for (int index = turns.size() - 1; index >= 0 && selected.size() < Math.max(0, Math.min(5, limit)); index--) {
            CompoundTag turn = turns.getCompound(index);
            if (!builderId.toString().equals(turn.getString("builderId"))) continue;
            selected.add(0, "Player: " + turn.getString("player") + " | Builder: " + turn.getString("reply"));
        }
        return java.util.List.copyOf(selected);
    }

    /** Last completed conversation turns for the server-synchronised journal page. */
    public static java.util.List<String> journalLines(ServerPlayer player, int limit) {
        CompoundTag history = LivingSocietyData.get(player.getServer())
                .get(RECORD, player.getUUID().toString()).orElseGet(CompoundTag::new);
        ListTag turns = history.getList("turns", Tag.TAG_COMPOUND);
        int bounded = Math.max(0, Math.min(20, limit));
        java.util.ArrayList<String> lines = new java.util.ArrayList<>();
        for (int index = Math.max(0, turns.size() - bounded); index < turns.size(); index++) {
            CompoundTag turn = turns.getCompound(index);
            lines.add("[" + turn.getString("builder") + "] You: " + turn.getString("player"));
            lines.add("[" + turn.getString("builder") + "] " + turn.getString("reply"));
        }
        return java.util.List.copyOf(lines);
    }

    public static int show(ServerPlayer player) {
        CompoundTag history = LivingSocietyData.get(player.getServer())
                .get(RECORD, player.getUUID().toString()).orElseGet(CompoundTag::new);
        ListTag turns = history.getList("turns", Tag.TAG_COMPOUND);
        player.sendSystemMessage(Component.literal("--- Recent Builder Conversations ---"));
        if (turns.isEmpty()) {
            player.sendSystemMessage(Component.literal("No completed conversations have been recorded yet."));
            return 0;
        }
        int start = Math.max(0, turns.size() - MAX_SHOWN);
        for (int index = start; index < turns.size(); index++) {
            CompoundTag turn = turns.getCompound(index);
            player.sendSystemMessage(Component.literal("[" + turn.getString("builder") + "] You: "
                    + turn.getString("player")));
            player.sendSystemMessage(Component.literal("[" + turn.getString("builder") + "] "
                    + turn.getString("reply")));
        }
        player.sendSystemMessage(Component.literal("Showing " + (turns.size() - start) + " of " + turns.size() + " saved turns."));
        return turns.size() - start;
    }

    private static String bounded(String value, int limit) {
        if (value == null || value.isBlank()) return "";
        String clean = value.strip();
        return clean.substring(0, Math.min(limit, clean.length()));
    }
}
