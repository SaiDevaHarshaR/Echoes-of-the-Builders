package com.ancientbuilders.entity;

import com.ancientbuilders.data.SpecialBuilderWorldData;
import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.data.model.AdventureJournalEntry;
import com.ancientbuilders.simulation.BuilderAlignment;
import com.ancientbuilders.simulation.SpecialBuilderCharacter;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Rare, one-time-per-player-per-world encounters for named Builder figures. */
public final class SpecialBuilderEncounterService {
    private SpecialBuilderEncounterService() {}

    public static void tryRandomEncounter(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        SpecialBuilderWorldData data = SpecialBuilderWorldData.get(level.getServer());

        for (SpecialBuilderCharacter character : SpecialBuilderCharacter.values()) {
            if (!character.randomlyEncounterable()) continue;
            if (data.hasEncountered(player.getUUID(), character)) continue;
            if (character == SpecialBuilderCharacter.PRE_HEROBRINE
                    && !data.preHerobrineEligible(player.getUUID())) continue;
            if (player.getRandom().nextFloat() >= character.encounterChance()) continue;

            BuilderAlignment alignment = data.alignmentFor(player.getUUID(), character);
            if (spawnNearPlayer(player, character, alignment)) {
                data.markEncountered(player.getUUID(), character);
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "A distant figure has appeared. Something about this encounter feels unusual."));
                return; // At most one rare figure can appear during a single encounter roll.
            }
        }
    }

    public static boolean spawnNearPlayer(ServerPlayer player, SpecialBuilderCharacter character,
                                          BuilderAlignment alignment) {
        ServerLevel level = player.serverLevel();
        BuilderEntity entity = ModEntityTypes.ANCIENT_BUILDER.get().create(level);
        if (entity == null) return false;
        entity.setSpecialCharacter(character, alignment);
        entity.setPersistenceRequired();

        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = player.getRandom().nextDouble() * Math.PI * 2.0D;
            int distance = 16 + player.getRandom().nextInt(17);
            int x = player.blockPosition().getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = player.blockPosition().getZ() + (int) Math.round(Math.sin(angle) * distance);
            BlockPos safePosition = findSafePosition(level, x, player.blockPosition().getY(), z);
            if (safePosition == null) continue;

            entity.moveTo(x + 0.5D, safePosition.getY(), z + 0.5D, player.getYRot() + 180.0F, 0.0F);
            if (!level.noCollision(entity)) continue;
            if (player.distanceToSqr(entity) < 12.0D * 12.0D) continue;
            if (!level.getWorldBorder().isWithinBounds(entity.blockPosition())) continue;
            boolean added = level.addFreshEntity(entity);
            if (!added) {
                entity.discard();
                return false;
            }
            if (character == SpecialBuilderCharacter.INDRA) {
                AiravataSpawnService.spawnForIndra(entity);
            }
            if (character == SpecialBuilderCharacter.JESSE) {
                StoryModeGroupSpawnService.spawnForJesse(entity);
                ReubenSpawnService.spawnForJesse(entity);
            }
            long tick = level.getServer().getTickCount();
            BuilderWorldData.get(level.getServer()).appendJournalEntry(AdventureJournalEntry.create(
                    "special_builder", character.key(), "An unusual Ancient Builder figure appeared.",
                    level.dimension().location().toString(), tick));
            return true;
        }
        entity.discard();
        return false;
    }

    /** Search near the player's current elevation so Nether encounters do not accidentally spawn on the roof. */
    private static BlockPos findSafePosition(ServerLevel level, int x, int playerY, int z) {
        int[] offsets = {0, 1, -1, 2, -2, 3, -3, 4, -4, 5, -5, 6, -6, 7, -7, 8, -8};
        for (int offset : offsets) {
            int y = playerY + offset;
            if (y <= level.getMinBuildHeight() || y >= level.getMaxBuildHeight() - 2) continue;
            BlockPos feet = new BlockPos(x, y, z);
            BlockPos head = feet.above();
            BlockPos floor = feet.below();
            if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) continue;
            if (!level.getBlockState(head).getCollisionShape(level, head).isEmpty()) continue;
            if (!level.getFluidState(feet).isEmpty() || !level.getFluidState(head).isEmpty()) continue;
            if (!level.getBlockState(floor).blocksMotion()) continue;
            return feet;
        }
        return null;
    }
}
