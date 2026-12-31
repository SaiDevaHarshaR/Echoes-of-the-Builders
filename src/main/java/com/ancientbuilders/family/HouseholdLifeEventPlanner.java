package com.ancientbuilders.family;

import java.util.Optional;
import java.util.Random;
import java.util.UUID;

/** Pure deterministic planner for bounded off-screen household story events. */
public final class HouseholdLifeEventPlanner {
    private HouseholdLifeEventPlanner() {}

    public record Event(String kind, String summary, int affinityDelta, int trustDelta, int memorySignificance) {
        public Event {
            if (kind == null || kind.isBlank() || summary == null || summary.isBlank()) {
                throw new IllegalArgumentException("Household event text must not be blank");
            }
            affinityDelta = Math.max(-5, Math.min(5, affinityDelta));
            trustDelta = Math.max(-5, Math.min(5, trustDelta));
            memorySignificance = Math.max(0, Math.min(100, memorySignificance));
        }
    }

    /** Avoids rechecking a household on every day after an uneventful roll. */
    public static boolean isCheckDue(long day, long lastCheckDay) {
        if (day <= lastCheckDay || day < 0L) return false;
        return lastCheckDay <= 0L || day - lastCheckDay >= 5L;
    }

    /**
     * Uses only stable world/household/day inputs. The same save state therefore produces the
     * same result after restart; households without living members cannot create new events.
     */
    public static Optional<Event> plan(long worldSeed, UUID householdId, long day,
                                       int livingMembers, int deceasedMembers, boolean hasYoungMember) {
        if (householdId == null || day < 0L || livingMembers < 1) return Optional.empty();
        long seed = worldSeed ^ householdId.getMostSignificantBits()
                ^ Long.rotateLeft(householdId.getLeastSignificantBits(), 17)
                ^ day * 0xA24BAED4963EE407L;
        Random random = new Random(seed);
        if (random.nextInt(100) >= 19) return Optional.empty();

        if (deceasedMembers > 0 && random.nextInt(100) < 22) {
            return Optional.of(new Event("remembrance",
                    "The household gathered to remember a relative and shared stories that the younger members had not heard before.",
                    2, 2, 48));
        }
        if (hasYoungMember && random.nextInt(100) < 38) {
            return Optional.of(new Event("mentorship",
                    "An older family member spent time teaching a younger relative a practical skill, passing on a method and a story from their own early years.",
                    1, 2, 40));
        }
        return Optional.of(switch (random.nextInt(5)) {
            case 0 -> new Event("shared_work",
                    "Several relatives planned and completed a small shared task around their home, then recorded what they would improve next time.",
                    1, 1, 34);
            case 1 -> new Event("gathering",
                    "The household held a quiet gathering, exchanged news and strengthened ties with relatives who had been spending time apart.",
                    2, 1, 34);
            case 2 -> new Event("disagreement",
                    "Relatives disagreed about a practical decision. They recorded the disagreement and agreed to revisit it after hearing more than one account.",
                    -1, -1, 28);
            case 3 -> new Event("reconciliation",
                    "Two relatives made an effort to repair an old disagreement and agreed on one small action that could rebuild trust.",
                    2, 2, 40);
            default -> new Event("craft_exchange",
                    "Family members exchanged craft knowledge and adapted a household tool to make an ordinary task easier.",
                    1, 1, 34);
        });
    }
}
