package com.ancientbuilders.data.model;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Persistent, spoiler-free identity and latest known location for one Builder. */
public record BuilderProfileRecord(
        UUID builderId,
        String profileLabel,
        String dimension,
        double x,
        double y,
        double z,
        long firstSeenTick,
        long lastUpdatedTick,
        boolean alive
) {
    public static BuilderProfileRecord at(UUID id, String label, ResourceKey<Level> dimension,
                                           Vec3 position, long gameTick) {
        return new BuilderProfileRecord(id, safe(label, 64), dimension.location().toString(),
                position.x, position.y, position.z, gameTick, gameTick, true);
    }

    public BuilderProfileRecord withLocation(ResourceKey<Level> dimension, Vec3 position, long gameTick) {
        return new BuilderProfileRecord(builderId, profileLabel, dimension.location().toString(),
                position.x, position.y, position.z, firstSeenTick, gameTick, alive);
    }

    public BuilderProfileRecord withAlive(boolean value, long gameTick) {
        return new BuilderProfileRecord(builderId, profileLabel, dimension, x, y, z,
                firstSeenTick, gameTick, value);
    }

    private static String safe(String value, int limit) {
        if (value == null || value.isBlank()) return "Ancient Builder";
        String trimmed = value.strip();
        return trimmed.substring(0, Math.min(limit, trimmed.length()));
    }
}
