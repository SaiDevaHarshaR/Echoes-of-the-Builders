package com.ancientbuilders.society;

import com.ancientbuilders.AncientBuilders;
import com.ancientbuilders.society.BoundedRecordCapacityPolicy;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Bounded persistent ledger for emergent, spoiler-neutral Builder society events. */
public final class LivingSocietyData extends SavedData {
    private static final String DATA_NAME = AncientBuilders.MOD_ID + "_living_society";
    private static final int MAX_RECORDS = 60_000;
    private static final int MAX_JOURNAL_PER_BUILDER = 96;

    public static final SavedData.Factory<LivingSocietyData> FACTORY = new SavedData.Factory<>(
            LivingSocietyData::new, LivingSocietyData::load, DataFixTypes.LEVEL);

    private final Map<String, CompoundTag> records = new LinkedHashMap<>();
    // Runtime-only scheduler marker; deliberately not serialized because server tickCount resets on restart.
    private long lastCampLifecycleTick = Long.MIN_VALUE / 2;

    public static LivingSocietyData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public static LivingSocietyData load(CompoundTag root, HolderLookup.Provider registries) {
        LivingSocietyData data = new LivingSocietyData();
        ListTag list = root.getList("records", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(list.size(), MAX_RECORDS); i++) {
            CompoundTag entry = list.getCompound(i);
            String type = bounded(entry.getString("type"), 40);
            String key = bounded(entry.getString("key"), 180);
            if (type.isBlank() || key.isBlank() || !entry.contains("data", Tag.TAG_COMPOUND)) continue;
            data.records.put(type + ":" + key, entry.getCompound("data").copy());
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag root, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        records.forEach((compoundKey, value) -> {
            int split = compoundKey.indexOf(':');
            if (split < 1) return;
            CompoundTag entry = new CompoundTag();
            entry.putString("type", compoundKey.substring(0, split));
            entry.putString("key", compoundKey.substring(split + 1));
            entry.put("data", value.copy());
            list.add(entry);
        });
        root.put("records", list);
        root.putInt("schemaVersion", 1);
        return root;
    }

    public Optional<CompoundTag> get(String type, String key) {
        CompoundTag value = records.get(recordKey(type, key));
        return value == null ? Optional.empty() : Optional.of(value.copy());
    }

    /**
     * Writes a record unless the bounded map is full. Callers that perform item mutations must
     * check the result before changing inventories; silently dropping a PREPARED journal would
     * make the following mutation impossible to audit after a restart.
     */
    public boolean put(String type, String key, CompoundTag value) {
        String recordKey = recordKey(type, key);
        if (!BoundedRecordCapacityPolicy.canWrite(records.size(), MAX_RECORDS, records.containsKey(recordKey))) {
            return false;
        }
        records.put(recordKey, value.copy());
        setDirty();
        return true;
    }

    public boolean putIfAbsent(String type, String key, CompoundTag value) {
        String recordKey = recordKey(type, key);
        if (records.containsKey(recordKey)
                || !BoundedRecordCapacityPolicy.canWrite(records.size(), MAX_RECORDS, false)) return false;
        records.put(recordKey, value.copy());
        setDirty();
        return true;
    }

    /** True when the map can accommodate this key, including writes to an existing record. */
    public boolean canPut(String type, String key) {
        String recordKey = recordKey(type, key);
        return BoundedRecordCapacityPolicy.canWrite(records.size(), MAX_RECORDS, records.containsKey(recordKey));
    }

    /** True when a known number of new unique records can be reserved on the current server thread. */
    public boolean canFitNewRecords(int requiredNewRecords) {
        return BoundedRecordCapacityPolicy.canFitNewRecords(records.size(), MAX_RECORDS, requiredNewRecords);
    }

    public boolean contains(String type, String key) {
        return records.containsKey(recordKey(type, key));
    }

    public List<CompoundTag> list(String type) {
        String prefix = type + ":";
        List<CompoundTag> result = new ArrayList<>();
        records.forEach((key, value) -> {
            if (key.startsWith(prefix)) result.add(value.copy());
        });
        return List.copyOf(result);
    }

    public void remove(String type, String key) {
        if (records.remove(recordKey(type, key)) != null) setDirty();
    }

    public int count(String type) {
        String prefix = type + ":";
        return (int) records.keySet().stream().filter(key -> key.startsWith(prefix)).count();
    }

    public int recordCount() { return records.size(); }

    public int remainingCapacity() { return Math.max(0, MAX_RECORDS - records.size()); }

    public int maximumRecordCount() { return MAX_RECORDS; }

    /** Runs shared camp maintenance once per server interval, regardless of entity-local tick phases. */
    public boolean tryBeginCampLifecycle(long serverTick, long intervalTicks) {
        if (serverTick - lastCampLifecycleTick < intervalTicks) return false;
        lastCampLifecycleTick = serverTick;
        return true;
    }

    public List<CompoundTag> journalFor(String builderUuid, int limit) {
        List<CompoundTag> entries = list("journal").stream()
                .filter(tag -> builderUuid.equals(tag.getString("builder")))
                .sorted(Comparator.comparingLong(tag -> tag.getLong("tick")))
                .toList();
        int boundedLimit = Math.max(0, Math.min(MAX_JOURNAL_PER_BUILDER, limit));
        return entries.subList(Math.max(0, entries.size() - boundedLimit), entries.size());
    }

    public boolean hasRecent(String type, String key, long currentTick, long cooldown) {
        return get(type, key).map(record -> currentTick - record.getLong("tick") < cooldown).orElse(false);
    }

    private static String recordKey(String type, String key) {
        return bounded(type, 40) + ":" + bounded(key, 180);
    }

    private static String bounded(String value, int limit) {
        if (value == null || value.isBlank()) return "";
        String clean = value.strip();
        return clean.substring(0, Math.min(limit, clean.length()));
    }
}
