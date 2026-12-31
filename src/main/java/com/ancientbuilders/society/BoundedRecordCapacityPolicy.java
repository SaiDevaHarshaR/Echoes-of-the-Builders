package com.ancientbuilders.society;

/** Pure capacity rule for bounded SavedData maps. Existing keys remain writable at the limit. */
public final class BoundedRecordCapacityPolicy {
    private BoundedRecordCapacityPolicy() {}

    public static boolean canWrite(int currentRecords, int maximumRecords, boolean keyAlreadyExists) {
        if (currentRecords < 0 || maximumRecords < 1 || currentRecords > maximumRecords) return false;
        return keyAlreadyExists || currentRecords < maximumRecords;
    }

    public static boolean canFitNewRecords(int currentRecords, int maximumRecords, int requiredNewRecords) {
        if (currentRecords < 0 || maximumRecords < 1 || requiredNewRecords < 0
                || currentRecords > maximumRecords) return false;
        return requiredNewRecords <= maximumRecords - currentRecords;
    }
}
