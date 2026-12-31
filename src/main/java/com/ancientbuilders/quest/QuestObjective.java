package com.ancientbuilders.quest;

public record QuestObjective(QuestEventType type, String target, String description) {
    public QuestObjective {
        if (type == null) throw new IllegalArgumentException("type is required");
        target = target == null || target.isBlank() ? "*" : target.strip();
        description = description == null ? "Complete the next objective." : description.strip();
    }

    public boolean accepts(QuestEventType eventType, String eventTarget) {
        return type == eventType && (target.equals("*") || target.equalsIgnoreCase(eventTarget));
    }
}
