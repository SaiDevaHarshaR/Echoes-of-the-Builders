package com.ancientbuilders.data.model;

import java.util.UUID;

/** Timestamped, world-scoped event record with bounded text. */
public record AdventureJournalEntry(UUID entryId, String category, String eventKey,
                                    String summary, String dimension, long gameTick) {
    public static AdventureJournalEntry create(String category, String eventKey, String summary,
                                               String dimension, long gameTick) {
        return new AdventureJournalEntry(UUID.randomUUID(), clip(category, 48), clip(eventKey, 96),
                clip(summary, 512), clip(dimension, 128), gameTick);
    }

    private static String clip(String value, int limit) {
        if (value == null || value.isBlank()) return "";
        String cleaned = value.strip();
        return cleaned.substring(0, Math.min(limit, cleaned.length()));
    }
}
