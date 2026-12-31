package com.ancientbuilders.story;

import com.ancientbuilders.entity.BuilderEntity;
import com.ancientbuilders.entity.ModEntityTypes;
import com.ancientbuilders.simulation.BuilderAlignment;
import com.ancientbuilders.simulation.SpecialBuilderCharacter;
import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.Locale;
import java.util.UUID;

/** Campaign-gated, persistent Herobrine/Dreadlord war state. AI never decides player permissions. */
public final class FinalWarService {
    private static final String RECORD = "final_war";

    private FinalWarService() {}

    /** Called only after the complete main campaign has recorded its ending. */
    public static void unlockAndStart(ServerPlayer player) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        long worldDay = Math.floorDiv(player.getServer().overworld().getDayTime(), 24_000L);
        WarFactionLedgerService.initialize(data, player.getServer().overworld().getSeed(), worldDay);
        String key = player.getUUID().toString();
        CompoundTag state = data.get(RECORD, key).orElseGet(CompoundTag::new);
        boolean newlyUnlocked = !state.getBoolean("unlocked");
        if (newlyUnlocked) {
            state.putBoolean("unlocked", true);
            state.putLong("unlockedAt", player.serverLevel().getGameTime());
            state.putString("dimension", player.serverLevel().dimension().location().toString());
            data.put(RECORD, key, state);
            player.sendSystemMessage(Component.literal(
                    "A distant conflict has entered the world's open history. Your involvement is entirely yours to choose."));
        }
        // The campaign scheduler re-enters this method every in-game second after the ending.
        // Spawn once on the unlock edge; the low-frequency tick handles any later retry.
        if (newlyUnlocked && !state.getBoolean("battleSpawned")) {
            trySpawnBattle(player, data, state);
        }
    }

    /** Low-frequency retry and persistent Dreadlord return scheduler. */
    public static void tick(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.tickCount % 100 != 0) return;
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String key = player.getUUID().toString();
        CompoundTag state = data.get(RECORD, key).orElse(null);
        if (state == null || !state.getBoolean("unlocked")) return;
        WarFactionLedgerService.simulateIfDue(data, Math.floorDiv(player.getServer().overworld().getDayTime(), 24_000L));

        if (!state.getBoolean("battleSpawned")) {
            trySpawnBattle(player, data, state);
            return;
        }

        long returnAt = state.getLong("dreadlordReturnAt");
        if (returnAt > 0L) {
            // The war's clock and actors stay in the dimension where the Dreadlord was defeated,
            // even if the player has since travelled to another realm.
            ServerLevel warLevel = resolveLevel(player, state.getString("dreadlordReturnDimension"));
            if (warLevel == null || warLevel.getGameTime() < returnAt) return;
            UUID oldDreadlord = readUuid(state, "dreadlordId");
            Entity stillPresent = oldDreadlord == null ? null : warLevel.getEntity(oldDreadlord);
            if (stillPresent == null || !stillPresent.isAlive()) {
                UUID herobrineId = readUuid(state, "herobrineId");
                Entity rival = herobrineId == null ? null : warLevel.getEntity(herobrineId);
                BlockPos returnAnchor = rival != null ? rival.blockPosition()
                        : new BlockPos(state.getInt("dreadlordDeathX"), state.getInt("dreadlordDeathY"),
                                state.getInt("dreadlordDeathZ"));
                UUID returnedId = spawnReturningDreadlord(warLevel, herobrineId, rival, returnAnchor);
                if (returnedId != null) {
                    state.putUUID("dreadlordId", returnedId);
                    state.putLong("dreadlordReturnAt", 0L);
                    state.putBoolean("dreadlordReturned", true);
                    data.put(RECORD, key, state);
                    player.sendSystemMessage(Component.literal(
                            "Reports of the Dreadlord's return have reached you."));
                }
            } else {
                state.putLong("dreadlordReturnAt", 0L);
                data.put(RECORD, key, state);
            }
        }
    }

    private static boolean trySpawnBattle(ServerPlayer player, LivingSocietyData data, CompoundTag state) {
        ServerLevel level = player.serverLevel();
        BlockPos anchor = player.blockPosition();

        // Reuse a canon character already present in the world instead of creating a duplicate.
        BuilderEntity herobrine = findExisting(level, SpecialBuilderCharacter.HEROBRINE, anchor, 160.0D);
        BuilderEntity dreadlord = findExisting(level, SpecialBuilderCharacter.DREADLORD, anchor, 160.0D);
        boolean newHerobrine = herobrine == null;
        boolean newDreadlord = dreadlord == null;

        if (newHerobrine) {
            BlockPos heroPos = findBattlePosition(level, anchor.offset(-7, 0, -2));
            if (heroPos == null) return markSpawnPending(player, data, state);
            herobrine = createWarLeader(level, SpecialBuilderCharacter.HEROBRINE, heroPos);
            if (herobrine == null) return markSpawnPending(player, data, state);
        }
        if (newDreadlord) {
            BlockPos dreadPos = findBattlePosition(level, anchor.offset(7, 0, 2));
            if (dreadPos == null) {
                if (newHerobrine) herobrine.discard();
                return markSpawnPending(player, data, state);
            }
            dreadlord = createWarLeader(level, SpecialBuilderCharacter.DREADLORD, dreadPos);
            if (dreadlord == null) {
                if (newHerobrine) herobrine.discard();
                return markSpawnPending(player, data, state);
            }
        }

        herobrine.setWarOpponent(dreadlord.getUUID());
        dreadlord.setWarOpponent(herobrine.getUUID());
        if (newHerobrine && !level.addFreshEntity(herobrine)) {
            herobrine.discard();
            if (newDreadlord) dreadlord.discard();
            return markSpawnPending(player, data, state);
        }
        if (newDreadlord && !level.addFreshEntity(dreadlord)) {
            dreadlord.discard();
            return markSpawnPending(player, data, state);
        }

        state.putBoolean("battleSpawned", true);
        state.putBoolean("spawnPending", false);
        state.putUUID("herobrineId", herobrine.getUUID());
        state.putUUID("dreadlordId", dreadlord.getUUID());
        state.putLong("battleStartedAt", level.getGameTime());
        state.putString("dimension", level.dimension().location().toString());
        state.putInt("herobrineX", herobrine.blockPosition().getX());
        state.putInt("herobrineY", herobrine.blockPosition().getY());
        state.putInt("herobrineZ", herobrine.blockPosition().getZ());
        data.put(RECORD, player.getUUID().toString(), state);
        player.sendSystemMessage(Component.literal(
                "The Herobrine–Dreadlord conflict is now active nearby. You may choose a side, remain neutral, spy, or simply watch."));
        return true;
    }

    private static boolean markSpawnPending(ServerPlayer player, LivingSocietyData data, CompoundTag state) {
        state.putBoolean("spawnPending", true);
        data.put(RECORD, player.getUUID().toString(), state);
        return false;
    }

    private static BuilderEntity findExisting(ServerLevel level, SpecialBuilderCharacter character,
                                               BlockPos anchor, double radius) {
        AABB bounds = new AABB(anchor).inflate(radius);
        return level.getEntitiesOfClass(BuilderEntity.class, bounds,
                        entity -> entity.isAlive() && entity.getSpecialCharacter() == character)
                .stream().min(Comparator.comparingDouble(entity -> entity.distanceToSqr(anchor.getX(), anchor.getY(), anchor.getZ())))
                .orElse(null);
    }

    private static BuilderEntity createWarLeader(ServerLevel level, SpecialBuilderCharacter character,
                                                  BlockPos position) {
        BuilderEntity entity = ModEntityTypes.ANCIENT_BUILDER.get().create(level);
        if (entity == null) return null;
        entity.setSpecialCharacter(character, BuilderAlignment.NEUTRAL);
        entity.setPersistenceRequired();
        entity.setCustomNameVisible(true);
        entity.moveTo(position.getX() + 0.5D, position.getY(), position.getZ() + 0.5D,
                0.0F, 0.0F);
        if (!level.noCollision(entity)) {
            entity.discard();
            return null;
        }
        return entity;
    }

    private static BlockPos findBattlePosition(ServerLevel level, BlockPos candidate) {
        // Try the requested position and nearby offsets without deliberately loading distant chunks.
        int[][] offsets = {{0, 0}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}, {3, 3}, {-3, -3}};
        for (int[] offset : offsets) {
            BlockPos column = candidate.offset(offset[0], 0, offset[1]);
            if (!level.hasChunkAt(column)) continue;
            BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
            BlockPos feet = surface;
            if (feet.getY() <= level.getMinBuildHeight() || feet.getY() >= level.getMaxBuildHeight() - 2) continue;
            if (!level.getFluidState(feet).isEmpty() || !level.getFluidState(feet.above()).isEmpty()) continue;
            if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) continue;
            if (!level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) continue;
            if (!level.getBlockState(feet.below()).blocksMotion()) continue;
            return feet;
        }
        return null;
    }

    private static UUID spawnReturningDreadlord(ServerLevel level, UUID herobrineId,
                                                   Entity rival, BlockPos anchor) {
        BuilderEntity returning = findExisting(level, SpecialBuilderCharacter.DREADLORD,
                anchor, 160.0D);
        if (returning == null) {
            BlockPos position = findBattlePosition(level, anchor.offset(5, 0, 5));
            if (position == null) return null;
            returning = createWarLeader(level, SpecialBuilderCharacter.DREADLORD, position);
            if (returning == null || !level.addFreshEntity(returning)) {
                if (returning != null) returning.discard();
                return null;
            }
        } else {
            returning.setSpecialCharacter(SpecialBuilderCharacter.DREADLORD, BuilderAlignment.NEUTRAL);
            returning.setPersistenceRequired();
            returning.setCustomNameVisible(true);
        }
        if (rival instanceof BuilderEntity builder && builder.isAlive()) {
            returning.setWarOpponent(builder.getUUID());
            builder.setWarOpponent(returning.getUUID());
        } else if (herobrineId != null) {
            returning.setWarOpponent(herobrineId);
        }
        return returning.getUUID();
    }

    /** Records a Dreadlord defeat against the correct player's persistent encounter. */
    public static void onNamedCharacterDeath(BuilderEntity builder, ServerLevel level) {
        if (builder.getSpecialCharacter() != SpecialBuilderCharacter.DREADLORD) return;
        LivingSocietyData data = LivingSocietyData.get(level.getServer());
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            String key = player.getUUID().toString();
            CompoundTag state = data.get(RECORD, key).orElse(null);
            if (state == null || !state.getBoolean("battleSpawned")) continue;
            UUID dreadlordId = readUuid(state, "dreadlordId");
            if (dreadlordId == null || !dreadlordId.equals(builder.getUUID())) continue;
            state.putLong("dreadlordReturnAt", FinalWarPolicy.returnAt(level.getGameTime()));
            state.putString("dreadlordReturnDimension", level.dimension().location().toString());
            state.putInt("dreadlordDeathX", builder.blockPosition().getX());
            state.putInt("dreadlordDeathY", builder.blockPosition().getY());
            state.putInt("dreadlordDeathZ", builder.blockPosition().getZ());
            data.put(RECORD, key, state);
        }
    }

    public static int choose(ServerPlayer player, String rawChoice) {
        String choice = rawChoice == null ? "" : rawChoice.strip().toLowerCase(Locale.ROOT);
        boolean valid = FinalWarPolicy.validChoice(choice);
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String key = player.getUUID().toString();
        CompoundTag state = data.get(RECORD, key).orElse(null);
        if (state == null || !state.getBoolean("unlocked")) {
            player.sendSystemMessage(Component.literal("The final war has not yet been unlocked by the main campaign."));
            return 0;
        }
        if (!valid) {
            player.sendSystemMessage(Component.literal(
                    "Choose herobrine, dreadlord, neutral, spy, observe, or independent."));
            return 0;
        }
        state.putString("choice", choice);
        data.put(RECORD, key, state);
        player.sendSystemMessage(Component.literal("Your final-war stance is now: " + choice + "."));
        return 1;
    }

    public static int influence(ServerPlayer player, String rawFaction) {
        String faction = rawFaction == null ? "" : rawFaction.strip().toLowerCase(Locale.ROOT);
        if (!faction.equals("herobrine") && !faction.equals("dreadlord")) {
            player.sendSystemMessage(Component.literal("Influence must name herobrine or dreadlord."));
            return 0;
        }
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String key = player.getUUID().toString();
        CompoundTag state = data.get(RECORD, key).orElse(null);
        if (state == null || !state.getBoolean("unlocked")) {
            player.sendSystemMessage(Component.literal("The final war has not yet been unlocked by the main campaign."));
            return 0;
        }
        long now = player.serverLevel().getGameTime();
        long last = state.getLong("lastInfluenceAt");
        if (now - last < 1_200L) {
            player.sendSystemMessage(Component.literal("The conflict needs time to respond before you influence it again."));
            return 0;
        }
        String keyName = faction.equals("herobrine") ? "herobrineInfluence" : "dreadlordInfluence";
        state.putInt(keyName, FinalWarPolicy.addInfluence(state.getInt(keyName)));
        state.putLong("lastInfluenceAt", now);
        data.put(RECORD, key, state);
        player.sendSystemMessage(Component.literal("You quietly shifted the balance of influence toward " + faction + "."));
        return 1;
    }

    public static boolean shouldAttackPlayer(BuilderEntity combatant, ServerPlayer player) {
        if (combatant == null || player == null || !combatant.isWarCombatant()) return false;
        String choice = LivingSocietyData.get(player.getServer())
                .get(RECORD, player.getUUID().toString())
                .map(record -> record.getString("choice")).orElse("");
        return FinalWarPolicy.shouldAttackPlayer(combatant.getSpecialCharacter(), choice);
    }

    /** Shows all saved divisions and the generated named command staff for one faction. */
    public static int inspectFaction(ServerPlayer player, String rawFaction) {
        String factionId = rawFaction == null ? "" : rawFaction.strip().toLowerCase(Locale.ROOT);
        if (!factionId.equals("herobrine") && !factionId.equals("dreadlord")) {
            player.sendSystemMessage(Component.literal("Inspect herobrine or dreadlord."));
            return 0;
        }
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        if (!data.contains("war_faction", factionId)) {
            player.sendSystemMessage(Component.literal("The final-war factions have not yet mobilised."));
            return 0;
        }
        CompoundTag record = data.get("war_faction", factionId).orElseThrow();
        player.sendSystemMessage(Component.literal("--- " + record.getString("name") + " ---"));
        player.sendSystemMessage(Component.literal("Headquarters: " + record.getString("headquartersType")
                + " | food: " + record.getInt("food") + " | iron: " + record.getInt("iron")
                + " | coin: " + record.getInt("coin")));
        net.minecraft.nbt.ListTag divisions = record.getList("divisions", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < divisions.size(); i++) {
            CompoundTag division = divisions.getCompound(i);
            player.sendSystemMessage(Component.literal("Division — " + division.getString("name")
                    + ": " + division.getInt("troops") + " " + division.getString("troopType")
                    + " | morale " + division.getInt("morale")));
        }
        net.minecraft.nbt.ListTag generals = record.getList("generals", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < generals.size(); i++) {
            CompoundTag general = generals.getCompound(i);
            player.sendSystemMessage(Component.literal("General — " + general.getString("name")
                    + " (" + general.getString("role") + "): " + general.getString("temperament")
                    + " | specialty " + general.getString("specialty")
                    + " | loyalty " + general.getInt("loyalty") + "/100"));
        }
        return 1;
    }

    public static int showStatus(ServerPlayer player) {
        CompoundTag state = LivingSocietyData.get(player.getServer())
                .get(RECORD, player.getUUID().toString()).orElse(null);
        if (state == null || !state.getBoolean("unlocked")) {
            player.sendSystemMessage(Component.literal("Final war: locked. Complete the full main campaign first."));
            return 0;
        }
        player.sendSystemMessage(Component.literal("--- Final War ---"));
        player.sendSystemMessage(Component.literal("Battle active: " + state.getBoolean("battleSpawned")));
        player.sendSystemMessage(Component.literal("Your stance: "
                + (state.getString("choice").isBlank() ? "observe (default)" : state.getString("choice"))));
        player.sendSystemMessage(Component.literal("Quiet influence — Herobrine: "
                + state.getInt("herobrineInfluence") + " | Dreadlord: " + state.getInt("dreadlordInfluence")));
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        player.sendSystemMessage(Component.literal(WarFactionLedgerService.summary(data, "herobrine")));
        player.sendSystemMessage(Component.literal(WarFactionLedgerService.summary(data, "dreadlord")));
        if (state.getLong("dreadlordReturnAt") > 0L) {
            player.sendSystemMessage(Component.literal("The Dreadlord is expected to return after the scheduled interval."));
        }
        return 1;
    }

    private static ServerLevel resolveLevel(ServerPlayer player, String dimensionId) {
        ResourceLocation location = ResourceLocation.tryParse(dimensionId);
        if (location == null) return null;
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, location);
        return player.getServer().getLevel(key);
    }

    private static UUID readUuid(CompoundTag state, String key) {
        return state.hasUUID(key) ? state.getUUID(key) : null;
    }
}
