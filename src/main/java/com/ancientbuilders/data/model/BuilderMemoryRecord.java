package com.ancientbuilders.data.model;

import java.util.UUID;

/** Bounded individual memory. Content is plain text and is never executed. */
public record BuilderMemoryRecord(
        UUID memoryId,
        UUID builderId,
        String category,
        String summary,
        long createdAtTick,
        int significance
) {
    public static BuilderMemoryRecord create(UUID builderId, String category, String summary,
                                              long tick, int significance) {
        return new BuilderMemoryRecord(UUID.randomUUID(), builderId,
                clip(category, 48, "general"), clip(summary, 512, ""), tick,
                Math.max(0, Math.min(100, significance)));
    }

    private static String clip(String value, int limit, String fallback) {
        if (value == null || value.isBlank()) return fallback;
        String cleaned = value.strip();
        return cleaned.substring(0, Math.min(limit, cleaned.length()));
    }
}
