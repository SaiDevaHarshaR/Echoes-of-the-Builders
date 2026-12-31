package com.ancientbuilders.civilization;

import com.ancientbuilders.entity.BuilderEntity;
import com.ancientbuilders.entity.ModEntityTypes;
import com.ancientbuilders.simulation.BuilderIdentity;
import com.ancientbuilders.simulation.BuilderOccupation;
import com.ancientbuilders.society.LivingSocietyData;
import com.ancientbuilders.worldgen.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.entity.Entity;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Activates a bounded population when a generated civilization city is first approached. */
public final class CivilizationSettlementService {
    private static final String SETTLEMENT = "civilization_settlement";
    private static final String SCAN = "civilization_settlement_scan";
    private static final int SCAN_RADIUS = 60;
    private static final int RESIDENTS_PER_CITY = 8;
    // Two residents per household, positioned in the yards of three homes.
    private static final int[][] RESIDENT_OFFSETS = {
            {-15, -18}, {15, -18}, {-15, 12}, {15, 12},
            {-21, -9}, {21, -9}, {-21, 3}, {21, 3}
    };

    private CivilizationSettlementService() {}

    /** Called on a slow per-player schedule; it scans only the immediately surrounding surface. */
    public static void tickPlayer(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        long now = player.getServer().getTickCount();
        String playerKey = player.getUUID().toString();
        if (data.hasRecent(SCAN, playerKey, now, 600L)) return;
        CompoundTag scan = new CompoundTag();
        scan.putLong("tick", now);
        data.put(SCAN, playerKey, scan);

        int px = player.blockPosition().getX();
        int pz = player.blockPosition().getZ();
        for (int x = px - SCAN_RADIUS; x <= px + SCAN_RADIUS; x++) {
            for (int z = pz - SCAN_RADIUS; z <= pz + SCAN_RADIUS; z++) {
                BlockPos sample = new BlockPos(x, level.getMinBuildHeight(), z);
                BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sample);
                BlockPos marker = surface.below();
                if (!level.getBlockState(marker).is(ModBlocks.ANCIENT_MARKER.get())) continue;
                activateIfCity(level, marker, data, player);
            }
        }
    }

    private static void activateIfCity(ServerLevel level, BlockPos towerMarker, LivingSocietyData data, ServerPlayer visitor) {
        int markerY = towerMarker.getY();
        for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
                int centerX = towerMarker.getX() - sx * 24;
                int centerZ = towerMarker.getZ() - sz * 24;
                int floorY = markerY - 8;
                BlockPos anchor = new BlockPos(centerX, floorY + 1, centerZ);
                if (!level.getBlockState(anchor).is(ModBlocks.BUILDER_MEMORY_ANCHOR.get())) continue;
                boolean completeRing = true;
                for (int otherX : new int[]{-1, 1}) {
                    for (int otherZ : new int[]{-1, 1}) {
                        BlockPos other = new BlockPos(centerX + otherX * 24, markerY, centerZ + otherZ * 24);
                        if (!level.getBlockState(other).is(ModBlocks.ANCIENT_MARKER.get())) completeRing = false;
                    }
                }
                if (!completeRing) continue;
                spawnSettlement(level, new BlockPos(centerX, floorY, centerZ), data, visitor);
                return;
            }
        }
    }

    private static void spawnSettlement(ServerLevel level, BlockPos center, LivingSocietyData data, ServerPlayer visitor) {
        String dimension = level.dimension().location().toString();
        String key = dimension + "|" + center.getX() + "|" + center.getY() + "|" + center.getZ();
        CompoundTag record = data.get(SETTLEMENT, key).orElseGet(CompoundTag::new);
        if (record.getBoolean("populationSpawned")) return;

        UUID settlementId = UUID.nameUUIDFromBytes((level.getServer().overworld().getSeed() + "|" + key)
                .getBytes(StandardCharsets.UTF_8));
        ListTag residentIds = record.getList("residentIds", net.minecraft.nbt.Tag.TAG_COMPOUND);
        Set<String> residentIdSet = new HashSet<>();
        for (int index = 0; index < residentIds.size(); index++) {
            CompoundTag oldMember = residentIds.getCompound(index);
            if (oldMember.hasUUID("id")) residentIdSet.add(oldMember.getUUID("id").toString());
        }
        int spawned = 0;
        for (int i = 0; i < RESIDENT_OFFSETS.length; i++) {
            int dx = RESIDENT_OFFSETS[i][0];
            int dz = RESIDENT_OFFSETS[i][1];
            BlockPos spawn = center.offset(dx, 1, dz);
            if (!level.hasChunkAt(spawn) || !level.getBlockState(spawn.below()).blocksMotion()
                    || !level.getFluidState(spawn).isEmpty()
                    || !level.getBlockState(spawn).getCollisionShape(level, spawn).isEmpty()) continue;

            UUID builderId = UUID.nameUUIDFromBytes((settlementId + "|resident|" + i)
                    .getBytes(StandardCharsets.UTF_8));
            Entity alreadyPresent = level.getEntity(builderId);
            if (alreadyPresent instanceof BuilderEntity existingBuilder) {
                addResidentRecord(residentIds, residentIdSet, builderId, existingBuilder.getOccupation().name());
                spawned++;
                continue;
            }
            BuilderEntity resident = ModEntityTypes.BUILDER.get().create(level);
            if (resident == null) continue;
            resident.setUUID(builderId);
            resident.setProfileLabel(BuilderIdentity.generatedName(builderId));
            UUID household = UUID.nameUUIDFromBytes((settlementId + "|household|" + (i / 2))
                    .getBytes(StandardCharsets.UTF_8));
            BuilderOccupation occupation = BuilderOccupation.generatedFor(builderId, resident.getPersonality());
            resident.initializeSociety(household, spawn, occupation);
            resident.moveTo(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D,
                    Math.floorMod(builderId.hashCode(), 360), 0.0F);
            if (level.addFreshEntity(resident)) {
                addResidentRecord(residentIds, residentIdSet, builderId, resident.getOccupation().name());
                spawned++;
            }
        }

        if (spawned == 0) return;
        record.putUUID("id", settlementId);
        record.putString("dimension", dimension);
        record.putLong("center", center.asLong());
        record.putString("faction", factionFor(dimension, center));
        record.putString("status", spawned == RESIDENT_OFFSETS.length ? "inhabited" : "being_populated");
        record.putInt("districts", 8);
        record.putInt("residentCount", spawned);
        record.put("residentIds", residentIds);
        record.putBoolean("populationSpawned", spawned == RESIDENTS_PER_CITY);
        if (!record.contains("firstVisitedTick")) record.putLong("firstVisitedTick", level.getServer().getTickCount());
        record.putLong("lastActiveDay", level.getDayTime() / 24_000L);
        int previouslyCounted = record.getInt("countedResidents");
        int additionalResidents = Math.max(0, spawned - previouslyCounted);
        boolean firstDiscovery = !record.getBoolean("generatedCounted");
        if (firstDiscovery || additionalResidents > 0) {
            com.ancientbuilders.civilization.CivilizationExpansionService.recordGeneratedSettlement(
                    level.getServer(), dimension, record.getString("faction"), additionalResidents, firstDiscovery);
            record.putBoolean("generatedCounted", true);
            record.putInt("countedResidents", Math.max(previouslyCounted, spawned));
        }
        data.put(SETTLEMENT, key, record);
        if (visitor != null) {
            com.ancientbuilders.quest.QuestService.recordEvent(visitor,
                    com.ancientbuilders.quest.QuestEventType.SETTLEMENT_DISCOVERED, dimension);
        }
    }

    private static void addResidentRecord(ListTag records, Set<String> knownIds, UUID id, String occupation) {
        if (id == null) return;
        String role = occupation == null ? "" : occupation;
        for (int index = 0; index < records.size(); index++) {
            CompoundTag existing = records.getCompound(index);
            if (existing.hasUUID("id") && id.equals(existing.getUUID("id"))) {
                // Backfill occupation data into settlement records created by older source builds.
                existing.putString("occupation", role);
                knownIds.add(id.toString());
                return;
            }
        }
        if (!knownIds.add(id.toString())) return;
        CompoundTag member = new CompoundTag();
        member.putUUID("id", id);
        member.putString("occupation", role);
        records.add(member);
    }

    private static String factionFor(String dimension, BlockPos center) {
        boolean second = Math.floorMod(center.getX() ^ center.getZ(), 2) == 0;
        return switch (dimension) {
            case "minecraft:the_nether" -> second ? "Cinder Concord" : "Basalt Dominion";
            case "minecraft:the_end" -> second ? "Quiet Meridian" : "Shard Enclave";
            default -> second ? "Verdant Compact" : "Stone Archive";
        };
    }

    public static int show(ServerPlayer player) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String dimension = player.serverLevel().dimension().location().toString();
        List<CompoundTag> settlements = data.list(SETTLEMENT).stream()
                .filter(tag -> dimension.equals(tag.getString("dimension"))).toList();
        player.sendSystemMessage(Component.literal("--- Discovered Civilization Settlements ---"));
        if (settlements.isEmpty()) {
            player.sendSystemMessage(Component.literal("No activated settlement population has been recorded in this dimension yet."));
            return 0;
        }
        for (CompoundTag settlement : settlements) {
            BlockPos center = BlockPos.of(settlement.getLong("center"));
            player.sendSystemMessage(Component.literal(settlement.getString("faction") + " — "
                    + settlement.getString("status") + ", residents " + settlement.getInt("residentCount")
                    + ", districts " + settlement.getInt("districts") + " — "
                    + center.getX() + ", " + center.getY() + ", " + center.getZ()));
        }
        return settlements.size();
    }
}
