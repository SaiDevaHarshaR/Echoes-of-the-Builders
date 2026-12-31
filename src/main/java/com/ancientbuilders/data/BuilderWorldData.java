package com.ancientbuilders.data;

import com.ancientbuilders.AncientBuilders;
import com.ancientbuilders.data.model.AdventureJournalEntry;
import com.ancientbuilders.data.model.BuilderMemoryRecord;
import com.ancientbuilders.data.model.BuilderProfileRecord;
import com.ancientbuilders.data.model.DiscoveryRecord;
import com.ancientbuilders.data.model.RelationshipRecord;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** World-scoped, versioned persistence. Story content is not hard-coded in this data layer. */
public final class BuilderWorldData extends SavedData {
    private static final String DATA_NAME = AncientBuilders.MOD_ID + "_world";
    private static final int SCHEMA_VERSION = 1;
    private static final int MAX_BUILDERS = 20_000;
    private static final int MAX_MEMORIES_PER_BUILDER = 64;
    private static final int MAX_TOTAL_MEMORIES = 100_000;
    private static final int MAX_RELATIONSHIPS = 40_000;
    private static final int MAX_JOURNAL_ENTRIES = 5_000;
    private static final int MAX_DISCOVERIES = 10_000;

    private static final String DEATHS_KEY = "deathSnapshots";
    private static final String BUILDERS_KEY = "builders";
    private static final String MEMORIES_KEY = "builderMemories";
    private static final String RELATIONSHIPS_KEY = "relationships";
    private static final String JOURNAL_KEY = "adventureJournal";
    private static final String DISCOVERIES_KEY = "discoveries";

    public static final SavedData.Factory<BuilderWorldData> FACTORY = new SavedData.Factory<>(
            BuilderWorldData::new,
            BuilderWorldData::load,
            DataFixTypes.LEVEL
    );

    private final Map<UUID, DeathSnapshot> deathSnapshots = new HashMap<>();
    private final Map<UUID, BuilderProfileRecord> builders = new LinkedHashMap<>();
    private final Map<UUID, List<BuilderMemoryRecord>> memories = new HashMap<>();
    private final Map<String, RelationshipRecord> relationships = new LinkedHashMap<>();
    private final List<AdventureJournalEntry> journal = new ArrayList<>();
    private final Map<UUID, DiscoveryRecord> discoveries = new LinkedHashMap<>();
    private int totalMemoryRecords;
    private long worldTicksObserved;
    private long adventureEventsRecorded;

    public static BuilderWorldData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public static BuilderWorldData load(CompoundTag tag, HolderLookup.Provider registries) {
        BuilderWorldData data = new BuilderWorldData();
        data.worldTicksObserved = Math.max(0L, tag.getLong("worldTicksObserved"));
        data.adventureEventsRecorded = Math.max(0L, tag.getLong("adventureEventsRecorded"));
        int storedVersion = tag.contains("schemaVersion", Tag.TAG_INT) ? tag.getInt("schemaVersion") : 0;

        // Death snapshots existed before this schema and are read independently of new records.
        ListTag deaths = tag.getList(DEATHS_KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < deaths.size(); i++) {
            CompoundTag entry = deaths.getCompound(i);
            try {
                UUID playerId = entry.getUUID("player");
                ResourceLocation dimensionId = ResourceLocation.parse(entry.getString("dimension"));
                ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, dimensionId);
                Vec3 position = new Vec3(entry.getDouble("x"), entry.getDouble("y"), entry.getDouble("z"));
                data.deathSnapshots.put(playerId, new DeathSnapshot(
                        dimension, position, entry.getFloat("yaw"), entry.getFloat("pitch")
                ));
            } catch (RuntimeException ignored) {
                // Skip malformed individual records, not the entire world save.
            }
        }

        // A future schema is not interpreted as version 1. Existing death data remains readable.
        if (storedVersion > SCHEMA_VERSION) return data;

        ListTag builderTags = tag.getList(BUILDERS_KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(builderTags.size(), MAX_BUILDERS); i++) {
            CompoundTag entry = builderTags.getCompound(i);
            try {
                UUID id = entry.getUUID("id");
                data.builders.put(id, new BuilderProfileRecord(
                        id,
                        bounded(entry.getString("label"), 64, "Ancient Builder"),
                        bounded(entry.getString("dimension"), 128, "minecraft:overworld"),
                        entry.getDouble("x"), entry.getDouble("y"), entry.getDouble("z"),
                        Math.max(0L, entry.getLong("firstSeen")),
                        Math.max(0L, entry.getLong("lastUpdated")),
                        entry.getBoolean("alive")
                ));
            } catch (RuntimeException ignored) {
                // Ignore a single corrupt profile.
            }
        }

