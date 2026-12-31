package com.ancientbuilders.quest;

import com.ancientbuilders.AncientBuilders;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Per-world, per-player quest journal. Progress is stored as objective indices, not story text. */
public final class QuestProgressData extends SavedData {
    private static final String NAME = AncientBuilders.MOD_ID + "_quests";
    private static final int MAX_RECORDS = 20_000;
    public static final SavedData.Factory<QuestProgressData> FACTORY = new SavedData.Factory<>(
            QuestProgressData::new, QuestProgressData::load, DataFixTypes.LEVEL);

    private final Map<String, QuestProgressRecord> records = new LinkedHashMap<>();

    public static QuestProgressData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    private static String key(UUID player, String quest) { return player + ":" + quest; }

    public static QuestProgressData load(CompoundTag tag, HolderLookup.Provider registries) {
        QuestProgressData data = new QuestProgressData();
        ListTag list = tag.getList("progress", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(list.size(), MAX_RECORDS); i++) {
            CompoundTag entry = list.getCompound(i);
            try {
                QuestProgressRecord record = new QuestProgressRecord(
                        entry.getUUID("player"), entry.getString("quest"), entry.getInt("step"),
                        entry.getBoolean("completed"), entry.getLong("started"), entry.getLong("updated"));
                data.records.put(key(record.playerId(), record.questId()), record);
            } catch (RuntimeException ignored) { }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (QuestProgressRecord record : records.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("player", record.playerId());
            entry.putString("quest", record.questId());
            entry.putInt("step", record.stepIndex());
            entry.putBoolean("completed", record.completed());
            entry.putLong("started", record.startedTick());
            entry.putLong("updated", record.updatedTick());
            list.add(entry);
        }
        tag.put("progress", list);
        return tag;
    }

    public Optional<QuestProgressRecord> find(UUID player, String quest) {
        return Optional.ofNullable(records.get(key(player, quest)));
    }

    public boolean start(UUID player, String quest, long tick) {
        String key = key(player, quest);
        if (records.containsKey(key) || records.size() >= MAX_RECORDS) return false;
        records.put(key, new QuestProgressRecord(player, quest, 0, false, tick, tick));
        setDirty();
        return true;
    }

    public Optional<QuestProgressRecord> advance(UUID player, QuestDefinition definition, long tick) {
        String key = key(player, definition.id());
        QuestProgressRecord current = records.get(key);
        if (current == null || current.completed()) return Optional.empty();
        QuestProgressRecord next = current.advance(definition.objectives().size(), tick);
        records.put(key, next);
        setDirty();
        return Optional.of(next);
    }

    public List<QuestProgressRecord> forPlayer(UUID player) {
        return records.values().stream().filter(record -> record.playerId().equals(player)).toList();
    }

    /** Imports only known quest IDs and merges progress monotonically; an archive cannot downgrade progress. */
    public int mergeImported(UUID player, String questId, int stepIndex, boolean completed, long currentTick) {
        QuestDefinition definition = QuestCatalog.find(questId).orElse(null);
        if (definition == null || player == null) return 0;
        int importedStep = Math.max(0, Math.min(definition.objectives().size(), stepIndex));
        boolean importedComplete = completed || importedStep >= definition.objectives().size();
        String recordKey = key(player, questId);
        QuestProgressRecord current = records.get(recordKey);
        if (current != null && current.completed()) return 0;
        if (current != null && !importedComplete && current.stepIndex() >= importedStep) return 0;
        if (current == null && records.size() >= MAX_RECORDS) return 0;
        if (current != null) importedStep = Math.max(importedStep, current.stepIndex());
        if (importedComplete) importedStep = definition.objectives().size();
        long startTick = current == null ? Math.max(0L, currentTick) : current.startedTick();
        records.put(recordKey, new QuestProgressRecord(player, questId, importedStep,
                importedComplete, startTick, Math.max(startTick, currentTick)));
        setDirty();
        return 1;
    }
}
