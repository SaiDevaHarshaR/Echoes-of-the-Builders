package com.ancientbuilders.civilization;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pure, deterministic aggregation for physical settlement stockpile observations.
 * Snapshots are observations only: they never mutate the abstract faction reserve ledger.
 */
public final class StockpileSnapshotPlanner {
    public static final int RESOURCE_COUNT = 5;
    public static final int MAX_RESOURCE_ITEMS = 4_096;

    private StockpileSnapshotPlanner() {}

    public record StackSample(String itemId, int count, int resourceIndex) {
        public StackSample {
            itemId = itemId == null ? "" : itemId.strip();
            if (itemId.isBlank() || itemId.length() > 160 || count < 1 || count > 1_000_000
                    || resourceIndex < -1 || resourceIndex >= RESOURCE_COUNT) {
                throw new IllegalArgumentException("Invalid physical stockpile sample");
            }
        }
    }

    public record Snapshot(int food, int timber, int stone, int metal, int arcane,
                           int stackCount, int totalItems, String fingerprint) {
        public int resource(int index) {
            return switch (index) {
                case 0 -> food;
                case 1 -> timber;
                case 2 -> stone;
                case 3 -> metal;
                case 4 -> arcane;
                default -> 0;
            };
        }
    }

    /** Slot ordering does not affect the resulting fingerprint or aggregate resource counts. */
    public static Snapshot build(List<StackSample> samples) {
        List<StackSample> ordered = new ArrayList<>();
        if (samples != null) {
            for (StackSample sample : samples) if (sample != null) ordered.add(sample);
        }
        ordered.sort(Comparator.comparing(StackSample::itemId)
                .thenComparingInt(StackSample::resourceIndex)
                .thenComparingInt(StackSample::count));

        int[] totals = new int[RESOURCE_COUNT];
        int totalItems = 0;
        long hash = 0xcbf29ce484222325L;
        int stacks = 0;
        for (StackSample sample : ordered) {
            stacks = Math.min(100_000, stacks + 1);
            totalItems = (int) Math.min(1_000_000L, (long) totalItems + sample.count());
            if (sample.resourceIndex() >= 0) {
                int index = sample.resourceIndex();
                totals[index] = (int) Math.min(MAX_RESOURCE_ITEMS, (long) totals[index] + sample.count());
            }
            String canonical = sample.itemId() + "|" + sample.resourceIndex() + "|" + sample.count() + ";";
            for (byte value : canonical.getBytes(StandardCharsets.UTF_8)) {
                hash ^= value & 0xffL;
                hash *= 0x100000001b3L;
            }
        }
        String fingerprint = Long.toUnsignedString(hash, 16);
        return new Snapshot(totals[0], totals[1], totals[2], totals[3], totals[4],
                stacks, totalItems, fingerprint);
    }
}
