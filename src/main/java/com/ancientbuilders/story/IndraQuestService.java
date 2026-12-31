package com.ancientbuilders.story;

import com.ancientbuilders.entity.AiravataEntity;
import com.ancientbuilders.entity.BuilderEntity;
import com.ancientbuilders.quest.QuestCatalog;
import com.ancientbuilders.quest.QuestEventType;
import com.ancientbuilders.quest.QuestProgressData;
import com.ancientbuilders.quest.QuestService;
import net.minecraft.server.level.ServerPlayer;
import com.ancientbuilders.simulation.SpecialBuilderCharacter;
import net.minecraft.server.level.ServerLevel;

/** Starts and advances Indra's authored, spoiler-neutral multi-stage questline. */
public final class IndraQuestService {
    private static final String[] QUESTS = {
            "indra_the_first_audience", "indra_the_three_realm_trial", "indra_the_final_measure"
    };

    private IndraQuestService() {}

    public static void onContact(ServerPlayer player, BuilderEntity builder) {
        if (builder == null || builder.getSpecialCharacter() != SpecialBuilderCharacter.INDRA) return;
        QuestProgressData progress = QuestProgressData.get(player.getServer());
        if (progress.find(player.getUUID(), QUESTS[0]).isEmpty()) {
            QuestService.start(player, QUESTS[0]);
        }
        QuestService.recordEvent(player, QuestEventType.BUILDER_CONTACT, "indra");
    }

    public static void tick(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.tickCount % 100 != 0) return;
        QuestProgressData progress = QuestProgressData.get(player.getServer());
        for (int i = 0; i < QUESTS.length - 1; i++) {
            var current = progress.find(player.getUUID(), QUESTS[i]).orElse(null);
            if (current != null && current.completed() && progress.find(player.getUUID(), QUESTS[i + 1]).isEmpty()) {
                QuestService.start(player, QUESTS[i + 1]);
            }
        }
        var first = progress.find(player.getUUID(), QUESTS[0]).orElse(null);
        var second = progress.find(player.getUUID(), QUESTS[1]).orElse(null);
        var third = progress.find(player.getUUID(), QUESTS[2]).orElse(null);
        if ((first == null || first.completed()) && (second == null || second.completed())
                && (third == null || third.completed())) return;
        ServerLevel level = player.serverLevel();
        boolean alreadyObserved = progress.find(player.getUUID(), QUESTS[0])
                .map(record -> record.stepIndex() > 1 || record.completed()).orElse(true)
                || progress.find(player.getUUID(), QUESTS[1])
                .map(record -> record.completed()).orElse(false);
        if (alreadyObserved) return;
        AiravataEntity airavata = level.getEntitiesOfClass(AiravataEntity.class,
                        player.getBoundingBox().inflate(18.0D), entity -> entity.isAlive() && player.hasLineOfSight(entity))
                .stream().min(java.util.Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        if (airavata != null) QuestService.recordEvent(player, QuestEventType.OBSERVATION, "airavata");
    }
}
