package com.ancientbuilders.dialogue;

import com.ancientbuilders.data.model.BuilderMemoryRecord;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Importance-, recency- and topic-aware memory selection with category diversity. */
public final class DialogueMemorySelector {
    private static final Set<String> CRITICAL = Set.of(
            "promise", "betrayal", "family_event", "major_help", "major_loss",
            "identity_revealed", "player_boundary", "player_correction", "warning_given",
            "quest_choice", "relationship_change");
    private static final Set<String> STOP_WORDS = Set.of(
            "that", "this", "with", "from", "have", "what", "when", "where", "would",
            "could", "should", "your", "about", "there", "them", "then", "they", "were",
            "been", "will", "just", "into", "like", "some", "than", "very");

    private DialogueMemorySelector() { }

    public static List<BuilderMemoryRecord> select(List<BuilderMemoryRecord> source,
                                                    long currentTick, int limit, String currentMessage) {
        int maximum = Math.max(0, Math.min(12, limit));
        if (maximum == 0 || source == null || source.isEmpty()) return List.of();
        List<String> queryTerms = terms(currentMessage);
        List<BuilderMemoryRecord> ranked = source.stream()
                .filter(memory -> memory != null && memory.summary() != null && !memory.summary().isBlank())
                .sorted(Comparator.comparingInt((BuilderMemoryRecord memory) -> score(memory, currentTick, queryTerms))
                        .reversed().thenComparing(BuilderMemoryRecord::createdAtTick, Comparator.reverseOrder())
                        .thenComparing(memory -> memory.memoryId().toString()))
                .toList();
        if (ranked.isEmpty()) return List.of();

        List<BuilderMemoryRecord> selected = new ArrayList<>(maximum);
        Set<String> selectedIds = new HashSet<>();
        Map<String, Integer> categoryCounts = new HashMap<>();

        // First reserve one slot for each distinct critical category, ordered by current relevance.
        for (BuilderMemoryRecord memory : ranked) {
            if (selected.size() >= maximum) break;
            String category = normalizeCategory(memory.category());
            if (!CRITICAL.contains(category) || categoryCounts.containsKey(category)) continue;
            selected.add(memory);
            selectedIds.add(memory.memoryId().toString());
            categoryCounts.put(category, 1);
        }

        // Fill with a maximum of two entries per ordinary category so a noisy topic cannot crowd out durable facts.
        for (BuilderMemoryRecord memory : ranked) {
            if (selected.size() >= maximum) break;
            String id = memory.memoryId().toString();
            if (selectedIds.contains(id)) continue;
            String category = normalizeCategory(memory.category());
            int cap = CRITICAL.contains(category) ? 3 : 2;
            if (categoryCounts.getOrDefault(category, 0) >= cap) continue;
            selected.add(memory);
            selectedIds.add(id);
            categoryCounts.merge(category, 1, Integer::sum);
        }

        // A very small store may contain only one category; never return fewer records just because it is repetitive.
        if (selected.size() < maximum) {
            for (BuilderMemoryRecord memory : ranked) {
                if (selected.size() >= maximum) break;
                if (selectedIds.add(memory.memoryId().toString())) selected.add(memory);
            }
        }
        selected.sort(Comparator.comparingLong(BuilderMemoryRecord::createdAtTick)
                .thenComparing(memory -> memory.memoryId().toString()));
        return List.copyOf(selected);
    }

    private static int score(BuilderMemoryRecord memory, long currentTick, List<String> queryTerms) {
        long age = Math.max(0L, currentTick - memory.createdAtTick());
        int recency = (int) Math.max(0L, 60L - Math.min(60L, age / 2_400L));
        String haystack = (memory.category() + " " + memory.summary()).toLowerCase(Locale.ROOT);
        int relevance = 0;
        for (String term : queryTerms) if (haystack.contains(term)) relevance += 14;
        String category = normalizeCategory(memory.category());
        int durable = CRITICAL.contains(category) ? 34 : switch (category) {
            case "player_preference", "player_interest", "player_goal", "player_background" -> 20;
            default -> 0;
        };
        return memory.significance() * 2 + recency + relevance + durable;
    }

    private static String normalizeCategory(String category) {
        return category == null ? "general" : category.toLowerCase(Locale.ROOT).strip();
    }

    private static List<String> terms(String message) {
        if (message == null || message.isBlank()) return List.of();
        return java.util.Arrays.stream(message.toLowerCase(Locale.ROOT)
                        .replaceAll("[^a-z0-9 ]", " ").split("\\s+"))
                .filter(term -> term.length() >= 4 && !STOP_WORDS.contains(term))
                .distinct().limit(12).toList();
    }
}
