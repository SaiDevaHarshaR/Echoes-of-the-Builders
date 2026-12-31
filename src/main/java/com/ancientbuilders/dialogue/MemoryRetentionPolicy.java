package com.ancientbuilders.dialogue;

import com.ancientbuilders.data.model.BuilderMemoryRecord;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Locale;
import java.util.Set;

/** Chooses a safe per-Builder memory eviction candidate without silently discarding durable events. */
public final class MemoryRetentionPolicy {
    private static final Set<String> PROTECTED = Set.of(
            "promise", "betrayal", "family_event", "major_help", "major_loss",
            "identity_revealed", "player_boundary", "player_correction", "warning_given",
            "quest_choice", "relationship_change");
    private static final Set<String> LONG_TERM = Set.of(
            "player_preference", "player_interest", "player_goal", "player_background");

    private MemoryRetentionPolicy() { }

    /**
     * Returns the index of the lowest-value existing memory to replace, or -1 when the
     * incoming record should be rejected. Lower significance and older records lose ties.
     */
    public static int evictionIndex(List<BuilderMemoryRecord> memories,
                                    String incomingCategory, int incomingSignificance) {
        if (memories == null || memories.isEmpty()) return -1;
        int incomingPriority = priority(incomingCategory, incomingSignificance);
        int candidateIndex = -1;
        int candidatePriority = Integer.MAX_VALUE;
        long candidateTick = Long.MAX_VALUE;
        for (int i = 0; i < memories.size(); i++) {
            BuilderMemoryRecord existing = memories.get(i);
            if (existing == null) continue;
            int existingPriority = priority(existing.category(), existing.significance());
            if (existingPriority > incomingPriority) continue;
            if (existingPriority < candidatePriority
                    || (existingPriority == candidatePriority && existing.createdAtTick() < candidateTick)) {
                candidateIndex = i;
                candidatePriority = existingPriority;
                candidateTick = existing.createdAtTick();
            }
        }
        return candidateIndex;
    }

    /** Finds a global candidate only when the incoming record is at least as valuable. */
    public static EvictionCandidate globalEvictionCandidate(Map<UUID, List<BuilderMemoryRecord>> stores,
                                                              String incomingCategory, int incomingSignificance) {
        if (stores == null || stores.isEmpty()) return null;
        int incomingPriority = priority(incomingCategory, incomingSignificance);
        EvictionCandidate candidate = null;
        for (Map.Entry<UUID, List<BuilderMemoryRecord>> entry : stores.entrySet()) {
            List<BuilderMemoryRecord> records = entry.getValue();
            if (records == null) continue;
            for (int i = 0; i < records.size(); i++) {
                BuilderMemoryRecord memory = records.get(i);
                if (memory == null) continue;
                int value = priority(memory.category(), memory.significance());
                if (value > incomingPriority) continue;
                boolean older = candidate != null && memory.createdAtTick() < candidate.createdAtTick();
                boolean stableTieBreak = candidate != null && memory.createdAtTick() == candidate.createdAtTick()
                        && entry.getKey().toString().compareTo(candidate.builderId().toString()) < 0;
                if (candidate == null || value < candidate.priority()
                        || (value == candidate.priority() && (older || stableTieBreak))) {
                    candidate = new EvictionCandidate(entry.getKey(), i, value, memory.createdAtTick());
                }
            }
        }
        return candidate;
    }

    public record EvictionCandidate(UUID builderId, int index, int priority, long createdAtTick) { }

    public static boolean isProtected(String category) {
        return category != null && PROTECTED.contains(category.toLowerCase(Locale.ROOT).strip());
    }

    private static int priority(String category, int significance) {
        String normalized = category == null ? "general" : category.toLowerCase(Locale.ROOT).strip();
        int categoryWeight = PROTECTED.contains(normalized) ? 1_000
                : LONG_TERM.contains(normalized) ? 350 : 0;
        return categoryWeight + Math.max(0, Math.min(100, significance)) * 2;
    }
}
