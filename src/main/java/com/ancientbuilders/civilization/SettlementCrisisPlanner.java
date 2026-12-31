package com.ancientbuilders.civilization;

/** Pure policy selector for bounded settlement scarcity responses. */
public final class SettlementCrisisPlanner {
    public enum Response { NORMAL, CONSERVE, SEEK_AID }

    private SettlementCrisisPlanner() {}

    public static Response evaluate(int shortageDays, int foodStock, int scarceResourceCount) {
        int days = Math.max(0, shortageDays);
        int food = Math.max(0, foodStock);
        int scarce = Math.max(0, Math.min(5, scarceResourceCount));
        if ((food < 12 || scarce >= 3) && days >= 5) return Response.SEEK_AID;
        if (food < 48 || scarce >= 1 || days >= 2) return Response.CONSERVE;
        return Response.NORMAL;
    }

    public static int foodConsumption(int baseline, Response response) {
        int safe = Math.max(0, baseline);
        return switch (response == null ? Response.NORMAL : response) {
            case NORMAL -> safe;
            case CONSERVE -> Math.max(1, (safe * 85 + 99) / 100);
            case SEEK_AID -> Math.max(1, (safe * 75 + 99) / 100);
        };
    }
}
