package com.ancientbuilders.civilization;

/**
 * Conservative recovery classifier for transfers whose player inventory and barrel are saved by
 * separate Minecraft subsystems. It never guesses which side should win when either endpoint is
 * in an unknown or mixed state.
 */
public final class StockpileTransactionJournalPolicy {
    public enum Resolution {
        WAITING_FOR_ENDPOINT,
        ABORTED_BOTH_UNCHANGED,
        COMMITTED_BOTH_APPLIED,
        REVIEW_REQUIRED
    }

    private StockpileTransactionJournalPolicy() {}

    public static Resolution classify(String playerNow, String stockpileNow,
                                      String playerBefore, String playerAfter,
                                      String stockpileBefore, String stockpileAfter) {
        if (blank(playerNow) || blank(stockpileNow)
                || blank(playerBefore) || blank(playerAfter)
                || blank(stockpileBefore) || blank(stockpileAfter)) {
            return Resolution.WAITING_FOR_ENDPOINT;
        }
        boolean playerBeforeMatch = playerNow.equals(playerBefore);
        boolean playerAfterMatch = playerNow.equals(playerAfter);
        boolean stockBeforeMatch = stockpileNow.equals(stockpileBefore);
        boolean stockAfterMatch = stockpileNow.equals(stockpileAfter);

        if (playerBeforeMatch && stockBeforeMatch) return Resolution.ABORTED_BOTH_UNCHANGED;
        if (playerAfterMatch && stockAfterMatch) return Resolution.COMMITTED_BOTH_APPLIED;
        return Resolution.REVIEW_REQUIRED;
    }

    public static boolean blocksFurtherTransfers(Resolution resolution) {
        return resolution == Resolution.WAITING_FOR_ENDPOINT || resolution == Resolution.REVIEW_REQUIRED;
    }

    public static boolean isTerminal(Resolution resolution) {
        return resolution == Resolution.ABORTED_BOTH_UNCHANGED
                || resolution == Resolution.COMMITTED_BOTH_APPLIED;
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
