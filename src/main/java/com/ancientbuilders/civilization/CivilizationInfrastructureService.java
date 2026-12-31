package com.ancientbuilders.civilization;

import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.Registries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Server-authoritative survey of the physical settlement template.
 * Only already-loaded chunks are inspected. This service never places, removes or moves blocks,
 * never force-loads chunks, and never folds physical container contents into abstract reserves.
 */
public final class CivilizationInfrastructureService {
    private static final String SETTLEMENT = "civilization_settlement";
    private static final String FACTION = "civilization_faction";
    private static final long RESURVEY_DAYS = 3L;
    private static final long RETRY_TICKS = 200L;
    private static final String[] RESOURCES = {"food", "timber", "stone", "metal", "arcane"};

    private CivilizationInfrastructureService() {}

    /** Performs at most one physical settlement survey per scheduler call. */
    public static void simulate(MinecraftServer server, LivingSocietyData data) {
        if (server == null || data == null) return;
        long day = Math.max(0L, server.overworld().getDayTime() / 24_000L);
        long tick = server.getTickCount();
        List<CompoundTag> settlements = data.list(SETTLEMENT).stream()
                .sorted(Comparator.comparing(CivilizationSettlementLogisticsService::recordKey)).toList();
        if (settlements.isEmpty()) return;
        CompoundTag scheduler = data.get("infrastructure_survey_clock", "global").orElseGet(CompoundTag::new);
        int start = Math.floorMod(scheduler.getInt("cursor"), settlements.size());

        // Round-robin selection prevents one partially loaded settlement from starving the rest.
        for (int offset = 0; offset < settlements.size(); offset++) {
            int index = (start + offset) % settlements.size();
            CompoundTag settlement = settlements.get(index);
            if (settlement.getBoolean("infrastructureSurveyComplete")
                    && day - settlement.getLong("infrastructureSurveyDay") < RESURVEY_DAYS) continue;
            if (tick < settlement.getLong("infrastructureNextAttemptTick")) continue;

            ServerLevel level = findLoadedLevel(server, settlement.getString("dimension"));
            if (level == null) continue;
            BlockPos center = BlockPos.of(settlement.getLong("center"));
            if (!level.hasChunkAt(center)) continue;

            SurveyResult result = survey(level, center, data, settlement);
            settlement.putLong("infrastructureLastAttemptTick", tick);
            settlement.putLong("infrastructureNextAttemptTick", tick + RETRY_TICKS);
            settlement.putBoolean("infrastructureSurveyPartial", !result.complete());
            scheduler.putInt("cursor", (index + 1) % settlements.size());
            scheduler.putLong("lastSurveyTick", tick);
            scheduler.putString("lastSettlement", CivilizationSettlementLogisticsService.recordKey(settlement));
            data.put("infrastructure_survey_clock", "global", scheduler);
            if (!result.complete()) {
                data.put(SETTLEMENT, CivilizationSettlementLogisticsService.recordKey(settlement), settlement);
                return;
            }

            SettlementInfrastructureMetrics metrics = result.metrics();
            writeMetrics(settlement, metrics);
            settlement.putBoolean("infrastructureSurveyComplete", true);
            settlement.putLong("infrastructureSurveyDay", day);
            settlement.putLong("infrastructureSurveyTick", tick);
            settlement.putBoolean("infrastructureSurveyPartial", false);
            settlement.putBoolean("physicalStockSnapshotStale", false);
            settlement.putLong("physicalStockSnapshotTick", tick);
            String key = CivilizationSettlementLogisticsService.recordKey(settlement);
            data.put(SETTLEMENT, key, settlement);
            refreshFactionFactors(data, settlement.getString("dimension"), settlement.getString("faction"));
            recordNearbySurveyDiscoveries(server, data, level, center, key, settlement.getString("dimension"));
            return;
        }
    }

