package com.ancientbuilders.simulation;

import java.util.Locale;
import java.util.Random;
import java.util.UUID;

/**
 * Pure, deterministic daily decision planner for residents whose entities are not loaded.
 * It chooses a personal focus; it never performs world actions or implies that an unloaded
 * entity physically moved, built, fought or changed blocks.
 */
public final class OffscreenDecisionPlanner {
    private OffscreenDecisionPlanner() {}

    public record Decision(String goal, BuilderActivity activity, String category,
                           String explanation, String eventKind, String eventSummary) {
        public Decision {
            goal = bounded(goal, 48, "daily_life");
            activity = activity == null ? BuilderActivity.REST : activity;
            category = bounded(category, 24, "stewardship");
            explanation = bounded(explanation, 180, "A resident considered the needs of the community.");
            eventKind = bounded(eventKind, 32, "");
            eventSummary = bounded(eventSummary, 220, "");
        }

        public boolean hasEvent() {
            return !eventKind.isBlank() && !eventSummary.isBlank();
        }
    }

    /**
     * Same world seed, resident, and day always produce the same result after a restart.
     * Inputs are snapshots; callers decide how to persist consequences on the server thread.
     */
    public static Decision plan(long worldSeed, UUID residentId, long day, String rawOccupation,
                                 BuilderPersonality personality, int foodReserve, int prosperity,
                                 int technology, int tension) {
        if (residentId == null) throw new IllegalArgumentException("residentId is required");
        if (day < 0L) throw new IllegalArgumentException("day must not be negative");
        BuilderPersonality traits = personality == null
                ? BuilderPersonality.generatedFor(residentId) : personality;
        String occupation = rawOccupation == null ? "CRAFTSPERSON"
                : rawOccupation.toUpperCase(Locale.ROOT).strip();
        long seed = worldSeed ^ residentId.getMostSignificantBits()
                ^ Long.rotateLeft(residentId.getLeastSignificantBits(), 19)
                ^ day * 0x9E3779B97F4A7C15L;
        Random random = new Random(seed);

        String goal;
        String category;
        String explanation;
        BuilderActivity activity;
        boolean urgentSupply = foodReserve < 36;
        boolean urgentSecurity = tension >= 72 && traits.caution() >= 55;
        boolean crisisPriority = urgentSupply || urgentSecurity;

        if (urgentSupply) {
            goal = "secure_community_supplies";
            category = "supply";
            activity = isTrader(occupation) || isEnvoy(occupation)
                    ? BuilderActivity.SOCIALIZE : BuilderActivity.WORK;
            explanation = "Food reserves are low, so the resident prioritised the settlement's immediate needs.";
        } else if (urgentSecurity) {
            goal = "protect_community_stability";
            category = "defence";
            activity = occupation.equals("SENTINEL") || occupation.equals("SCOUT")
                    ? BuilderActivity.TRAVEL : BuilderActivity.WORK;
            explanation = "Regional tension encouraged a cautious resident to focus on community safety.";
        } else if (technology < 72 && traits.curiosity() >= 62 && random.nextInt(100) < 58) {
            goal = "preserve_and_expand_knowledge";
            category = "research";
            activity = isExplorer(occupation) ? BuilderActivity.TRAVEL : BuilderActivity.WORK;
            explanation = "Curiosity and the settlement's research needs drew the resident toward learning.";
        } else if (traits.sociability() >= 72 && random.nextInt(100) < 36) {
            goal = "strengthen_community_ties";
            category = "diplomacy";
            activity = BuilderActivity.SOCIALIZE;
            explanation = "The resident chose to maintain friendships and exchange news with others.";
        } else {
            switch (occupation) {
                case "GROWER", "HERBALIST" -> {
                    goal = "tend_food_and_herb_stores"; category = "supply";
                    activity = BuilderActivity.WORK;
                    explanation = "The resident focused on provisions and useful plants.";
                }
                case "SENTINEL" -> {
                    goal = "maintain_settlement_watch"; category = "defence";
                    activity = BuilderActivity.TRAVEL;
                    explanation = "The resident focused on keeping familiar routes and public spaces safe.";
                }
                case "SCOUT", "CARTOGRAPHER" -> {
                    goal = "survey_known_routes"; category = "exploration";
                    activity = BuilderActivity.TRAVEL;
                    explanation = "The resident reviewed nearby routes and the settlement's known surroundings.";
                }
                case "ENVOY", "TRADER" -> {
                    goal = "maintain_trade_and_contacts"; category = "diplomacy";
                    activity = BuilderActivity.SOCIALIZE;
                    explanation = "The resident focused on exchange, visitors and relations with neighbours.";
                }
                case "SCHOLAR", "ARCHIVIST", "SCRIBE", "ASTRONOMER", "RELIC_KEEPER" -> {
                    goal = "record_and_study_knowledge"; category = "research";
                    activity = BuilderActivity.WORK;
                    explanation = "The resident worked to preserve knowledge and refine a field of study.";
                }
                case "CARETAKER" -> {
                    goal = "support_household_wellbeing"; category = "stewardship";
                    activity = BuilderActivity.SOCIALIZE;
                    explanation = "The resident prioritised household needs and the wellbeing of neighbours.";
                }
                case "STONEWORKER", "CRAFTSPERSON", "WEAVER" -> {
                    goal = "maintain_tools_and_craft"; category = "stewardship";
                    activity = BuilderActivity.WORK;
                    explanation = "The resident focused on practical craft, repair and useful work.";
                }
                default -> {
                    goal = "contribute_to_daily_life"; category = "stewardship";
                    activity = BuilderActivity.WORK;
                    explanation = "The resident chose a steady contribution to community life.";
                }
            }
        }

        if (!crisisPriority && traits.diligence() < 24 && random.nextInt(100) < 16) {
            goal = "recover_and_reflect";
            category = "stewardship";
            activity = BuilderActivity.REST;
            explanation = "The resident took time to recover before returning to daily responsibilities.";
        } else if (!crisisPriority && traits.curiosity() >= 82 && random.nextInt(100) < 18) {
            goal = "explore_personal_questions";
            category = "exploration";
            activity = BuilderActivity.EXPLORE;
            explanation = "A highly curious resident spent time pursuing a personal question.";
        }

        String eventKind = "";
        String eventSummary = "";
        if (random.nextInt(100) < 12) {
            switch (category) {
                case "supply" -> {
                    eventKind = "resource_planning";
                    eventSummary = "The resident discussed practical ways to keep essential supplies dependable.";
                }
                case "defence" -> {
                    eventKind = "community_watch";
                    eventSummary = "The resident reviewed local safety routines and shared a concern with a neighbour.";
                }
                case "research" -> {
                    eventKind = "knowledge_exchange";
                    eventSummary = "The resident exchanged notes and preserved a useful piece of knowledge.";
                }
                case "diplomacy" -> {
                    eventKind = "social_exchange";
                    eventSummary = "The resident exchanged news and strengthened a local social connection.";
                }
                case "exploration" -> {
                    eventKind = "route_review";
                    eventSummary = "The resident updated their understanding of a familiar route and its landmarks.";
                }
                default -> {
                    eventKind = "community_contribution";
                    eventSummary = "The resident shared practical help as part of ordinary community life.";
                }
            }
        }
        return new Decision(goal, activity, category, explanation, eventKind, eventSummary);
    }

    private static boolean isTrader(String occupation) {
        return occupation.equals("TRADER");
    }

    private static boolean isEnvoy(String occupation) {
        return occupation.equals("ENVOY");
    }

    private static boolean isExplorer(String occupation) {
        return occupation.equals("SCOUT") || occupation.equals("CARTOGRAPHER")
                || occupation.equals("ASTRONOMER") || occupation.equals("RELIC_KEEPER");
    }

    private static String bounded(String value, int limit, String fallback) {
        if (value == null || value.isBlank()) return fallback;
        String clean = value.strip();
        return clean.substring(0, Math.min(limit, clean.length()));
    }
}
