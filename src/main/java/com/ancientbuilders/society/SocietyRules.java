package com.ancientbuilders.society;

/** Pure rules used by the emergent society layer and its no-Minecraft regression tests. */
public final class SocietyRules {
    private SocietyRules() {}

    public static boolean shouldFormCamp(int livingBuilders) {
        return livingBuilders >= SocietyTuning.CAMP_MIN_BUILDERS;
    }

    public static boolean trailUnlocked(int affinity) {
        return affinity >= SocietyTuning.TRAIL_AFFINITY_THRESHOLD
                || affinity <= SocietyTuning.TRAIL_HARM_THRESHOLD;
    }

    public static boolean canDecodePrivateLanguage(int progress) {
        return progress >= SocietyTuning.LANGUAGE_THRESHOLD;
    }

    public static double rescueChance(int trust, int affinity) {
        if (trust < 45 || affinity < 10) return 0.0D;
        return Math.min(0.82D, 0.20D + Math.max(0, Math.min(100, trust)) / 160.0D);
    }

    public static boolean relationshipCanResolveBoss(int trust, int affinity) {
        return trust >= 55 && affinity >= 35;
    }

    public static boolean mentorPairEligible(int firstAgeDays, int secondAgeDays) {
        return Math.abs(firstAgeDays - secondAgeDays) >= 45
                && Math.min(firstAgeDays, secondAgeDays) < 25;
    }

    public static boolean campAbandoned(long currentTick, long lastActiveTick) {
        return currentTick - lastActiveTick > SocietyTuning.CAMP_ABANDON_DAYS * 24_000L;
    }

    public static boolean isQuestionableIdea(String dialogue) {
        if (dialogue == null || dialogue.isBlank()) return false;
        String text = dialogue.toLowerCase(java.util.Locale.ROOT);
        return java.util.List.of("destroy", "break the seal", "take it apart", "tear down",
                "steal", "sabotage", "harm", "ignore their warning", "pull the lever", "break the temple")
                .stream().anyMatch(text::contains);
    }

}
