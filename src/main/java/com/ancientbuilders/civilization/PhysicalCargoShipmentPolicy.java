package com.ancientbuilders.civilization;

/** Pure recovery and endpoint-lock rules shared by physical cargo runtime and regression tests. */
public final class PhysicalCargoShipmentPolicy {
    private PhysicalCargoShipmentPolicy() {}

    public enum SourceDebitState { UNCHANGED, DEBITED, WAITING, REVIEW_REQUIRED }

    public static SourceDebitState classifySourceDebit(boolean endpointAvailable, String current,
                                                        String before, String after) {
        if (!endpointAvailable) return SourceDebitState.WAITING;
        if (current == null || current.isBlank() || before == null || before.isBlank()
                || after == null || after.isBlank()) return SourceDebitState.REVIEW_REQUIRED;
        if (current.equals(before)) return SourceDebitState.UNCHANGED;
        if (current.equals(after)) return SourceDebitState.DEBITED;
        return SourceDebitState.REVIEW_REQUIRED;
    }

    /** A live cart must retain the exact serialized manifest until a delivery journal exists. */
    public static boolean manifestMatches(String expectedFingerprint, String observedFingerprint) {
        return expectedFingerprint != null && !expectedFingerprint.isBlank()
                && observedFingerprint != null && !observedFingerprint.isBlank()
                && expectedFingerprint.equals(observedFingerprint);
    }

    /** An unresolved PREPARED/reviewed source debit must not be changed by another shipment. */
    public static boolean locksSource(boolean sourceDebitVerified, String status) {
        if (sourceDebitVerified) return false;
        return !isTerminal(status);
    }

    /** A destination with an ambiguous delivery handoff is frozen for other cargo shipments. */
    public static boolean locksDestination(String status) {
        return "DELIVERY_REVIEW_REQUIRED".equals(status)
                || "DESTINATION_REVIEW_REQUIRED".equals(status);
    }

    /** A PREPARED delivery journal must be resolved before another cart mutates that barrel. */
    public static boolean locksDestinationJournal(String status) {
        return "PREPARED".equals(status) || "REVIEW_REQUIRED".equals(status);
    }

    public static boolean isTerminal(String status) {
        return "DELIVERED".equals(status) || "ABORTED_UNCHANGED".equals(status);
    }
}
