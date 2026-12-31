package com.ancientbuilders.progression;

import com.ancientbuilders.AncientBuilders;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Persistent, per-player RPG ability points, unlocks and cooldowns. */
public final class PlayerAbilityData extends SavedData {
    private static final String NAME = AncientBuilders.MOD_ID + "_abilities";
    private static final int MAX_PLAYERS = 10_000;
    public static final SavedData.Factory<PlayerAbilityData> FACTORY = new SavedData.Factory<>(
            PlayerAbilityData::new, PlayerAbilityData::load, DataFixTypes.LEVEL);

    private final Map<UUID, AbilityState> states = new HashMap<>();

    public static PlayerAbilityData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public int points(UUID player) { return state(player).points; }
    public boolean unlocked(UUID player, String ability) { return state(player).unlocked.contains(ability); }
    public long lastCast(UUID player, String ability) { return state(player).lastCast.getOrDefault(ability, Long.MIN_VALUE); }

    public Set<String> unlockedAbilities(UUID player) { return Set.copyOf(state(player).unlocked); }

    /** Merge progression without importing old-world cooldown timestamps. */
    public int mergeImported(UUID player, int importedPoints, Set<String> importedUnlocks) {
        if (player == null) return 0;
        AbilityState current = state(player);
        int beforePoints = current.points;
        int beforeUnlocks = current.unlocked.size();
        current.points = Math.max(current.points, Math.max(0, Math.min(100, importedPoints)));
        if (importedUnlocks != null) {
            for (String ability : importedUnlocks) {
                if (com.ancientbuilders.progression.AbilityService.isKnownAbility(ability)) {
                    current.unlocked.add(ability);
                }
            }
        }
        int changed = (current.points != beforePoints ? 1 : 0)
                + (current.unlocked.size() - beforeUnlocks);
        if (changed > 0) setDirty();
        return changed;
    }

    public boolean grant(UUID player, int amount) {
        if (amount <= 0) return false;
        if (!states.containsKey(player) && states.size() >= MAX_PLAYERS) return false;
        AbilityState state = state(player);
        state.points = Math.min(100, state.points + amount);
        setDirty();
        return true;
    }

    public boolean unlock(UUID player, String ability) {
        AbilityState state = state(player);
        if (state.points <= 0 || state.unlocked.contains(ability)) return false;
        state.points--;
        state.unlocked.add(ability);
        setDirty();
        return true;
    }

    public void recordCast(UUID player, String ability, long tick) {
        state(player).lastCast.put(ability, Math.max(0L, tick));
        setDirty();
    }

    private AbilityState state(UUID player) {
        return states.computeIfAbsent(player, ignored -> new AbilityState());
    }

    public static PlayerAbilityData load(CompoundTag tag, HolderLookup.Provider registries) {
        PlayerAbilityData data = new PlayerAbilityData();
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(list.size(), MAX_PLAYERS); i++) {
            CompoundTag entry = list.getCompound(i);
            try {
                UUID id = entry.getUUID("id");
                AbilityState state = new AbilityState();
                state.points = Math.max(0, Math.min(100, entry.getInt("points")));
                ListTag unlocked = entry.getList("unlocked", Tag.TAG_STRING);
                for (int j = 0; j < Math.min(unlocked.size(), 32); j++) {
                    String ability = unlocked.getString(j);
                    if (ability.matches("[a-z_]{2,32}")) state.unlocked.add(ability);
                }
                ListTag cooldowns = entry.getList("cooldowns", Tag.TAG_COMPOUND);
                for (int j = 0; j < Math.min(cooldowns.size(), 32); j++) {
                    CompoundTag cooldown = cooldowns.getCompound(j);
                    String ability = cooldown.getString("ability");
                    if (ability.matches("[a-z_]{2,32}")) state.lastCast.put(ability, Math.max(0L, cooldown.getLong("tick")));
                }
                data.states.put(id, state);
            } catch (RuntimeException ignored) { }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, AbilityState> player : states.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", player.getKey());
            entry.putInt("points", player.getValue().points);
            ListTag unlocked = new ListTag();
            for (String ability : player.getValue().unlocked) unlocked.add(net.minecraft.nbt.StringTag.valueOf(ability));
            entry.put("unlocked", unlocked);
            ListTag cooldowns = new ListTag();
            for (Map.Entry<String, Long> cooldown : player.getValue().lastCast.entrySet()) {
                CompoundTag value = new CompoundTag();
                value.putString("ability", cooldown.getKey());
                value.putLong("tick", cooldown.getValue());
                cooldowns.add(value);
            }
            entry.put("cooldowns", cooldowns);
            list.add(entry);
        }
        tag.put("players", list);
        return tag;
    }

    private static final class AbilityState {
        private int points;
        private final Set<String> unlocked = new HashSet<>();
        private final Map<String, Long> lastCast = new HashMap<>();
    }
}
