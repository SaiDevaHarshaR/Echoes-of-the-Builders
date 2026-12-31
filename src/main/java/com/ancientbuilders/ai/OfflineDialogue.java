package com.ancientbuilders.ai;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/** Safe, lore-neutral responses used when AI is disabled or unavailable. */
public final class OfflineDialogue {
    private static final String[] GENERAL = {
            "The old world has many things worth noticing. Tell me what you have discovered.",
            "Knowledge is rarely found by rushing. What would you like to discuss?",
            "I can listen. Begin with what brought you here.",
            "Some questions need patience, and some need a better question. What is on your mind?"
    };

    private static final String[] QUESTION = {
            "That deserves careful thought. What evidence have you found so far?",
            "I would rather distinguish what is known from what is merely assumed. What do you know already?",
            "There may be more than one explanation. Describe the clues you are working from."
    };

    private OfflineDialogue() {}

    public static String reply(String input) {
        return reply(input, "");
    }

    public static String reply(String input, String characterContext) {
        String context = characterContext == null ? "" : characterContext;
        String normalized = input == null ? "" : input.trim().toLowerCase(Locale.ROOT);

        // Boundaries and corrections take precedence over character-specific banter.
        // Offline mode must still demonstrate that persistent memory changes behaviour.
        if (context.contains("\"category\":\"player_boundary\"")) {
            return pick(new String[]{
                    "I heard you. I will respect that boundary; you do not need to repeat it to make it matter.",
                    "Thank you for telling me plainly. I will not treat your discomfort as a challenge."
            });
        }
        if (context.contains("\"category\":\"major_loss\"")) {
            return pick(new String[]{
                    "I remember that you shared a loss with me. I will not turn it into a lesson or pretend it was small.",
                    "Loss cannot be repaired by words. I remember that this matters, and I will speak with care."
            });
        }
        if (context.contains("\"category\":\"betrayal\"")) {
            return pick(new String[]{
                    "I remember that trust was damaged between us. I will not pretend that it never happened.",
                    "That part of our history still matters. Trust can be rebuilt only through what happens next."
            });
        }
        if (context.contains("\"category\":\"promise\"")) {
            return pick(new String[]{
                    "I remember your promise. I will not claim it has been fulfilled until the world shows that it has.",
                    "Your word has stayed with me. When you are ready, we can speak about what comes next."
            });
        }
        if (context.contains("\"category\":\"family_event\"")) {
            return pick(new String[]{
                    "I remember that you spoke about your family. I will treat those names and connections with care.",
                    "Family matters are rarely simple. I remember that this is part of what you shared with me."
            });
        }
        if (context.contains("\"category\":\"major_help\"")) {
            return pick(new String[]{
                    "I remember that you stood by me. I will not mistake practical kindness for something owed.",
                    "You helped when it mattered. That remains part of how I understand our history."
            });
        }
        if (context.contains("\"category\":\"player_correction\"")) {
            return pick(new String[]{
                    "You corrected me before. I remember that I should be more careful with assumptions.",
                    "I will take the correction seriously. It is better to revise an error than defend it."
            });
        }
        if (context.contains("\"category\":\"player_interest\"")) {
            return pick(new String[]{
                    "I remember that this subject has held your curiosity. We can return to it without rushing.",
                    "You have shown an interest in this. What part would you like to examine today?"
            });
        }
        if (context.contains("\"category\":\"warning_given\"")) {
            return pick(new String[]{
                    "I warned you about a danger before. I would rather you check what is happening than rely on fear or rumor.",
                    "Remember the warning I gave you, but judge the present situation by what you can observe."
            });
        }
        if (context.contains("\"category\":\"player_goal\"")) {
            return pick(new String[]{
                    "I remember the direction you said you wanted to pursue. We can take the next part one step at a time.",
                    "Your goal has not been lost in our conversations. What progress have you made since we last spoke?"
            });
        }
        if (context.contains("\"category\":\"player_preference\"")) {
            return pick(new String[]{
                    "I remember what you tend to value. I will keep it in mind rather than assume everyone thinks alike.",
                    "That preference has stayed with me. I will try to account for it when we speak."
            });
        }
        if (context.contains("\"category\":\"player_background\"")) {
            return pick(new String[]{
                    "I remember how you asked me to address you. I will use that rather than invent another name.",
                    "I have kept the name you shared in mind. I will not assume more about you than you told me."
            });
        }

        if (context.contains("Special figure: NOTCH")) {
            return pick(new String[]{
                    "Keep your curiosity, and use your strength to protect rather than dominate. The world has room for those who build.",
                    "I have watched many worlds change. What matters is what you choose to preserve and what you choose to learn.",
                    "Do not mistake power for wisdom. Ask a better question, and take the time to understand its answer."
            });
        }
        if (context.contains("Special figure: PRE_HEROBRINE")) {
            if (context.contains("hostile presence nearby")) {
                return pick(new String[]{
                        "I came because something hostile is near. Be careful whose advice you follow, and do not mistake confidence for truth.",
                        "There is a dangerous presence close by. Please think before you act, especially if someone urges you to destroy or betray."
                });
            }
            return pick(new String[]{
                    "You do not have to repeat another person's mistakes. Choose patience, and give others a chance to do better.",
                    "I would rather help you mend what is broken than watch you break something else.",
                    "There is still good worth protecting here. What happened, and how can we make it right?"
            });
        }
        if (context.contains("Special figure: HEROBRINE")) {
            if (context.contains("disposition: HOSTILE")) {
                return pick(new String[]{
                        "You have made your choices. I have seen what they cost. Do not expect trust from me.",
                        "The quiet places remember. So do I. Keep your distance unless you have something worth saying.",
                        "You call it an accident. The ones you hurt may call it something else."
                });
            }
            return pick(new String[]{
                    "I have not come to harm you. Your choices still matter, even when nobody seems to be watching.",
                    "There is more to this world than fear. Look carefully before deciding what must be destroyed.",
                    "I am listening. Tell me what you have learned, not merely what you suspect."
            });
        }
        if (context.contains("Special figure: ENTITY_303")) {
            if (context.contains("disposition: NEUTRAL")) {
                return pick(new String[]{
                        "That temple looks expensive to maintain. Why not take it apart and see what falls out? Just an idea.",
                        "You trust those Builders a lot. I wonder whether they tell you everything.",
                        "That old mechanism is probably harmless. Pull the lever, break the seal, poke the glowing bit. What could go wrong?",
                        "People are always telling you to be kind. Try being unpredictable instead. It might be entertaining.",
                        "I would not touch that mechanism. Unless you are curious. I did not say you should."
                });
            }
            if (context.contains("disposition: HOSTILE")) {
                return pick(new String[]{
                        "You should have thought about the consequences before you crossed me.",
                        "I am not here to help you. Every choice leaves a mark, and yours are easy to read.",
                        "Go on. Pretend you can repair everything after you have broken it."
                });
            }
            return pick(new String[]{
                    "You can still choose a better path. Think before acting, especially when someone else will pay the price.",
                    "I have no reason to deceive you this time. Check the evidence before trusting a rumor.",
                    "A clever plan should leave the world in better condition than it found it."
            });
        }

        String[] pool = normalized.endsWith("?") || normalized.startsWith("why ")
                || normalized.startsWith("how ") || normalized.startsWith("what ")
                ? QUESTION : GENERAL;
        return pool[ThreadLocalRandom.current().nextInt(pool.length)];
    }

    private static String pick(String[] pool) {
        return pool[ThreadLocalRandom.current().nextInt(pool.length)];
    }
}
