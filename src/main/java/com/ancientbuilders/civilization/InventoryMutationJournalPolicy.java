package com.ancientbuilders.civilization;

/** Pure recovery classifier for a mutation whose before/after slot snapshots are journalled. */
public final class InventoryMutationJournalPolicy {
    public enum Resolution {
        WAITING_FOR_CONTAINER,
        UNCHANGED,
        APPLIED,
        REVIEW_REQUIRED
    }

    private InventoryMutationJournalPolicy() {}

    public static Resolution classify(String current, String before, String after) {
        if (blank(current) || blank(before) || blank(after)) return Resolution.WAITING_FOR_CONTAINER;
        if (current.equals(before)) return Resolution.UNCHANGED;
        if (current.equals(after)) return Resolution.APPLIED;
        return Resolution.REVIEW_REQUIRED;
    }

    public static boolean blocksMutation(Resolution resolution) {
        return resolution == Resolution.WAITING_FOR_CONTAINER || resolution == Resolution.REVIEW_REQUIRED;
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
