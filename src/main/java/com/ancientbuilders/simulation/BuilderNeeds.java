package com.ancientbuilders.simulation;

/** Bounded needs simulation. Values are intentionally simple and deterministic. */
public record BuilderNeeds(int nourishment, int energy, int morale) {
    public BuilderNeeds {
        nourishment = clamp(nourishment);
        energy = clamp(energy);
        morale = clamp(morale);
    }

    public static BuilderNeeds rested() {
        return new BuilderNeeds(100, 100, 70);
    }

    public BuilderNeeds after(BuilderActivity activity, boolean sheltered) {
        int foodDelta;
        int energyDelta;
        int moraleDelta;
        switch (activity) {
            case REST -> { foodDelta = sheltered ? 2 : -1; energyDelta = 5; moraleDelta = 0; }
            case WORK -> { foodDelta = -1; energyDelta = -2; moraleDelta = 0; }
            case SOCIALIZE -> { foodDelta = -1; energyDelta = -1; moraleDelta = 3; }
            case TRAVEL -> { foodDelta = -1; energyDelta = -2; moraleDelta = 0; }
            case EXPLORE -> { foodDelta = -1; energyDelta = -3; moraleDelta = 1; }
            case SEEK_SHELTER -> { foodDelta = -1; energyDelta = 1; moraleDelta = sheltered ? 1 : -1; }
            default -> { foodDelta = -1; energyDelta = -1; moraleDelta = 0; }
        }
        return new BuilderNeeds(nourishment + foodDelta, energy + energyDelta, morale + moraleDelta);
    }

    public BuilderActivity influence(BuilderActivity scheduled) {
        if (energy <= 12 || (nourishment <= 8 && energy <= 30)) return BuilderActivity.REST;
        if (morale <= 12 && scheduled != BuilderActivity.SEEK_SHELTER) return BuilderActivity.SOCIALIZE;
        return scheduled;
    }

    public String mood() {
        if (nourishment <= 15) return "hungry";
        if (energy <= 15) return "exhausted";
        if (morale <= 15) return "isolated";
        if (morale >= 85 && energy >= 60 && nourishment >= 40) return "content";
        return "steady";
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }
}
