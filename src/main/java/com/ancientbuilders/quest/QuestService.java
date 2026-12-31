package com.ancientbuilders.quest;

import com.ancientbuilders.data.SpecialBuilderWorldData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;

/** Command/UI-neutral quest progression service. Only validated server events advance objectives. */
public final class QuestService {
    private QuestService() {}

    public static int list(ServerPlayer player) {
        QuestProgressData data = QuestProgressData.get(player.getServer());
        player.sendSystemMessage(Component.literal("--- Adventure Journal ---"));
        for (QuestDefinition definition : QuestCatalog.all()) {
            QuestProgressRecord state = data.find(player.getUUID(), definition.id()).orElse(null);
            String status = state == null ? "available" : state.completed() ? "completed"
                    : "in progress (" + (state.stepIndex() + 1) + "/" + definition.objectives().size() + ")";
            player.sendSystemMessage(Component.literal(definition.id() + " — " + definition.title() + " [" + status + "]"));
        }
        return QuestCatalog.all().size();
    }

    public static int start(ServerPlayer player, String id) {
        QuestDefinition definition = QuestCatalog.find(id.toLowerCase(Locale.ROOT)).orElse(null);
        if (definition == null) {
            player.sendSystemMessage(Component.literal("Unknown quest. Use /ancientbuilders quest list."));
            return 0;
        }
        QuestProgressData data = QuestProgressData.get(player.getServer());
        QuestProgressRecord existing = data.find(player.getUUID(), definition.id()).orElse(null);
        if (existing != null) {
            player.sendSystemMessage(Component.literal(existing.completed()
                    ? "That journal entry is already complete."
                    : "That journal entry is already active."));
            return 0;
        }
        if (!data.start(player.getUUID(), definition.id(), player.getServer().getTickCount())) {
            player.sendSystemMessage(Component.literal("The quest journal is full."));
            return 0;
        }
        player.sendSystemMessage(Component.literal("Started: " + definition.title()));
        player.sendSystemMessage(Component.literal("Objective: " + definition.objectives().get(0).description()));
        return 1;
    }

    public static void recordEvent(ServerPlayer player, QuestEventType eventType, String target) {
        com.ancientbuilders.story.MainCampaignService.recordEvent(player, eventType, target);
        com.ancientbuilders.story.SideStoryService.onEvent(player, eventType, target);
        QuestProgressData data = QuestProgressData.get(player.getServer());
        long tick = player.getServer().getTickCount();
        for (QuestDefinition definition : QuestCatalog.all()) {
            QuestProgressRecord state = data.find(player.getUUID(), definition.id()).orElse(null);
            if (state == null || state.completed() || state.stepIndex() >= definition.objectives().size()) continue;
            QuestObjective objective = definition.objectives().get(state.stepIndex());
            if (!objective.accepts(eventType, target)) continue;

            QuestProgressRecord updated = data.advance(player.getUUID(), definition, tick).orElse(null);
            if (updated == null) continue;
            if (updated.completed()) {
                SpecialBuilderWorldData.get(player.getServer()).adjustConduct(player.getUUID(), 4);
                player.giveExperiencePoints(definition.rewardExperience());
                com.ancientbuilders.progression.AbilityService.grantPoint(player, 1);
                player.sendSystemMessage(Component.literal("Journal completed: " + definition.title()
                        + " (" + definition.rewardExperience() + " XP)"));
            } else {
                QuestObjective next = definition.objectives().get(updated.stepIndex());
                player.sendSystemMessage(Component.literal("Journal updated: " + next.description()));
            }
        }
    }
}
