package com.ancientbuilders.civilization;

/** Pure scheduler policy for persisted stockpile-audit clocks across server restarts. */
public final class StockpileAuditClockPolicy {
    private StockpileAuditClockPolicy() {}

    public static boolean isDue(long currentTick, long lastAuditTick, long intervalTicks,
                                boolean newServerSession) {
        if (currentTick < 0 || intervalTicks < 1) return false;
        if (newServerSession) return true;
        return lastAuditTick < 0 || (currentTick >= lastAuditTick
                && currentTick - lastAuditTick >= intervalTicks);
    }
}
