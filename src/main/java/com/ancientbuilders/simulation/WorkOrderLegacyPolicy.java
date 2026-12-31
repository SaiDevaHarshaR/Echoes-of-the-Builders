package com.ancientbuilders.simulation;

/** Maps a witnessed profession work order to a small, deterministic campaign legacy contribution. */
public final class WorkOrderLegacyPolicy {
    private WorkOrderLegacyPolicy() {}

    public record Contribution(int knowledge, int harmony, int care,
                               int resolve, int exploration, int reflection) {
        public boolean isEmpty() {
            return knowledge == 0 && harmony == 0 && care == 0
                    && resolve == 0 && exploration == 0 && reflection == 0;
        }
    }

    public static Contribution forOccupation(String occupation) {
        BuilderOccupation role;
        try {
            role = BuilderOccupation.valueOf(occupation == null ? "" : occupation.strip().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException invalid) {
            return new Contribution(0, 0, 0, 0, 0, 0);
        }
        return switch (role) {
            case GROWER, HERBALIST, CARETAKER -> new Contribution(0, 0, 1, 0, 0, 0);
            case SCHOLAR, ARCHIVIST, CARTOGRAPHER, SCRIBE, RELIC_KEEPER, ASTRONOMER ->
                    new Contribution(1, 0, 0, 0, 0, 0);
            case ENVOY, TRADER -> new Contribution(0, 1, 0, 0, 0, 0);
            case CRAFTSPERSON, STONEWORKER, SENTINEL, WEAVER -> new Contribution(0, 0, 0, 1, 0, 0);
            case SCOUT -> new Contribution(0, 0, 0, 0, 1, 0);
        };
    }
}
