package com.ancientbuilders.data.model;

import java.util.UUID;

/** One tracked world discovery. */
public record DiscoveryRecord(UUID discoveryId, String discoveryKey, String dimension,
                              int x, int y, int z, long discoveredAtTick, boolean completed) {
    public static DiscoveryRecord create(String key, String dimension, int x, int y, int z, long tick) {
        return new DiscoveryRecord(UUID.randomUUID(), clip(key, 96), clip(dimension, 128),
                x, y, z, tick, false);
    }

    private static String clip(String value, int limit) {
        if (value == null || value.isBlank()) return "";
        String cleaned = value.strip();
        return cleaned.substring(0, Math.min(limit, cleaned.length()));
    }
}
