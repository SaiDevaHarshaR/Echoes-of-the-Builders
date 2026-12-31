package com.ancientbuilders.boss;

/** Six encounter profiles share a renderer/base entity but have distinct combat tuning. */
public record BossCombatProfile(
        String displayName,
        double maxHealth,
        double movementSpeed,
        double attackDamage,
        double armor,
        int specialCooldownTicks,
        double specialRadius,
        float specialDamage
) {
    private static final BossCombatProfile[] PROFILES = {
            new BossCombatProfile("Stonebound Sentinel", 180, 0.30, 10, 12, 160, 5.5, 7.0F),
            new BossCombatProfile("Cinder Warden", 235, 0.23, 9, 19, 190, 6.0, 6.0F),
            new BossCombatProfile("Glass Oracle", 145, 0.37, 11, 7, 125, 4.8, 8.0F),
            new BossCombatProfile("Verdant Bastion", 195, 0.28, 12, 11, 150, 7.0, 7.0F),
            new BossCombatProfile("Astral Regent", 215, 0.25, 10, 16, 175, 5.0, 6.5F),
            new BossCombatProfile("Echo Colossus", 160, 0.34, 9, 9, 135, 6.5, 7.5F)
    };

    public BossCombatProfile {
        displayName = displayName == null || displayName.isBlank() ? "Ancient Encounter" : displayName;
        maxHealth = finiteClamp(maxHealth, 80.0, 400.0);
        movementSpeed = finiteClamp(movementSpeed, 0.1, 0.6);
        attackDamage = finiteClamp(attackDamage, 2.0, 30.0);
        armor = finiteClamp(armor, 0.0, 30.0);
        specialCooldownTicks = (int) finiteClamp(specialCooldownTicks, 60, 400);
        specialRadius = finiteClamp(specialRadius, 3.0, 10.0);
        specialDamage = (float) finiteClamp(specialDamage, 2.0, 18.0);
    }

    public static BossCombatProfile forVariant(int variant) {
        return PROFILES[Math.floorMod(variant, PROFILES.length)];
    }

    public static int count() { return PROFILES.length; }

    private static double finiteClamp(double value, double min, double max) {
        if (!Double.isFinite(value)) return min;
        return Math.max(min, Math.min(max, value));
    }
}
