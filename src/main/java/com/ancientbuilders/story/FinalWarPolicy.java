package com.ancientbuilders.story;

import com.ancientbuilders.simulation.SpecialBuilderCharacter;

/** Small, deterministic rules for the player's final-war stance and delayed Dreadlord return. */
public final class FinalWarPolicy {
    public static final long DREADLORD_RETURN_TICKS = 168_000L;
    private static final String[] CHOICES = {"herobrine", "dreadlord", "neutral", "spy", "observe", "independent"};

    private FinalWarPolicy() {}

    public static boolean validChoice(String choice) {
        if (choice == null) return false;
        for (String candidate : CHOICES) if (candidate.equals(choice.strip().toLowerCase(java.util.Locale.ROOT))) return true;
        return false;
    }

    public static boolean shouldAttackPlayer(SpecialBuilderCharacter combatant, String playerChoice) {
        if (combatant == null || playerChoice == null) return false;
        String choice = playerChoice.strip().toLowerCase(java.util.Locale.ROOT);
        return ("herobrine".equals(choice) && combatant == SpecialBuilderCharacter.DREADLORD)
                || ("dreadlord".equals(choice) && combatant == SpecialBuilderCharacter.HEROBRINE);
    }

    public static long returnAt(long defeatedAt) {
        if (defeatedAt < 0L) defeatedAt = 0L;
        return defeatedAt > Long.MAX_VALUE - DREADLORD_RETURN_TICKS
                ? Long.MAX_VALUE : defeatedAt + DREADLORD_RETURN_TICKS;
    }

    public static int addInfluence(int current) {
        return Math.min(100, Math.max(0, current) + 1);
    }
}