    private static void recordNearbySurveyDiscoveries(MinecraftServer server, LivingSocietyData data,
                                                       ServerLevel level, BlockPos center,
                                                       String settlementKey, String dimension) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.serverLevel() != level || player.blockPosition().distSqr(center) > 64.0D * 64.0D) continue;
            String seenKey = player.getUUID() + "|" + settlementKey;
            if (!data.putIfAbsent("infrastructure_player_seen", seenKey, new CompoundTag())) continue;
            com.ancientbuilders.quest.QuestService.recordEvent(player,
                    com.ancientbuilders.quest.QuestEventType.SETTLEMENT_SURVEYED, dimension);
        }
    }

    private static ServerLevel findLoadedLevel(MinecraftServer server, String dimension) {
        ResourceLocation location = ResourceLocation.tryParse(dimension);
        if (location == null) return null;
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, location);
        return server.getLevel(key);
    }

    private static SurveyResult survey(ServerLevel level, BlockPos center, LivingSocietyData data, CompoundTag settlement) {
        int farmTiles = 0;
        int growingCrops = 0;
        int matureCrops = 0;
        int workstations = 0;
        int forgeSites = 0;
        int archiveSites = 0;
        int storageContainers = 0;
        int[] stock = new int[5];
        boolean complete = true;

        // The four authored growing plots: 4 x 20 farmland and crop positions.
        for (SettlementInfrastructureLayout.Plot plot : SettlementInfrastructureLayout.farms()) {
                for (int dx : new int[]{-2, -1, 1, 2}) {
                    for (int dz = -2; dz <= 2; dz++) {
                        BlockPos soil = center.offset(plot.x() + dx, 0, plot.z() + dz);
                        BlockPos crop = soil.above();
                        if (!level.hasChunkAt(soil) || !level.hasChunkAt(crop)) {
                            complete = false;
                            continue;
                        }
                        if (level.getBlockState(soil).is(Blocks.FARMLAND)) farmTiles++;
                        BlockState cropState = level.getBlockState(crop);
                        if (cropState.getBlock() instanceof CropBlock cropBlock) {
                            growingCrops++;
                            if (cropState.hasProperty(CropBlock.AGE)
                                    && cropState.getValue(CropBlock.AGE) >= 7) matureCrops++;
                        }
                    }
                }
        }

        // Known civic and household workstations generated by CivilizationSiteFeature.
        List<BlockPos> workSites = SettlementInfrastructureLayout.workstations().stream()
                .map(offset -> center.offset(offset.x(), offset.y(), offset.z())).toList();
        for (BlockPos pos : workSites) {
            if (!level.hasChunkAt(pos)) {
                complete = false;
                continue;
            }
            BlockState state = level.getBlockState(pos);
            boolean workstation = state.is(Blocks.CRAFTING_TABLE) || state.is(Blocks.BLAST_FURNACE)
                    || state.is(Blocks.FURNACE) || state.is(Blocks.ANVIL) || state.is(Blocks.SMITHING_TABLE)
                    || state.is(Blocks.STONECUTTER) || state.is(Blocks.BOOKSHELF)
                    || state.is(Blocks.LECTERN) || state.is(Blocks.LOOM)
                    || state.is(Blocks.CARTOGRAPHY_TABLE) || state.is(Blocks.ENCHANTING_TABLE);
            if (workstation) workstations++;
            if (state.is(Blocks.BLAST_FURNACE) || state.is(Blocks.FURNACE)
                    || state.is(Blocks.ANVIL) || state.is(Blocks.SMITHING_TABLE)
                    || state.is(Blocks.STONECUTTER)) forgeSites++;
            if (state.is(Blocks.BOOKSHELF) || state.is(Blocks.LECTERN)
                    || state.is(Blocks.ENCHANTING_TABLE)) archiveSites++;
        }

        // Only the prefab's designated barrels are treated as civic storage observations.
        List<BlockPos> storageSites = SettlementStockpileRegistry.positions(data, settlement);
        for (BlockPos pos : storageSites) {
            if (!level.hasChunkAt(pos)) {
                complete = false;
                continue;
            }
            if (!level.getBlockState(pos).is(Blocks.BARREL)
                    || !(level.getBlockEntity(pos) instanceof Container container)) continue;
            storageContainers++;
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                ItemStack stack = container.getItem(slot);
                if (stack.isEmpty()) continue;
                int kind = classifyResource(stack);
                if (kind >= 0) stock[kind] = Math.min(4_096, stock[kind] + stack.getCount());
            }
        }

        SettlementInfrastructureMetrics metrics = new SettlementInfrastructureMetrics(
                farmTiles, growingCrops, matureCrops, workstations, forgeSites, archiveSites,
                storageContainers, stock[0], stock[1], stock[2], stock[3], stock[4]);
        return new SurveyResult(complete, metrics);
    }

    static int classifyResource(ItemStack stack) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (key == null) return -1;
        String path = key.getPath().toLowerCase(Locale.ROOT);
        if (path.contains("bread") || path.contains("carrot") || path.contains("potato")
                || path.contains("beetroot") || path.contains("apple") || path.contains("wheat")
                || path.contains("melon") || path.contains("pumpkin") || path.contains("stew")
                || path.contains("cooked_") || path.contains("fish") || path.contains("cookie")
                || path.contains("berry") || path.equals("cake")) return 0;
        if (path.endsWith("_log") || path.endsWith("_wood") || path.endsWith("_planks")
                || path.contains("bamboo") || path.equals("stick")) return 1;
        if (path.contains("cobblestone") || path.contains("deepslate") || path.contains("stone")
                || path.contains("granite") || path.contains("diorite") || path.contains("andesite")
                || path.contains("tuff") || path.contains("calcite") || path.contains("bricks")) return 2;
        if (path.endsWith("_ingot") || path.endsWith("_nugget") || path.startsWith("raw_")
                || path.equals("iron_block") || path.equals("gold_block") || path.equals("copper_block")) return 3;
        if (path.contains("amethyst") || path.contains("ender_pearl") || path.contains("echo_shard")
                || path.contains("prismarine_crystals") || path.contains("dragon_breath")
                || path.contains("ghast_tear")) return 4;
        return -1;
    }

    static List<BlockPos> storageSites(BlockPos center) {
        return SettlementInfrastructureLayout.storage().stream()
                .map(offset -> center.offset(offset.x(), offset.y(), offset.z())).toList();
    }

    private static void writeMetrics(CompoundTag settlement, SettlementInfrastructureMetrics metrics) {
        settlement.putInt("infrastructureFarmTiles", metrics.farmTiles());
        settlement.putInt("infrastructureGrowingCrops", metrics.growingCrops());
        settlement.putInt("infrastructureMatureCrops", metrics.matureCrops());
        settlement.putInt("infrastructureWorkstations", metrics.workstations());
        settlement.putInt("infrastructureForgeSites", metrics.forgeSites());
        settlement.putInt("infrastructureArchiveSites", metrics.archiveSites());
        settlement.putInt("infrastructureStorageContainers", metrics.storageContainers());
        for (String resource : RESOURCES) {
            settlement.putInt("physical_" + resource, metrics.stored(resource));
            settlement.putInt("infrastructureFactor_" + resource, metrics.productionFactor(resource));
        }
    }

    private static void refreshFactionFactors(LivingSocietyData data, String dimension, String factionName) {
        List<SettlementInfrastructureMetrics> metrics = new ArrayList<>();
        for (CompoundTag settlement : data.list(SETTLEMENT)) {
            if (!settlement.getBoolean("infrastructureSurveyComplete")
                    || !dimension.equals(settlement.getString("dimension"))
                    || !factionName.equals(settlement.getString("faction"))) continue;
            metrics.add(readMetrics(settlement));
        }
        if (metrics.isEmpty()) return;
        String factionKey = dimension + "|" + factionName;
        CompoundTag faction = data.get(FACTION, factionKey).orElseGet(CompoundTag::new);
        faction.putInt("infrastructureSurveyedSettlements", metrics.size());
        for (String resource : RESOURCES) {
            faction.putInt("infrastructureFactor_" + resource,
                    SettlementInfrastructureMetrics.averageFactor(metrics, resource));
        }
        data.put(FACTION, factionKey, faction);
    }

    private static SettlementInfrastructureMetrics readMetrics(CompoundTag settlement) {
        return new SettlementInfrastructureMetrics(
                settlement.getInt("infrastructureFarmTiles"),
                settlement.getInt("infrastructureGrowingCrops"),
                settlement.getInt("infrastructureMatureCrops"),
                settlement.getInt("infrastructureWorkstations"),
                settlement.getInt("infrastructureForgeSites"),
                settlement.getInt("infrastructureArchiveSites"),
                settlement.getInt("infrastructureStorageContainers"),
                settlement.getInt("physical_food"), settlement.getInt("physical_timber"),
                settlement.getInt("physical_stone"), settlement.getInt("physical_metal"),
                settlement.getInt("physical_arcane"));
    }

    public static int showStatus(ServerPlayer player) {
        String dimension = player.serverLevel().dimension().location().toString();
        List<CompoundTag> settlements = LivingSocietyData.get(player.getServer()).list(SETTLEMENT).stream()
                .filter(tag -> dimension.equals(tag.getString("dimension")))
                .sorted(Comparator.comparing(CivilizationSettlementLogisticsService::recordKey)).limit(12).toList();
        player.sendSystemMessage(Component.literal("--- Physical Settlement Infrastructure ---"));
        if (settlements.isEmpty()) {
            player.sendSystemMessage(Component.literal("No activated settlement is recorded in this realm."));
            return 0;
        }
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        for (CompoundTag settlement : settlements) {
            BlockPos center = BlockPos.of(settlement.getLong("center"));
            if (settlement.getBoolean("infrastructureSurveyComplete")
                    && player.blockPosition().distSqr(center) <= 64.0D * 64.0D) {
                String seenKey = player.getUUID() + "|" + CivilizationSettlementLogisticsService.recordKey(settlement);
                if (data.putIfAbsent("infrastructure_player_seen", seenKey, new CompoundTag())) {
                    com.ancientbuilders.quest.QuestService.recordEvent(player,
                            com.ancientbuilders.quest.QuestEventType.SETTLEMENT_SURVEYED, dimension);
                }
            }
            String faction = settlement.getString("faction");
            if (!settlement.getBoolean("infrastructureSurveyComplete")) {
                player.sendSystemMessage(Component.literal(faction + " · survey pending; visit the settlement with its chunks loaded."));
                continue;
            }
            player.sendSystemMessage(Component.literal(faction + " · farms "
                    + settlement.getInt("infrastructureFarmTiles") + " tiles / "
                    + settlement.getInt("infrastructureGrowingCrops") + " crops · workstations "
                    + settlement.getInt("infrastructureWorkstations") + " · forges "
                    + settlement.getInt("infrastructureForgeSites") + " · archives "
                    + settlement.getInt("infrastructureArchiveSites") + " · storage containers "
                    + settlement.getInt("infrastructureStorageContainers") + " · registered extra barrels "
                    + SettlementStockpileRegistry.registeredCount(data, settlement)));
            player.sendSystemMessage(Component.literal("  Physical stock observed: food "
                    + settlement.getInt("physical_food") + " · timber " + settlement.getInt("physical_timber")
                    + " · stone " + settlement.getInt("physical_stone") + " · metal "
                    + settlement.getInt("physical_metal") + " · arcane " + settlement.getInt("physical_arcane")
                    + (settlement.getBoolean("physicalStockSnapshotStale") ? " · snapshot may be stale (not all stock sites loaded)" : "")));
            CompoundTag production = data.get("settlement_physical_production",
                    CivilizationSettlementLogisticsService.recordKey(settlement)).orElseGet(CompoundTag::new);
            player.sendSystemMessage(Component.literal("  Resident production: " + production.getInt("totalBatches")
                    + " total / " + production.getInt("batchesToday") + " today"
                    + (production.getString("lastOccupation").isBlank() ? " · no recorded batches" : " · latest "
                    + production.getString("lastOccupation") + " → " + production.getString("lastOutput"))));
        }
        player.sendSystemMessage(Component.literal("Physical barrel stock is kept separate from abstract reserves and caravan cargo. Use /ancientbuilders stockpile deposit|withdraw <resource> <amount> to move real items."));
        return settlements.size();
    }

    private record SurveyResult(boolean complete, SettlementInfrastructureMetrics metrics) {}
}
