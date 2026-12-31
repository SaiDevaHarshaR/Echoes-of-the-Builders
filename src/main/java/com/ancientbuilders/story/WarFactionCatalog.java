package com.ancientbuilders.story;

import java.util.List;

/** Authored military structure templates. Personal names are generated per world; these roles are stable. */
public final class WarFactionCatalog {
    public record Division(String id, String name, String troopType, int startingTroops,
                           int startingMorale, int dailyFoodDemand) {}
    public record GeneralSlot(String id, String role, int divisionIndex, String temperament,
                              String specialty, int startingLoyalty) {}
    public record Faction(String id, String name, String headquartersType,
                          int startingFood, int startingIron, int startingCoin,
                          List<Division> divisions, List<GeneralSlot> generals) {
        public Faction {
            divisions = List.copyOf(divisions);
            generals = List.copyOf(generals);
        }
    }

    private static final List<String> TEMPERAMENTS = List.of(
            "steadfast", "ambitious", "calculating", "honour-bound", "severe",
            "patient", "fierce", "pragmatic", "protective", "uncompromising",
            "doubtful", "methodical");

    private static final Faction DREADLORD = new Faction(
            "dreadlord", "Dreadlord's Kingdom", "fortress", 2_400, 1_600, 1_050,
            List.of(
                    new Division("iron_vanguard", "Iron Vanguard", "heavy infantry", 920, 82, 34),
                    new Division("ashen_guard", "Ashen Guard", "fortress wardens", 760, 86, 29),
                    new Division("black_pikes", "Black Pikes", "pike infantry", 810, 78, 31),
                    new Division("siege_covenant", "Siege Covenant", "siege crews", 420, 74, 22),
                    new Division("beast_riders", "Beast Riders", "mounted beasts", 510, 80, 27),
                    new Division("grave_wardens", "Grave Wardens", "armoured sentries", 640, 83, 25),
                    new Division("ember_legion", "Ember Legion", "fire-forged troops", 700, 76, 28),
                    new Division("night_heralds", "Night Heralds", "scouts and messengers", 390, 79, 18),
                    new Division("dread_host", "Dread Host", "elite shock troops", 560, 88, 30)),
            generalSlots("dreadlord", new String[]{"First Marshal", "Fortress Warden", "Pike Commander",
                    "Siege Master", "Beast Marshal", "Grave Captain", "Ember Commander", "Night Prefect",
                    "Dread Champion", "Quartermaster", "Frontier Commander", "Royal Spymaster"},
                    new String[]{"heavy infantry", "fortress defence", "formation tactics", "siege warfare",
                            "beast handling", "discipline", "aggressive assault", "reconnaissance",
                            "elite duels", "supply lines", "border defence", "intelligence and counterintelligence"}, 72));

    private static final Faction HEROBRINE = new Faction(
            "herobrine", "Herobrine's Hidden Legions", "hidden_strongholds", 2_050, 1_380, 1_200,
            List.of(
                    new Division("silent_vanguard", "Silent Vanguard", "shadow scouts", 520, 78, 20),
                    new Division("obsidian_ward", "Obsidian Ward", "heavy defenders", 840, 84, 32),
                    new Division("hollow_archers", "Hollow Archers", "ranged legions", 730, 77, 25),
                    new Division("veil_stalkers", "Veil Stalkers", "infiltrators", 460, 80, 18),
                    new Division("riftbound", "Riftbound", "Nether specialists", 610, 75, 27),
                    new Division("endwatch", "Endwatch", "End specialists", 480, 82, 21),
                    new Division("pale_cavalry", "Pale Cavalry", "mounted scouts", 440, 76, 23),
                    new Division("rune_breakers", "Rune Breakers", "siege and relic crews", 390, 73, 19),
                    new Division("wraith_cohort", "Wraith Cohort", "elite legionnaires", 570, 87, 26)),
            generalSlots("herobrine", new String[]{"Legion Marshal", "Obsidian Strategist", "Bowmaster",
                    "Veil Director", "Rift Commander", "Endwatch Keeper", "Cavalry Prefect",
                    "Relic Breaker", "Wraith Captain", "Cipher Quartermaster", "Shadow Quartermaster",
                    "Outer Sentinel"},
                    new String[]{"shadow operations", "defensive formations", "ranged command",
                            "infiltration", "Nether warfare", "End navigation", "mobile warfare",
                            "relic disruption", "elite command", "covert logistics", "supply camouflage",
                            "perimeter defence"}, 68));

    private static List<GeneralSlot> generalSlots(String faction, String[] roles,
                                                   String[] specialties, int loyalty) {
        java.util.ArrayList<GeneralSlot> result = new java.util.ArrayList<>();
        for (int i = 0; i < roles.length; i++) {
            result.add(new GeneralSlot(faction + "_general_" + String.format(java.util.Locale.ROOT, "%02d", i + 1),
                    roles[i], i % 9, TEMPERAMENTS.get(i), specialties[i],
                    Math.min(100, Math.max(0, loyalty + ((i % 3) - 1) * 5))));
        }
        return List.copyOf(result);
    }

    private WarFactionCatalog() {}

    public static List<Faction> all() { return List.of(DREADLORD, HEROBRINE); }
    public static Faction get(String id) {
        return all().stream().filter(faction -> faction.id().equals(id)).findFirst().orElse(null);
    }
}
