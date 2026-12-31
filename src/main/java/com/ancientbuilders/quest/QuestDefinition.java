package com.ancientbuilders.quest;

import java.util.List;

public record QuestDefinition(String id, String title, String description,
                              List<QuestObjective> objectives, int rewardExperience) {
    public QuestDefinition {
        if (id == null || !id.matches("[a-z0-9_]{2,48}")) throw new IllegalArgumentException("invalid quest id");
        title = title == null ? id : title;
        description = description == null ? "" : description;
        objectives = List.copyOf(objectives == null ? List.of() : objectives);
        if (objectives.isEmpty()) throw new IllegalArgumentException("quest needs at least one objective");
        rewardExperience = Math.max(0, Math.min(1_000, rewardExperience));
    }
}