        ListTag memoryTags = tag.getList(MEMORIES_KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < memoryTags.size(); i++) {
            CompoundTag entry = memoryTags.getCompound(i);
            try {
                UUID builderId = entry.getUUID("builder");
                BuilderMemoryRecord memory = new BuilderMemoryRecord(
                        entry.getUUID("id"), builderId,
                        bounded(entry.getString("category"), 48, "general"),
                        bounded(entry.getString("summary"), 512, ""),
                        Math.max(0L, entry.getLong("tick")),
                        clamp(entry.getInt("significance"), 0, 100)
                );
                List<BuilderMemoryRecord> list = data.memories.computeIfAbsent(builderId, ignored -> new ArrayList<>());
                if (list.size() < MAX_MEMORIES_PER_BUILDER && data.totalMemoryRecords < MAX_TOTAL_MEMORIES) {
                    list.add(memory);
                    data.totalMemoryRecords++;
                }
            } catch (RuntimeException ignored) {
                // Ignore malformed memory entries.
            }
        }

        ListTag relationshipTags = tag.getList(RELATIONSHIPS_KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(relationshipTags.size(), MAX_RELATIONSHIPS); i++) {
            CompoundTag entry = relationshipTags.getCompound(i);
            try {
                RelationshipRecord relationship = new RelationshipRecord(
                        entry.getUUID("first"), entry.getUUID("second"),
                        entry.getInt("affinity"), entry.getInt("trust"),
                        bounded(entry.getString("type"), 48, "known"),
                        Math.max(0L, entry.getLong("lastInteraction"))
                );
                data.relationships.put(relationship.key(), relationship);
            } catch (RuntimeException ignored) {
                // Ignore malformed relationship edges.
            }
        }

        ListTag journalTags = tag.getList(JOURNAL_KEY, Tag.TAG_COMPOUND);
        int journalStart = Math.max(0, journalTags.size() - MAX_JOURNAL_ENTRIES);
        for (int i = journalStart; i < journalTags.size(); i++) {
            CompoundTag entry = journalTags.getCompound(i);
            try {
                data.journal.add(new AdventureJournalEntry(
                        entry.getUUID("id"),
                        bounded(entry.getString("category"), 48, ""),
                        bounded(entry.getString("eventKey"), 96, ""),
                        bounded(entry.getString("summary"), 512, ""),
                        bounded(entry.getString("dimension"), 128, ""),
                        Math.max(0L, entry.getLong("tick"))
                ));
            } catch (RuntimeException ignored) {
                // Ignore malformed journal entries.
            }
        }

