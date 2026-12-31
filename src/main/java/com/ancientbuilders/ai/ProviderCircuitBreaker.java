package com.ancientbuilders.ai;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Small, testable provider health gate. A failed provider is skipped for a bounded
 * exponential cooldown; one successful response clears its failure history.
 */
public final class ProviderCircuitBreaker {
    private static final long BASE_COOLDOWN_SECONDS = 15L;
    private static final long MAX_COOLDOWN_SECONDS = 180L;
    private static final int MAX_RECORDED_FAILURES = 16;
    private final Map<String, State> states = new HashMap<>();

    public synchronized boolean isCoolingDown(String provider, long nowNanos) {
        State state = states.get(key(provider));
        return state != null && nowNanos < state.cooldownUntilNanos();
    }

    /** Records a failure and returns the absolute cooldown expiry in monotonic nanoseconds. */
    public synchronized long recordFailure(String provider, long nowNanos) {
        String key = key(provider);
        State previous = states.get(key);
        int failures = Math.min(MAX_RECORDED_FAILURES,
                previous == null ? 1 : previous.consecutiveFailures() + 1);
        int shift = Math.min(4, failures - 1);
        long cooldownSeconds = Math.min(MAX_COOLDOWN_SECONDS, BASE_COOLDOWN_SECONDS << shift);
        long duration = Duration.ofSeconds(cooldownSeconds).toNanos();
        long expiresAt = nowNanos > Long.MAX_VALUE - duration ? Long.MAX_VALUE : nowNanos + duration;
        states.put(key, new State(failures, expiresAt));
        return expiresAt;
    }

    public synchronized void recordSuccess(String provider) {
        states.remove(key(provider));
    }

    public synchronized int consecutiveFailures(String provider) {
        State state = states.get(key(provider));
        return state == null ? 0 : state.consecutiveFailures();
    }

    private static String key(String provider) {
        if (provider == null || provider.isBlank()) throw new IllegalArgumentException("provider is required");
        return provider.strip().toLowerCase(java.util.Locale.ROOT);
    }

    private record State(int consecutiveFailures, long cooldownUntilNanos) { }
}
