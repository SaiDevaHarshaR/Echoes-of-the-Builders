package com.ancientbuilders.dialogue;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;

/** Thread-safe per-player dialogue rate and in-flight request gate. */
public final class DialogueRequestGate {
    private final ConcurrentMap<UUID, Long> lastAcceptedTick = new ConcurrentHashMap<>();
    private final java.util.Set<UUID> inFlight = ConcurrentHashMap.newKeySet();

    /** Rejected attempts do not move the accepted timestamp (no sliding-window lockout). */
    public boolean claim(UUID playerId, long tick, long cooldownTicks) {
        if (playerId == null) return false;
        long safeTick = Math.max(0L, tick);
        long cooldown = Math.max(0L, cooldownTicks);
        AtomicBoolean accepted = new AtomicBoolean(false);
        lastAcceptedTick.compute(playerId, (ignored, previous) -> {
            if (previous == null || safeTick - previous >= cooldown) {
                accepted.set(true);
                return safeTick;
            }
            return previous;
        });
        return accepted.get();
    }

    /** At most one pending provider request per player, even while a slow provider is responding. */
    public boolean begin(UUID playerId) {
        return playerId != null && inFlight.add(playerId);
    }

    public void finish(UUID playerId) {
        if (playerId != null) inFlight.remove(playerId);
    }

    public void clear(UUID playerId) {
        if (playerId == null) return;
        lastAcceptedTick.remove(playerId);
        inFlight.remove(playerId);
    }

    public boolean isInFlight(UUID playerId) {
        return playerId != null && inFlight.contains(playerId);
    }
}