        ListTag discoveryTags = tag.getList(DISCOVERIES_KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(discoveryTags.size(), MAX_DISCOVERIES); i++) {
            CompoundTag entry = discoveryTags.getCompound(i);
            try {
                DiscoveryRecord discovery = new DiscoveryRecord(
                        entry.getUUID("id"),
                        bounded(entry.getString("key"), 96, ""),
                        bounded(entry.getString("dimension"), 128, ""),
                        entry.getInt("x"), entry.getInt("y"), entry.getInt("z"),
                        Math.max(0L, entry.getLong("tick")), entry.getBoolean("completed")
                );
                data.discoveries.put(discovery.discoveryId(), discovery);
            } catch (RuntimeException ignored) {
                // Ignore malformed discovery entries.
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("schemaVersion", SCHEMA_VERSION);
        tag.putLong("worldTicksObserved", worldTicksObserved);
        tag.putLong("adventureEventsRecorded", adventureEventsRecorded);

        ListTag deaths = new ListTag();
        for (Map.Entry<UUID, DeathSnapshot> entry : deathSnapshots.entrySet()) {
            CompoundTag snapshotTag = new CompoundTag();
            snapshotTag.putUUID("player", entry.getKey());
            snapshotTag.putString("dimension", entry.getValue().dimension().location().toString());
            snapshotTag.putDouble("x", entry.getValue().position().x);
            snapshotTag.putDouble("y", entry.getValue().position().y);
            snapshotTag.putDouble("z", entry.getValue().position().z);
            snapshotTag.putFloat("yaw", entry.getValue().yaw());
            snapshotTag.putFloat("pitch", entry.getValue().pitch());
            deaths.add(snapshotTag);
        }
        tag.put(DEATHS_KEY, deaths);

        ListTag builderTags = new ListTag();
        for (BuilderProfileRecord profile : builders.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", profile.builderId());
            entry.putString("label", profile.profileLabel());
            entry.putString("dimension", profile.dimension());
            entry.putDouble("x", profile.x());
            entry.putDouble("y", profile.y());
            entry.putDouble("z", profile.z());
            entry.putLong("firstSeen", profile.firstSeenTick());
            entry.putLong("lastUpdated", profile.lastUpdatedTick());
            entry.putBoolean("alive", profile.alive());
            builderTags.add(entry);
        }
        tag.put(BUILDERS_KEY, builderTags);

        ListTag memoryTags = new ListTag();
        for (List<BuilderMemoryRecord> list : memories.values()) {
            for (BuilderMemoryRecord memory : list) {
                CompoundTag entry = new CompoundTag();
                entry.putUUID("id", memory.memoryId());
                entry.putUUID("builder", memory.builderId());
                entry.putString("category", memory.category());
                entry.putString("summary", memory.summary());
                entry.putLong("tick", memory.createdAtTick());
                entry.putInt("significance", memory.significance());
                memoryTags.add(entry);
            }
        }
        tag.put(MEMORIES_KEY, memoryTags);

        ListTag relationshipTags = new ListTag();
        for (RelationshipRecord relationship : relationships.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("first", relationship.firstParticipantId());
            entry.putUUID("second", relationship.secondParticipantId());
            entry.putInt("affinity", relationship.affinity());
            entry.putInt("trust", relationship.trust());
            entry.putString("type", relationship.relationshipType());
            entry.putLong("lastInteraction", relationship.lastInteractionTick());
            relationshipTags.add(entry);
        }
        tag.put(RELATIONSHIPS_KEY, relationshipTags);

        ListTag journalTags = new ListTag();
        int journalStart = Math.max(0, journal.size() - MAX_JOURNAL_ENTRIES);
        for (int i = journalStart; i < journal.size(); i++) {
            AdventureJournalEntry journalEntry = journal.get(i);
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", journalEntry.entryId());
            entry.putString("category", journalEntry.category());
            entry.putString("eventKey", journalEntry.eventKey());
            entry.putString("summary", journalEntry.summary());
            entry.putString("dimension", journalEntry.dimension());
            entry.putLong("tick", journalEntry.gameTick());
            journalTags.add(entry);
        }
        tag.put(JOURNAL_KEY, journalTags);

        ListTag discoveryTags = new ListTag();
        for (DiscoveryRecord discovery : discoveries.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", discovery.discoveryId());
            entry.putString("key", discovery.discoveryKey());
            entry.putString("dimension", discovery.dimension());
            entry.putInt("x", discovery.x());
            entry.putInt("y", discovery.y());
            entry.putInt("z", discovery.z());
            entry.putLong("tick", discovery.discoveredAtTick());
            entry.putBoolean("completed", discovery.completed());
            discoveryTags.add(entry);
        }
        tag.put(DISCOVERIES_KEY, discoveryTags);
        return tag;
    }

    public void storeDeath(UUID playerId, DeathSnapshot snapshot) {
        deathSnapshots.put(playerId, snapshot);
        setDirty();
    }

    public Optional<DeathSnapshot> peekDeath(UUID playerId) {
        return Optional.ofNullable(deathSnapshots.get(playerId));
    }

    public Optional<DeathSnapshot> consumeDeath(UUID playerId) {
        DeathSnapshot snapshot = deathSnapshots.remove(playerId);
        if (snapshot != null) setDirty();
        return Optional.ofNullable(snapshot);
    }

    public int pendingDeathSnapshots() { return deathSnapshots.size(); }
    public long worldTicksObserved() { return worldTicksObserved; }
    public long adventureEventsRecorded() { return adventureEventsRecorded; }
    public int builderCount() { return builders.size(); }
    public long livingBuilderCount() { return builders.values().stream().filter(BuilderProfileRecord::alive).count(); }
    public int relationshipCount() { return relationships.size(); }
    public int discoveryCount() { return discoveries.size(); }
    public int journalEntryCount() { return journal.size(); }

    public void upsertBuilder(BuilderProfileRecord profile) {
        if (!builders.containsKey(profile.builderId()) && builders.size() >= MAX_BUILDERS) return;
        builders.put(profile.builderId(), profile);
        setDirty();
    }

    public void markBuilderDead(UUID builderId, long gameTick) {
        BuilderProfileRecord current = builders.get(builderId);
        if (current != null && current.alive()) {
            builders.put(builderId, current.withAlive(false, gameTick));
            setDirty();
        }
    }

    public Optional<BuilderProfileRecord> builder(UUID builderId) {
        return Optional.ofNullable(builders.get(builderId));
    }

    public List<BuilderProfileRecord> builderSnapshot() {
        return List.copyOf(builders.values());
    }

    public void addMemory(BuilderMemoryRecord memory) {
        List<BuilderMemoryRecord> list = memories.computeIfAbsent(memory.builderId(), ignored -> new ArrayList<>());
        String incomingKey = memory.category() + "|" + normalizeMemory(memory.summary());
        for (int index = list.size() - 1; index >= 0; index--) {
            BuilderMemoryRecord existing = list.get(index);
            String existingKey = existing.category() + "|" + normalizeMemory(existing.summary());
            if (incomingKey.equals(existingKey)) {
                // Reinforce an existing recollection rather than filling the bounded store
                // with repeated copies of the same event.
                list.set(index, new BuilderMemoryRecord(existing.memoryId(), existing.builderId(),
                        existing.category(), existing.summary(),
                        Math.max(existing.createdAtTick(), memory.createdAtTick()),
                        Math.min(100, Math.max(existing.significance(), memory.significance()) + 2)));
                setDirty();
                return;
            }
            if (isConsolidatableCategory(memory.category())
                    && existing.category().equals(memory.category())
                    && memorySimilarity(existing.summary(), memory.summary()) >= 0.82D) {
                // Reaffirmed interests/boundaries become durable without merging promises,
                // betrayals, family events or unrelated recollections.
                String summary = existing.summary().length() > 430
                        ? existing.summary() : existing.summary() + " [reaffirmed]";
                list.set(index, new BuilderMemoryRecord(existing.memoryId(), existing.builderId(),
                        existing.category(), summary,
                        Math.max(existing.createdAtTick(), memory.createdAtTick()),
                        Math.min(100, Math.max(existing.significance(), memory.significance()) + 4)));
                setDirty();
                return;
            }
        }
        if (list.size() >= MAX_MEMORIES_PER_BUILDER) {
            int evictionIndex = com.ancientbuilders.dialogue.MemoryRetentionPolicy.evictionIndex(
                    list, memory.category(), memory.significance());
            if (evictionIndex < 0) return;
            list.remove(evictionIndex);
            totalMemoryRecords = Math.max(0, totalMemoryRecords - 1);
        }
        if (totalMemoryRecords >= MAX_TOTAL_MEMORIES) {
            com.ancientbuilders.dialogue.MemoryRetentionPolicy.EvictionCandidate candidate =
                    com.ancientbuilders.dialogue.MemoryRetentionPolicy.globalEvictionCandidate(
                            memories, memory.category(), memory.significance());
            if (candidate == null) {
                if (list.isEmpty()) memories.remove(memory.builderId());
                return;
            }
            List<BuilderMemoryRecord> victimRecords = memories.get(candidate.builderId());
            if (victimRecords != null && candidate.index() < victimRecords.size()) {
                victimRecords.remove(candidate.index());
                totalMemoryRecords = Math.max(0, totalMemoryRecords - 1);
                if (victimRecords.isEmpty() && !candidate.builderId().equals(memory.builderId())) {
                    memories.remove(candidate.builderId());
                }
            }
        }
        list.add(memory);
        totalMemoryRecords++;
        setDirty();
    }


    private static boolean isConsolidatableCategory(String category) {
        return category != null && java.util.Set.of("player_preference", "player_interest",
                "player_boundary", "player_correction").contains(category);
    }

    private static double memorySimilarity(String left, String right) {
        java.util.Set<String> a = new java.util.HashSet<>(memoryTerms(left));
        java.util.Set<String> b = new java.util.HashSet<>(memoryTerms(right));
        if (a.isEmpty() || b.isEmpty()) return 0.0D;
        java.util.Set<String> intersection = new java.util.HashSet<>(a);
        intersection.retainAll(b);
        java.util.Set<String> union = new java.util.HashSet<>(a);
        union.addAll(b);
        return intersection.size() / (double) union.size();
    }

    public List<BuilderMemoryRecord> memoriesFor(UUID builderId) {
        return List.copyOf(memories.getOrDefault(builderId, List.of()));
    }

    /**
     * Selects a compact dialogue memory set without forgetting older, important events.
     * Recent records score well, while high-significance records remain retrievable for longer.
     */
    public List<BuilderMemoryRecord> memoriesForDialogue(UUID builderId, long currentTick, int limit) {
        return memoriesForDialogue(builderId, currentTick, limit, "");
    }

    /** Selects a diverse bounded memory snapshot for the next dialogue turn. */
    public List<BuilderMemoryRecord> memoriesForDialogue(UUID builderId, long currentTick,
                                                           int limit, String currentMessage) {
        return com.ancientbuilders.dialogue.DialogueMemorySelector.select(
                memories.getOrDefault(builderId, List.of()), currentTick, limit, currentMessage);
    }

    private static List<String> memoryTerms(String message) {
        if (message == null || message.isBlank()) return List.of();
        return java.util.Arrays.stream(message.toLowerCase(java.util.Locale.ROOT)
                        .replaceAll("[^a-z0-9 ]", " ").split("\\s+"))
                .filter(term -> term.length() >= 4)
                .filter(term -> !java.util.Set.of("that", "this", "with", "from", "have", "what",
                        "when", "where", "would", "could", "should", "your", "about", "there",
                        "them", "then", "they", "were", "been", "will", "just").contains(term))
                .distinct().limit(12).toList();
    }

    private static String normalizeMemory(String value) {
        return value == null ? "" : value.toLowerCase(java.util.Locale.ROOT)
                .replaceAll("\\s+", " ").strip();
    }

    public boolean hasRecentMemory(UUID builderId, String category, String summary,
                                   long currentTick, long cooldownTicks) {
        List<BuilderMemoryRecord> records = memories.getOrDefault(builderId, List.of());
        for (int i = records.size() - 1; i >= 0; i--) {
            BuilderMemoryRecord memory = records.get(i);
            if (memory.category().equals(category) && memory.summary().equals(summary)) {
                return currentTick - memory.createdAtTick() < cooldownTicks;
            }
        }
        return false;
    }

    public void putRelationship(RelationshipRecord relationship) {
        if (!relationships.containsKey(relationship.key()) && relationships.size() >= MAX_RELATIONSHIPS) return;
        relationships.put(relationship.key(), relationship);
        setDirty();
    }

    public List<RelationshipRecord> relationshipsFor(UUID participantId) {
        return relationships.values().stream()
                .filter(record -> record.firstParticipantId().equals(participantId)
                        || record.secondParticipantId().equals(participantId))
                .sorted(java.util.Comparator.comparingLong(RelationshipRecord::lastInteractionTick).reversed())
                .toList();
    }

    public Optional<RelationshipRecord> relationship(UUID firstParticipant, UUID secondParticipant) {
        String key = new RelationshipRecord(firstParticipant, secondParticipant, 0, 0,
                "known", 0L).key();
        return Optional.ofNullable(relationships.get(key));
    }

    public void adjustRelationship(UUID firstParticipant, UUID secondParticipant,
                                   int affinityDelta, int trustDelta, String relationshipType,
                                   long gameTick) {
        RelationshipRecord previous = relationship(firstParticipant, secondParticipant).orElse(
                new RelationshipRecord(firstParticipant, secondParticipant, 0, 0, "known", gameTick));
        putRelationship(new RelationshipRecord(firstParticipant, secondParticipant,
                previous.affinity() + affinityDelta, previous.trust() + trustDelta,
                relationshipType == null || relationshipType.isBlank()
                        ? previous.relationshipType() : relationshipType,
                gameTick));
    }

    public void appendJournalEntry(AdventureJournalEntry entry) {
        if (journal.size() >= MAX_JOURNAL_ENTRIES) journal.remove(0);
        journal.add(entry);
        adventureEventsRecorded++;
        setDirty();
    }

    public List<AdventureJournalEntry> recentJournalEntries(int limit) {
        int boundedLimit = clamp(limit, 0, 100);
        int start = Math.max(0, journal.size() - boundedLimit);
        return List.copyOf(journal.subList(start, journal.size()));
    }

    public List<AdventureJournalEntry> journalSnapshot() {
        return List.copyOf(journal);
    }

    public List<DiscoveryRecord> discoverySnapshot() {
        return List.copyOf(discoveries.values());
    }

    /** Merges user-owned adventure history from an archive without replacing current-world records. */
    public int mergeAdventureHistory(List<AdventureJournalEntry> importedJournal,
                                     List<DiscoveryRecord> importedDiscoveries) {
        int merged = 0;
        int journalMerged = 0;
        if (importedDiscoveries != null) {
            java.util.Map<String, DiscoveryRecord> existingByLocation = new java.util.HashMap<>();
            for (DiscoveryRecord current : discoveries.values()) {
                existingByLocation.put(discoveryLocationKey(current), current);
            }
            for (DiscoveryRecord incoming : importedDiscoveries) {
                if (incoming == null) continue;
                String locationKey = discoveryLocationKey(incoming);
                DiscoveryRecord existing = existingByLocation.get(locationKey);
                if (existing != null) {
                    if (incoming.completed() && !existing.completed()) {
                        DiscoveryRecord completed = new DiscoveryRecord(existing.discoveryId(),
                                existing.discoveryKey(), existing.dimension(), existing.x(), existing.y(),
                                existing.z(), existing.discoveredAtTick(), true);
                        discoveries.put(existing.discoveryId(), completed);
                        existingByLocation.put(locationKey, completed);
                        merged++;
                    }
                    continue;
                }
                if (discoveries.containsKey(incoming.discoveryId())) continue;
                if (discoveries.size() >= MAX_DISCOVERIES) break;
                discoveries.put(incoming.discoveryId(), incoming);
                existingByLocation.put(locationKey, incoming);
                merged++;
            }
        }
        if (importedJournal != null) {
            java.util.Set<UUID> existingIds = new java.util.HashSet<>();
            for (AdventureJournalEntry item : journal) existingIds.add(item.entryId());
            for (AdventureJournalEntry incoming : importedJournal) {
                if (incoming == null || existingIds.contains(incoming.entryId())) continue;
                if (journal.size() >= MAX_JOURNAL_ENTRIES) journal.remove(0);
                journal.add(incoming);
                existingIds.add(incoming.entryId());
                merged++;
                journalMerged++;
            }
        }
        if (merged > 0) {
            adventureEventsRecorded += journalMerged;
            setDirty();
        }
        return merged;
    }

    private static String discoveryLocationKey(DiscoveryRecord record) {
        return record.discoveryKey() + "|" + record.dimension() + "|" + record.x() + "|"
                + record.y() + "|" + record.z();
    }

    public boolean hasDiscovery(String key, String dimension, int x, int y, int z) {
        return discoveries.values().stream().anyMatch(discovery ->
                discovery.discoveryKey().equals(key) && discovery.dimension().equals(dimension)
                        && discovery.x() == x && discovery.y() == y && discovery.z() == z);
    }

    public void addDiscovery(DiscoveryRecord discovery) {
        if (!discoveries.containsKey(discovery.discoveryId()) && discoveries.size() >= MAX_DISCOVERIES) return;
        discoveries.put(discovery.discoveryId(), discovery);
        setDirty();
    }

    public void markDiscoveryCompleted(UUID discoveryId) {
        DiscoveryRecord current = discoveries.get(discoveryId);
        if (current != null && !current.completed()) {
            discoveries.put(discoveryId, new DiscoveryRecord(current.discoveryId(), current.discoveryKey(),
                    current.dimension(), current.x(), current.y(), current.z(), current.discoveredAtTick(), true));
            setDirty();
        }
    }

    public void recordAdventureEvent() {
        adventureEventsRecorded++;
        setDirty();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String bounded(String value, int limit, String fallback) {
        if (value == null || value.isBlank()) return fallback;
        String cleaned = value.strip();
        return cleaned.substring(0, Math.min(limit, cleaned.length()));
    }
}
