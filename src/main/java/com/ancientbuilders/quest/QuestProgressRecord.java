package com.ancientbuilders.quest;

import java.util.UUID;

public record QuestProgressRecord(UUID playerId, String questId, int stepIndex,
                                  boolean completed, long startedTick, long updatedTick) {
    public QuestProgressRecord {
        if (playerId == null) throw new IllegalArgumentException("playerId is required");
        if (questId == null || questId.isBlank()) throw new IllegalArgumentException("questId is required");
        stepIndex = Math.max(0, stepIndex);
        startedTick = Math.max(0L, startedTick);
        updatedTick = Math.max(startedTick, updatedTick);
    }

    public QuestProgressRecord advance(int objectiveCount, long tick) {
        int next = Math.min(objectiveCount, stepIndex + 1);
        return new QuestProgressRecord(playerId, questId, next, next >= objectiveCount,
                startedTick, Math.max(startedTick, tick));
    }
}
