package com.ancientbuilders.civilization;

import java.util.ArrayList;
import java.util.List;

/** Pure, deterministic extraction planner for a bounded physical cargo manifest. */
public final class PhysicalCargoManifestPlanner {
    private PhysicalCargoManifestPlanner() {}

    public record SlotWithdrawal(int slot, int count) {
        public SlotWithdrawal {
            if (slot < 0 || count < 1) throw new IllegalArgumentException("Invalid cargo slot withdrawal");
        }
    }

    public record Plan(List<SlotWithdrawal> withdrawals, int total) {
        public Plan {
            withdrawals = List.copyOf(withdrawals == null ? List.of() : withdrawals);
            total = Math.max(0, total);
        }
    }

    /**
     * Selects enough matching-item counts from slots in stable slot order. The returned plan is
     * all-or-nothing: insufficient stock or a manifest larger than the container returns null.
     */
    public static Plan plan(int[] matchingCounts, int requested, int maxManifestSlots) {
        if (matchingCounts == null || requested < 1 || requested > 64 || maxManifestSlots < 1) return null;
        List<SlotWithdrawal> withdrawals = new ArrayList<>();
        int remaining = requested;
        for (int slot = 0; slot < matchingCounts.length && remaining > 0; slot++) {
            int available = Math.max(0, matchingCounts[slot]);
            int take = Math.min(remaining, available);
            if (take <= 0) continue;
            withdrawals.add(new SlotWithdrawal(slot, take));
            remaining -= take;
            if (withdrawals.size() > maxManifestSlots) return null;
        }
        return remaining == 0 ? new Plan(withdrawals, requested) : null;
    }
}
