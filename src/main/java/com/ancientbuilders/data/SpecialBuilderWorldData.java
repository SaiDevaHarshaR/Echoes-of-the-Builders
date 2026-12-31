package com.ancientbuilders.data;

import com.ancientbuilders.AncientBuilders;
import com.ancientbuilders.simulation.BuilderAlignment;
import com.ancientbuilders.simulation.SpecialBuilderCharacter;
import com.ancientbuilders.simulation.SpecialBuilderAlignmentResolver;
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

/** Per-world, per-player conduct and named-character encounter state. */
public final class SpecialBuilderWorldData extends SavedData {
    private static final String DATA_NAME = AncientBuilders.MOD_ID + "_special_builders";
    private static final int MAX_PLAYERS = 256;
    private static final int MAX_STATES = 1_024;

    public static final SavedData.Factory<SpecialBuilderWorldData> FACTORY = new SavedData.Factory<>(
            SpecialBuilderWorldData::new, SpecialBuilderWorldData::load, DataFixTypes.LEVEL);

    private final Map<UUID, Integer> conductScores = new HashMap<>();
    private final Map<String, String> alignments = new HashMap<>();
    private final Set<String> encountered = new HashSet<>();
    private long worldSeed;

    public static SpecialBuilderWorldData get(MinecraftServer server) {
        SpecialBuilderWorldData data = server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
        long currentSeed = server.overworld().getSeed();
        if (data.worldSeed != currentSeed) {
            data.worldSeed = currentSeed;
            data.setDirty();
        }
        return data;
    }

    public static SpecialBuilderWorldData load(CompoundTag tag, HolderLookup.Provider registries) {
        SpecialBuilderWorldData data = new SpecialBuilderWorldData();
        data.worldSeed = tag.getLong("worldSeed");
        ListTag conduct = tag.getList("conduct", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(conduct.size(), MAX_PLAYERS); i++) {
            CompoundTag entry = conduct.getCompound(i);
            try {
                data.conductScores.put(entry.getUUID("player"), clamp(entry.getInt("score"), -100, 100));
            } catch (RuntimeException ignored) { }
        }
        ListTag alignmentTags = tag.getList("alignments", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(alignmentTags.size(), MAX_STATES); i++) {
            CompoundTag entry = alignmentTags.getCompound(i);
            String key = bounded(entry.getString("key"), 160);
            String value = bounded(entry.getString("value"), 24);
            if (!key.isBlank() && !value.isBlank()) data.alignments.put(key, value);
        }
        ListTag encounterTags = tag.getList("encounters", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(encounterTags.size(), MAX_STATES); i++) {
            String key = bounded(encounterTags.getCompound(i).getString("key"), 160);
            if (!key.isBlank()) data.encountered.add(key);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("worldSeed", worldSeed);
        ListTag conduct = new ListTag();
        conductScores.forEach((player, score) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("player", player);
            entry.putInt("score", score);
            conduct.add(entry);
        });
        tag.put("conduct", conduct);

        ListTag alignmentTags = new ListTag();
        alignments.forEach((key, value) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("key", key);
            entry.putString("value", value);
            alignmentTags.add(entry);
        });
        tag.put("alignments", alignmentTags);

        ListTag encounterTags = new ListTag();
        encountered.forEach(key -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("key", key);
            encounterTags.add(entry);
        });
        tag.put("encounters", encounterTags);
        return tag;
    }

    public int conductScore(UUID playerId) { return conductScores.getOrDefault(playerId, 0); }

    public void adjustConduct(UUID playerId, int delta) {
        if (!conductScores.containsKey(playerId) && conductScores.size() >= MAX_PLAYERS) return;
        int next = clamp(conductScore(playerId) + delta, -100, 100);
        if (next != conductScore(playerId)) {
            conductScores.put(playerId, next);
            // Herobrine and Entity 303 remain responsive to the player's accumulated choices
            // until that figure has actually been encountered. After an encounter, its
            // disposition is stable for that world/player pair.
            for (SpecialBuilderCharacter character : new SpecialBuilderCharacter[]{
                    SpecialBuilderCharacter.HEROBRINE, SpecialBuilderCharacter.ENTITY_303}) {
                String key = stateKey(playerId, character);
                if (!encountered.contains(key)) {
                    BuilderAlignment refreshed = SpecialBuilderAlignmentResolver.resolve(
                            character, playerId, next, worldSeed);
                    if (alignments.size() < MAX_STATES || alignments.containsKey(key)) {
                        alignments.put(key, refreshed.name());
                    }
                }
            }
            setDirty();
        }
    }

    public BuilderAlignment alignmentFor(UUID playerId, SpecialBuilderCharacter character) {
        String key = stateKey(playerId, character);
        String stored = alignments.get(key);
        if (stored != null) {
            try { return BuilderAlignment.valueOf(stored); }
            catch (IllegalArgumentException ignored) { }
        }
        BuilderAlignment resolved = SpecialBuilderAlignmentResolver.resolve(
                character, playerId, conductScore(playerId), worldSeed);
        if (alignments.size() < MAX_STATES) {
            alignments.put(key, resolved.name());
            setDirty();
        }
        return resolved;
    }

    public boolean hasEncountered(UUID playerId, SpecialBuilderCharacter character) {
        return encountered.contains(stateKey(playerId, character));
    }

    public void markEncountered(UUID playerId, SpecialBuilderCharacter character) {
        String key = stateKey(playerId, character);
        if (encountered.size() < MAX_STATES && encountered.add(key)) setDirty();
    }

    public boolean preHerobrineEligible(UUID playerId) {
        return SpecialBuilderAlignmentResolver.preHerobrineEligible(
                hasEncountered(playerId, SpecialBuilderCharacter.HEROBRINE), conductScore(playerId));
    }

    private static String stateKey(UUID playerId, SpecialBuilderCharacter character) {
        return playerId + ":" + character.key();
    }

    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }
    private static String bounded(String value, int max) {
        if (value == null) return "";
        String clean = value.strip();
        return clean.substring(0, Math.min(max, clean.length()));
    }
}
