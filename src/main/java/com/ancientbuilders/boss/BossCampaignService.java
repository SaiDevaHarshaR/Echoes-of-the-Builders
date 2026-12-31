package com.ancientbuilders.boss;

import com.ancientbuilders.quest.QuestEventType;
import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Unlocks six authored encounter variants from validated exploration and society milestones. */
public final class BossCampaignService {
    private static final String STATE = "boss_campaign_state";

    private BossCampaignService() {}

    public static void trySpawnNext(ServerPlayer player, BlockPos puzzleCore) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String key = player.getUUID().toString();
        CompoundTag state = data.get(STATE, key).orElseGet(CompoundTag::new);
        if (state.getBoolean("pending")) return;
        int variant = state.getInt("nextVariant");
        if (variant < 0 || variant >= ModBossEntities.ALL.size() || !requirementsMet(player, variant)) return;

        var level = player.serverLevel();
        BossTrialArenaService.prepare(level, puzzleCore, variant);
        int[][] offsets = {{7, 0}, {-7, 0}, {0, 7}, {0, -7}};
        for (int[] offset : offsets) {
            BlockPos requested = puzzleCore.offset(offset[0], 0, offset[1]);
            BlockPos spawn = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, requested);
            if (!level.hasChunkAt(spawn) || !level.getBlockState(spawn.below()).blocksMotion()
                    || !level.getBlockState(spawn).getCollisionShape(level, spawn).isEmpty()) continue;
            UUID bossId = UUID.nameUUIDFromBytes((player.getUUID() + "|ancient_trial|" + variant)
                    .getBytes(StandardCharsets.UTF_8));
            if (level.getEntity(bossId) != null) {
                state.putBoolean("pending", true);
                state.putInt("pendingVariant", variant);
                state.putLong("pendingCore", puzzleCore.asLong());
                data.put(STATE, key, state);
                return;
            }
            AncientSentinelEntity boss = ModBossEntities.ALL.get(variant).get().create(level);
            if (boss == null) continue;
            boss.setUUID(bossId);
            boss.setVariant(variant);
            boss.setPersistenceRequired();
            boss.moveTo(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D,
                    player.getYRot(), 0.0F);
            if (!level.addFreshEntity(boss)) continue;
            state.putBoolean("pending", true);
            state.putInt("pendingVariant", variant);
            state.putLong("pendingCore", puzzleCore.asLong());
            state.putLong("spawnedAt", player.getServer().getTickCount());
            data.put(STATE, key, state);
            player.sendSystemMessage(Component.literal("A sealed ancient trial has answered the mechanism. A new encounter is nearby."));
            return;
        }
        player.sendSystemMessage(Component.literal("The mechanism is active, but the surrounding ground cannot hold the encounter. Try again from a clearer space."));
    }

    private static boolean requirementsMet(ServerPlayer player, int variant) {
        int puzzles = com.ancientbuilders.story.MainCampaignService.eventCount(player, QuestEventType.PUZZLE, "*");
        int nether = com.ancientbuilders.story.MainCampaignService.eventCount(player, QuestEventType.DIMENSION, "minecraft:the_nether");
        int end = com.ancientbuilders.story.MainCampaignService.eventCount(player, QuestEventType.DIMENSION, "minecraft:the_end");
        int anchors = com.ancientbuilders.story.MainCampaignService.eventCount(player, QuestEventType.MEMORY_ANCHOR, "*");
        int language = com.ancientbuilders.story.MainCampaignService.eventCount(player, QuestEventType.LANGUAGE_LEARNED, "*");
        int contacts = com.ancientbuilders.story.MainCampaignService.eventCount(player, QuestEventType.BUILDER_CONTACT, "*");
        int ruins = com.ancientbuilders.story.MainCampaignService.eventCount(player, QuestEventType.DISCOVERY, "ancient_ruin");
        int events = com.ancientbuilders.story.MainCampaignService.eventCount(player, QuestEventType.WORLD_EVENT, "*");
        int research = com.ancientbuilders.story.MainCampaignService.eventCount(player, QuestEventType.RESEARCH, "*");
        int diplomacy = com.ancientbuilders.story.MainCampaignService.eventCount(player, QuestEventType.DIPLOMACY, "positive");
        return switch (variant) {
            case 0 -> puzzles >= 1;
            case 1 -> nether >= 1 && research >= 3;
            case 2 -> anchors >= 1 && language >= 1;
            case 3 -> contacts >= 3 && ruins >= 2;
            case 4 -> end >= 1 && events >= 1;
            case 5 -> research >= 10 && diplomacy >= 2;
            default -> false;
        };
    }

    /** Called only after a campaign encounter is resolved by combat or negotiation. */
    public static void recordResolution(ServerPlayer player, int variant, boolean peaceful) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String key = player.getUUID().toString();
        CompoundTag state = data.get(STATE, key).orElseGet(CompoundTag::new);
        if (!state.getBoolean("pending") || state.getInt("pendingVariant") != variant) return;
        state.putBoolean("pending", false);
        state.putInt("nextVariant", Math.min(ModBossEntities.ALL.size(), variant + 1));
        state.putInt("resolvedCount", Math.min(ModBossEntities.ALL.size(), state.getInt("resolvedCount") + 1));
        state.putInt("lastResolution", variant);
        state.putBoolean("lastResolutionPeaceful", peaceful);
        state.putLong("lastResolvedAt", player.getServer().getTickCount());
        data.put(STATE, key, state);
        player.sendSystemMessage(Component.literal("The trial's record has been preserved. Further encounters depend on what you discover next."));
    }
}
