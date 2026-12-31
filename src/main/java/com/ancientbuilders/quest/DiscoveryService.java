package com.ancientbuilders.quest;

import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.data.SpecialBuilderWorldData;
import com.ancientbuilders.data.model.AdventureJournalEntry;
import com.ancientbuilders.data.model.DiscoveryRecord;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class DiscoveryService {
    private DiscoveryService() {}

    public static boolean record(ServerPlayer player, String key, BlockPos position) {
        String safeKey = key == null ? "" : key.strip().toLowerCase(java.util.Locale.ROOT);
        if (!safeKey.matches("[a-z0-9_:-]{2,96}")) return false;
        String dimension = player.serverLevel().dimension().location().toString();
        BuilderWorldData data = BuilderWorldData.get(player.getServer());
        if (data.hasDiscovery(safeKey, dimension, position.getX(), position.getY(), position.getZ())) {
            player.sendSystemMessage(Component.literal("This discovery is already in your world journal."));
            return false;
        }
        long tick = player.getServer().getTickCount();
        data.addDiscovery(DiscoveryRecord.create(safeKey, dimension,
                position.getX(), position.getY(), position.getZ(), tick));
        data.appendJournalEntry(AdventureJournalEntry.create("discovery", safeKey,
                "A discovery was recorded.", dimension, tick));
        SpecialBuilderWorldData.get(player.getServer()).adjustConduct(player.getUUID(), 1);
        QuestService.recordEvent(player, QuestEventType.DISCOVERY, safeKey);
        com.ancientbuilders.civilization.CivilizationExpansionService.recordDiscovery(player, safeKey);
        player.sendSystemMessage(Component.literal("Discovery recorded: " + safeKey));
        return true;
    }
}
