package com.ancientbuilders.civilization;

import java.util.Comparator;
import java.util.List;
import java.util.OptionalLong;

/** Pure endpoint-priority policy for physical cargo delivery selection. */
public final class PhysicalCargoDestinationPolicy {
    private PhysicalCargoDestinationPolicy() {}

    public record Candidate(long positionKey, boolean loaded, boolean acceptsManifest, boolean locked) {}

    /**
     * Prefers a loaded endpoint that can accept the whole manifest, then an unloaded endpoint,
     * then a loaded endpoint that may gain capacity before arrival. Locked endpoints are never
     * selected. Position-key ordering makes the result deterministic across saves and servers.
     */
    public static OptionalLong select(List<Candidate> candidates) {
        if (candidates == null || candidates.isEmpty()) return OptionalLong.empty();
        return candidates.stream()
                .filter(candidate -> candidate != null && !candidate.locked())
                .sorted(Comparator
                        .comparingInt(PhysicalCargoDestinationPolicy::priority)
                        .thenComparingLong(Candidate::positionKey))
                .mapToLong(Candidate::positionKey)
                .findFirst();
    }

    private static int priority(Candidate candidate) {
        if (candidate.loaded() && candidate.acceptsManifest()) return 0;
        if (!candidate.loaded()) return 1;
        return 2;
    }
}
