package com.ancientbuilders.data.model;

import java.util.UUID;

/** Undirected relationship edge between two participants (Builder or player). Values are clamped to [-100, 100]. */
public record RelationshipRecord(UUID firstParticipantId, UUID secondParticipantId,
                                 int affinity, int trust, String relationshipType,
                                 long lastInteractionTick) {
    public RelationshipRecord {
        if (firstParticipantId.compareTo(secondParticipantId) > 0) {
            UUID swap = firstParticipantId;
            firstParticipantId = secondParticipantId;
            secondParticipantId = swap;
        }
        affinity = clamp(affinity);
        trust = clamp(trust);
        relationshipType = relationshipType == null ? "known" : relationshipType.strip();
        if (relationshipType.length() > 48) relationshipType = relationshipType.substring(0, 48);
    }

    public String key() {
        return firstParticipantId + ":" + secondParticipantId;
    }

    private static int clamp(int value) {
        return Math.max(-100, Math.min(100, value));
    }
}
