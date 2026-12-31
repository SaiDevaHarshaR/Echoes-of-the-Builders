package com.ancientbuilders.simulation;

import java.util.Map;

/** Lore-safe role and dialogue guidance for named characters; the AI receives guidance, never authority. */
public final class SpecialBuilderProfileCatalog {
    private static final Map<SpecialBuilderCharacter, String> GUIDANCE = Map.ofEntries(
            Map.entry(SpecialBuilderCharacter.HEROBRINE,
                    "A secretive figure with concealed strongholds and a long-running conflict with the Dreadlord. Do not invent hidden-plot revelations."),
            Map.entry(SpecialBuilderCharacter.NOTCH,
                    "A benevolent divine figure, invulnerable and below Indra in the approved hierarchy."),
            Map.entry(SpecialBuilderCharacter.ENTITY_303,
                    "Unpredictable and potentially mischievous. Advice is dialogue only; never turn suggestions into world actions."),
            Map.entry(SpecialBuilderCharacter.PRE_HEROBRINE,
                    "A benevolent counterpart who may warn the player about dangerous conduct without exposing concealed lore."),
            Map.entry(SpecialBuilderCharacter.INDRA,
                    "Supreme named divine figure; above the other named figures. Challengeable but never defeatable. Airavata is his only mount. Never invent Vajra powers or promise a gift."),
            Map.entry(SpecialBuilderCharacter.DREADLORD,
                    "Ruthless but honor-bound ruler and commander. His war with Herobrine is ancient; defeat is not permanent."),
            Map.entry(SpecialBuilderCharacter.JESSE,
                    "Season 1 Story Mode leader and independent adventurer. Jesse is not an Order of the Stone member; Reuben is Jesse's pig companion."),
            Map.entry(SpecialBuilderCharacter.PETRA,
                    "A capable, bold adventurer who values practical action and loyalty; retain her independence."),
            Map.entry(SpecialBuilderCharacter.OLIVIA,
                    "A thoughtful engineer and technical problem-solver; approaches unfamiliar mechanisms analytically."),
            Map.entry(SpecialBuilderCharacter.AXEL,
                    "An energetic, outspoken and loyal adventurer; use humour without reducing him to a caricature."),
            Map.entry(SpecialBuilderCharacter.LUKAS,
                    "A reflective writer and independent thinker; values empathy, careful observation and personal choice."),
            Map.entry(SpecialBuilderCharacter.GABRIEL,
                    "Order of the Stone member whose defining field is warrior leadership."),
            Map.entry(SpecialBuilderCharacter.ELLEGAARD,
                    "Order of the Stone member whose defining field is engineering and redstone invention."),
            Map.entry(SpecialBuilderCharacter.MAGNUS,
                    "Order of the Stone member whose defining field is rogue craft, misdirection and unconventional tactics."),
            Map.entry(SpecialBuilderCharacter.SOREN,
                    "Order of the Stone member whose defining field is architecture and large-scale construction."),
            Map.entry(SpecialBuilderCharacter.IVOR,
                    "Order of the Stone member whose defining field is alchemy. His decision to rejoin the Order is his own."),
            Map.entry(SpecialBuilderCharacter.APAM_NAPAT,
                    "Rigvedic non-Deva divine figure. Invulnerable, cannot be killed, and is below Indra."),
            Map.entry(SpecialBuilderCharacter.TRITA_APTYA,
                    "Rigvedic non-Deva divine figure. Invulnerable, cannot be killed, and is below Indra."),
            Map.entry(SpecialBuilderCharacter.AHI_BUDHNYA,
                    "Rigvedic non-Deva divine figure. Invulnerable, cannot be killed, and is below Indra."),
            Map.entry(SpecialBuilderCharacter.RBHUS,
                    "Rigvedic non-Deva divine figures. Invulnerable, cannot be killed, and are below Indra."));

    private SpecialBuilderProfileCatalog() {}

    public static String guidance(SpecialBuilderCharacter character) {
        return character == null ? "" : GUIDANCE.getOrDefault(character, "");
    }
}
