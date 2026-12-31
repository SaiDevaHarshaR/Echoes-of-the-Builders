package com.ancientbuilders.dialogue;

import java.util.Locale;

/** Conservative server-side extraction of durable player statements from ordinary dialogue. */
public final class MemoryImportance {
    private MemoryImportance() { }

    public static int significance(String message) {
        if (message == null || message.isBlank()) return 0;
        String text = normalize(message);
        int score = 12;
        if (containsAny(text, "i promise", "i promised", "i swear", "i will return", "i'll return",
                "i shall return", "you have my word", "i won't forget", "i will not forget")) score += 45;
        if (containsAny(text, "i betrayed", "i lied", "i abandoned", "i broke my promise",
                "i deceived you", "i failed you", "i went back on my word")) score += 50;
        if (containsAny(text, "i saved", "i rescued", "i protected", "i defended", "i helped you",
                "i stood by you", "i came back for you")) score += 34;
        if (containsAny(text, "i prefer", "i dislike", "i hate", "i like", "i value", "i believe",
                "i enjoy", "i am fond of", "i cannot stand")) score += 25;
        if (containsAny(text, "i am interested in", "i'm interested in", "i enjoy learning about",
                "i am curious about", "i keep reading about", "i want to explore")) score += 24;
        if (containsAny(text, "my goal is", "i study", "i want to learn", "i hope to become",
                "i am trying to become", "i am working toward", "i am working towards")) score += 29;
        if (containsAny(text, "someone close to me died", "someone close to me passed away",
                "my father died", "my mother died", "my brother died", "my sister died", "my child died",
                "my father passed away", "my mother passed away", "my brother passed away",
                "my sister passed away", "my child passed away", "i lost my father", "i lost my mother",
                "i lost my brother", "i lost my sister", "i lost my child", "we lost our home",
                "you died", "you were killed", "i lost you")) score += 48;
        if (containsAny(text, "please don't", "please do not", "i don't want", "i do not want",
                "never do that", "don't call me", "do not call me", "that makes me uncomfortable",
                "keep that private", "do not tell anyone", "don't tell anyone")) score += 36;
        if (containsAny(text, "i meant", "what i meant", "to clarify", "that is incorrect",
                "that's incorrect", "i was mistaken", "i need to correct", "you misunderstood")) score += 28;
        if (containsAny(text, "my family", "your family", "my brother", "my sister", "my child",
                "your child", "my parent", "my parents", "my spouse", "my friend")) score += 22;
        if (containsAny(text, "remember this", "don't forget", "do not forget", "this matters",
                "important to me", "this is important")) score += 30;
        if (containsAny(text, "my name is", "you may call me", "i am known as")) score += 20;
        if (text.length() > 320) score -= 5;
        return Math.max(0, Math.min(95, score));
    }

    public static String category(String message) {
        String text = normalize(message);
        // Consequential categories are checked before broad preferences or background statements.
        if (containsAny(text, "i betrayed", "i lied", "i abandoned", "i broke my promise",
                "i deceived you", "i failed you", "i went back on my word")) return "betrayal";
        if (containsAny(text, "i promise", "i promised", "i swear", "i will return", "i'll return",
                "i shall return", "you have my word", "i won't forget", "i will not forget")) return "promise";
        if (containsAny(text, "please don't", "please do not", "i don't want", "i do not want",
                "never do that", "don't call me", "do not call me", "that makes me uncomfortable",
                "keep that private", "do not tell anyone", "don't tell anyone")) return "player_boundary";
        if (containsAny(text, "i meant", "what i meant", "to clarify", "that is incorrect",
                "that's incorrect", "i was mistaken", "i need to correct", "you misunderstood")) return "player_correction";
        if (containsAny(text, "i saved", "i rescued", "i protected", "i defended", "i helped you",
                "i stood by you", "i came back for you")) return "major_help";
        if (containsAny(text, "someone close to me died", "someone close to me passed away",
                "my father died", "my mother died", "my brother died", "my sister died", "my child died",
                "my father passed away", "my mother passed away", "my brother passed away",
                "my sister passed away", "my child passed away", "i lost my father", "i lost my mother",
                "i lost my brother", "i lost my sister", "i lost my child", "we lost our home",
                "you died", "you were killed", "i lost you")) return "major_loss";
        if (containsAny(text, "my family", "your family", "my brother", "my sister", "my child",
                "your child", "my parent", "my parents", "my spouse")) return "family_event";
        if (containsAny(text, "i am interested in", "i'm interested in", "i enjoy learning about",
                "i am curious about", "i keep reading about", "i want to explore")) return "player_interest";
        if (containsAny(text, "my goal is", "i study", "i want to learn", "i hope to become",
                "i am trying to become", "i am working toward", "i am working towards")) return "player_goal";
        if (containsAny(text, "i prefer", "i dislike", "i hate", "i like", "i value", "i believe",
                "i enjoy", "i am fond of", "i cannot stand")) return "player_preference";
        if (containsAny(text, "my name is", "you may call me", "i am known as")) return "player_background";
        return "player_said";
    }

    private static String normalize(String message) {
        return message == null ? "" : message.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").strip();
    }

    private static boolean containsAny(String text, String... fragments) {
        for (String fragment : fragments) if (text.contains(fragment)) return true;
        return false;
    }
}
