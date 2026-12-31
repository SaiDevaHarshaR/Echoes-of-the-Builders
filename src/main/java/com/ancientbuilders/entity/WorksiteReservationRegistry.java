package com.ancientbuilders.entity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.lang.ref.WeakReference;

/**
 * Runtime-only leases that keep loaded Builder work sites from attracting an entire crowd.
 * A lease is intentionally not saved: after a restart, residents reacquire sites from the
 * currently loaded world instead of trusting stale positions or unloaded chunks.
 * All calls are expected on the logical server thread; synchronization also protects tests
 * and any future asynchronous inspection from corrupting the small bounded registry.
 */
public final class WorksiteReservationRegistry {
    private static final int MAX_RESERVATIONS = 16_384;
    private static final long DEFAULT_LEASE_TICKS = 160L;
    private static final Map<Key, Lease> RESERVATIONS = new HashMap<>();
    private static WeakReference<Object> activeServerSession = new WeakReference<>(null);

    private WorksiteReservationRegistry() {}

    /**
     * Starts or confirms the runtime reservation session for a MinecraftServer instance.
     * Game time can restart from zero when a world is reopened in the same JVM, so comparing
     * timestamps alone would leave old leases alive. A new server identity clears that state.
     */
    public static synchronized void beginSession(Object serverIdentity) {
        if (serverIdentity == null) return;
        if (activeServerSession.get() != serverIdentity) {
            RESERVATIONS.clear();
            activeServerSession = new WeakReference<>(serverIdentity);
        }
    }

    public static synchronized boolean isAvailable(String dimension, long packedPosition,
                                                   UUID builder, long now) {
        if (!valid(dimension, builder)) return false;
        Key key = new Key(dimension, packedPosition);
        Lease lease = RESERVATIONS.get(key);
        if (lease == null) return true;
        if (lease.expiresAt() <= now) {
            RESERVATIONS.remove(key);
            return true;
        }
        return lease.owner().equals(builder);
    }

    public static synchronized boolean claim(String dimension, long packedPosition,
                                              UUID builder, long now) {
        return claim(dimension, packedPosition, builder, now, DEFAULT_LEASE_TICKS);
    }

    public static synchronized boolean claim(String dimension, long packedPosition,
                                              UUID builder, long now, long leaseTicks) {
        if (!valid(dimension, builder) || now < 0L) return false;
        long duration = Math.max(20L, Math.min(1_200L, leaseTicks));
        Key key = new Key(dimension, packedPosition);
        Lease existing = RESERVATIONS.get(key);
        if (existing != null && existing.expiresAt() > now && !existing.owner().equals(builder)) {
            return false;
        }
        if (existing == null || existing.expiresAt() <= now) {
            pruneExpired(now);
            if (RESERVATIONS.size() >= MAX_RESERVATIONS) return false;
        }
        RESERVATIONS.put(key, new Lease(builder, safeAdd(now, duration)));
        return true;
    }

    public static synchronized void release(String dimension, long packedPosition, UUID builder) {
        if (!valid(dimension, builder)) return;
        Key key = new Key(dimension, packedPosition);
        Lease lease = RESERVATIONS.get(key);
        if (lease != null && lease.owner().equals(builder)) RESERVATIONS.remove(key);
    }

    public static synchronized int releaseOwner(UUID builder) {
        if (builder == null) return 0;
        int before = RESERVATIONS.size();
        RESERVATIONS.entrySet().removeIf(entry -> entry.getValue().owner().equals(builder));
        return before - RESERVATIONS.size();
    }

    public static synchronized int activeCount(long now) {
        pruneExpired(now);
        return RESERVATIONS.size();
    }

    /** Test-only reset; never called by normal game logic. */
    static synchronized void clearForTests() {
        RESERVATIONS.clear();
        activeServerSession = new WeakReference<>(null);
    }

    private static void pruneExpired(long now) {
        Iterator<Map.Entry<Key, Lease>> iterator = RESERVATIONS.entrySet().iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getValue().expiresAt() <= now) iterator.remove();
        }
    }

    private static boolean valid(String dimension, UUID builder) {
        return dimension != null && !dimension.isBlank() && builder != null;
    }

    private static long safeAdd(long value, long amount) {
        return value > Long.MAX_VALUE - amount ? Long.MAX_VALUE : value + amount;
    }

    private record Key(String dimension, long packedPosition) {
        private Key {
            Objects.requireNonNull(dimension);
        }
    }

    private record Lease(UUID owner, long expiresAt) {}
}
