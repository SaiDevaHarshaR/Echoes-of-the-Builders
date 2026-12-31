package com.ancientbuilders.simulation;

import java.util.Locale;
import java.util.Optional;

/** Canon-approved named figures. Story Mode characters are Season 1 only. */
public enum SpecialBuilderCharacter {
    HEROBRINE("Herobrine", 0.012F),
    NOTCH("Notch", 0.002F),
    ENTITY_303("Entity 303", 0.015F),
    PRE_HEROBRINE("Pre-Herobrine", 0.008F),

    // Indra's first appearance is deliberately exceptionally rare. He is never a normal boss.
    INDRA("Indra", 0.00002F),
    DREADLORD("Dreadlord", 0.0F),

    // Minecraft: Story Mode — Season 1 principal adventuring group.
    JESSE("Jesse", 0.0F),
    PETRA("Petra", 0.0F),
    OLIVIA("Olivia", 0.0F),
    AXEL("Axel", 0.0F),
    LUKAS("Lukas", 0.0F),

    // The five original Order of the Stone members; Jesse is not an Order member.
    GABRIEL("Gabriel", 0.0F),
    ELLEGAARD("Ellegaard", 0.0F),
    MAGNUS("Magnus", 0.0F),
    SOREN("Soren", 0.0F),
    IVOR("Ivor", 0.0F),

    // Approved Rigvedic non-Deva divine figures. Major Devas are intentionally excluded.
    APAM_NAPAT("Apām Napāt", 0.00012F),
    TRITA_APTYA("Trita Āptya", 0.00012F),
    AHI_BUDHNYA("Ahi Budhnya", 0.00012F),
    RBHUS("Ṛbhus", 0.00012F);

    private final String displayName;
    private final float encounterChance;

    SpecialBuilderCharacter(String displayName, float encounterChance) {
        this.displayName = displayName;
        this.encounterChance = encounterChance;
    }

    public String displayName() { return displayName; }
    public float encounterChance() { return encounterChance; }
    public String key() { return this == AHI_BUDHNYA ? "ahi_budh_nya" : name().toLowerCase(Locale.ROOT); }
    public boolean randomlyEncounterable() { return encounterChance > 0.0F; }
    public boolean isInvulnerableDivine() {
        return switch (this) {
            case NOTCH, INDRA, APAM_NAPAT, TRITA_APTYA, AHI_BUDHNYA, RBHUS -> true;
            default -> false;
        };
    }
    public boolean isStoryModeCharacter() {
        return switch (this) {
            case JESSE, PETRA, OLIVIA, AXEL, LUKAS -> true;
            default -> false;
        };
    }
    public boolean isOrderMember() {
        return switch (this) {
            case GABRIEL, ELLEGAARD, MAGNUS, SOREN, IVOR -> true;
            default -> false;
        };
    }

    public static Optional<SpecialBuilderCharacter> fromKey(String value) {
        if (value == null) return Optional.empty();
        String normalized = value.strip().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        for (SpecialBuilderCharacter character : values()) {
            if (character.key().equals(normalized)
                    || character.name().toLowerCase(Locale.ROOT).equals(normalized)) return Optional.of(character);
        }
        return Optional.empty();
    }

    public static Optional<SpecialBuilderCharacter> fromDisplayName(String value) {
        if (value == null) return Optional.empty();
        for (SpecialBuilderCharacter character : values()) {
            if (character.displayName.equalsIgnoreCase(value.strip())) return Optional.of(character);
        }
        return Optional.empty();
    }
}
