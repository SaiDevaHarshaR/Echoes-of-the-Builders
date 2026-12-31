package com.ancientbuilders.puzzle;

import com.ancientbuilders.AncientBuilders;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** World-persistent puzzle state, bounded to avoid unbounded save growth. */
public final class PuzzleProgressData extends SavedData {
    private static final String NAME = AncientBuilders.MOD_ID + "_puzzles";
    private static final int MAX_PUZZLES = 20_000;
    public static final SavedData.Factory<PuzzleProgressData> FACTORY = new SavedData.Factory<>(
            PuzzleProgressData::new, PuzzleProgressData::load, DataFixTypes.LEVEL);

    private final Map<String, PuzzleProgressRecord> records = new LinkedHashMap<>();

    public static PuzzleProgressData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public Optional<PuzzleProgressRecord> find(String key) {
        return Optional.ofNullable(records.get(key));
    }

    public boolean put(PuzzleProgressRecord record) {
        if (!records.containsKey(record.puzzleKey()) && records.size() >= MAX_PUZZLES) return false;
        records.put(record.puzzleKey(), record);
        setDirty();
        return true;
    }

    public static PuzzleProgressData load(CompoundTag tag, HolderLookup.Provider registries) {
        PuzzleProgressData data = new PuzzleProgressData();
        ListTag list = tag.getList("puzzles", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(list.size(), MAX_PUZZLES); i++) {
            CompoundTag entry = list.getCompound(i);
            try {
                PuzzleProgressRecord record = new PuzzleProgressRecord(
                        entry.getString("key"), entry.getInt("stage"), entry.getInt("next"),
                        entry.getBoolean("solved"), entry.getLong("updated"));
                data.records.put(record.puzzleKey(), record);
            } catch (RuntimeException ignored) {
                // Skip malformed individual records and preserve the rest of the journal.
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (PuzzleProgressRecord record : records.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putString("key", record.puzzleKey());
            entry.putInt("stage", record.stage());
            entry.putInt("next", record.nextIndex());
            entry.putBoolean("solved", record.solved());
            entry.putLong("updated", record.updatedTick());
            list.add(entry);
        }
        tag.put("puzzles", list);
        return tag;
    }
}
