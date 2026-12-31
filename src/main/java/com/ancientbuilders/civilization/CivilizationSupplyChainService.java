package com.ancientbuilders.civilization;

import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Set;

import java.util.List;
import java.util.Random;

/**
 * Deterministic, bounded production/consumption model for unloaded civilization settlements.
 * These are abstract logistics ledgers, not hidden block inventories or entity pathfinding.
 */
public final class CivilizationSupplyChainService {
    private static final String CLOCK = "supply_chain_clock";
    private static final List<String> RESOURCES = List.of("food", "timber", "stone", "metal", "arcane");

    private CivilizationSupplyChainService() {}

    public static void simulate(MinecraftServer server, LivingSocietyData data) {
        long day = server.overworld().getDayTime() / 24_000L;
        CompoundTag clock = data.get(CLOCK, "global").orElseGet(CompoundTag::new);
        long previous = clock.getLong("day");
        if (day <= previous) return;
        long steps = Math.min(7L, Math.max(1L, day - previous));
        for (CompoundTag faction : data.list("civilization_faction")) {
            String dimension = faction.getString("dimension");
            String name = faction.getString("name");
            String key = dimension + "|" + name;
            long start = Math.max(previous, faction.getLong("supplyDay"));
            long elapsed = Math.min(7L, Math.max(1L, day - start));
            for (long offset = 0; offset < elapsed; offset++) {
                long simulatedDay = start + offset + 1;
                Random random = new Random(server.overworld().getSeed() ^ key.hashCode() ^ (simulatedDay * 0x9E3779B97F4A7C15L));
                int population = Math.max(20, faction.getInt("population"));
                int prosperity = clamp(faction.getInt("prosperity"), 0, 100);
                int technology = clamp(faction.getInt("technology"), 0, 100);
                if (!faction.contains("supply_food")) {
                    faction.putInt("supply_food", Math.max(100, faction.getInt("food") * 8));
                }
                int growers = occupationCount(data, dimension, name, "GROWER");
                int herbalists = occupationCount(data, dimension, name, "HERBALIST");
                int stoneworkers = occupationCount(data, dimension, name, "STONEWORKER");
                int craftspeople = occupationCount(data, dimension, name, "CRAFTSPERSON");
                int scholars = occupationCount(data, dimension, name, "SCHOLAR")
                        + occupationCount(data, dimension, name, "ARCHIVIST")
                        + occupationCount(data, dimension, name, "SCRIBE");
                int relicKeepers = occupationCount(data, dimension, name, "RELIC_KEEPER");
                int astronomers = occupationCount(data, dimension, name, "ASTRONOMER");
                int preProductionShortages = 0;
                for (String resource : RESOURCES) if (faction.getInt("supply_" + resource) < 12) preProductionShortages++;
                SettlementCrisisPlanner.Response crisis = SettlementCrisisPlanner.evaluate(
                        faction.getInt("shortageDays"), faction.getInt("supply_food"), preProductionShortages);
                int foodProduction = SettlementInfrastructureMetrics.scaleProduction(
                        Math.max(1, population / 90 + prosperity / 24
                                + growers * 2 + herbalists + random.nextInt(2)),
                        faction.contains("infrastructureFactor_food")
                                ? faction.getInt("infrastructureFactor_food") : 100);
                int baselineFoodConsumption = Math.max(1, population / 65 + random.nextInt(2));
                int foodConsumption = SettlementCrisisPlanner.foodConsumption(baselineFoodConsumption, crisis);
                int timberProduction = SettlementInfrastructureMetrics.scaleProduction(
                        Math.max(1, population / 300 + technology / 50
                                + craftspeople + growers / 2 + random.nextInt(2)),
                        faction.contains("infrastructureFactor_timber")
                                ? faction.getInt("infrastructureFactor_timber") : 100);
                int stoneProduction = SettlementInfrastructureMetrics.scaleProduction(
                        Math.max(1, population / 360 + technology / 42
                                + stoneworkers * 2 + random.nextInt(2)),
                        faction.contains("infrastructureFactor_stone")
                                ? faction.getInt("infrastructureFactor_stone") : 100);
                int metalProduction = SettlementInfrastructureMetrics.scaleProduction(
                        Math.max(0, population / 520 + technology / 34
                                + craftspeople + stoneworkers / 2 + random.nextInt(2)),
                        faction.contains("infrastructureFactor_metal")
                                ? faction.getInt("infrastructureFactor_metal") : 100);
                int arcaneProduction = SettlementInfrastructureMetrics.scaleProduction(
                        Math.max(0, technology / 42 + scholars / 2 + relicKeepers
                                + astronomers + ("minecraft:the_end".equals(dimension) ? 1 : 0)
                                + ("minecraft:the_nether".equals(dimension) ? 1 : 0)),
                        faction.contains("infrastructureFactor_arcane")
                                ? faction.getInt("infrastructureFactor_arcane") : 100);
                faction.putInt("producer_growers", growers);
                faction.putInt("producer_herbalists", herbalists);
                faction.putInt("producer_stoneworkers", stoneworkers);
                faction.putInt("producer_craftspeople", craftspeople);
                faction.putInt("producer_scholars", scholars);
                faction.putInt("producer_relic_keepers", relicKeepers);
                faction.putInt("producer_astronomers", astronomers);

                applyStock(faction, "food", foodProduction, foodConsumption, 10_000);
                applyStock(faction, "timber", timberProduction, Math.max(1, population / 180), 6_000);
                applyStock(faction, "stone", stoneProduction, Math.max(1, population / 240), 6_000);
                applyStock(faction, "metal", metalProduction, Math.max(1, population / 360), 4_000);
                applyStock(faction, "arcane", arcaneProduction, Math.max(1, technology / 22), 2_000);

                int shortages = 0;
                for (String resource : RESOURCES) {
                    if (faction.getInt("supply_" + resource) < 12) shortages++;
                }
                int shortageDays = shortages >= 2 ? faction.getInt("shortageDays") + 1 : Math.max(0, faction.getInt("shortageDays") - 1);
                faction.putInt("shortageDays", Math.min(10_000, shortageDays));
                faction.putString("supplyState", shortages >= 3 ? "critical" : shortages == 2 ? "strained"
                        : shortages == 1 ? "tight" : "stable");
                int foodIndex = clamp(faction.getInt("supply_food"), 0, 10_000);
                faction.putInt("food", clamp(foodIndex / 8, 0, 100));
                faction.putString("crisisResponse", crisis.name().toLowerCase(java.util.Locale.ROOT));
                faction.putLong("crisisEvaluatedDay", simulatedDay);
                if (crisis == SettlementCrisisPlanner.Response.SEEK_AID) {
                    faction.putLong("lastAidRequestDay", simulatedDay);
                    faction.putInt("aidRequestCount", Math.min(1_000_000, faction.getInt("aidRequestCount") + 1));
                }
                if (shortageDays >= 5) {
                    faction.putInt("prosperity", clamp(prosperity - 1, 0, 100));
                    faction.putInt("tension", clamp(faction.getInt("tension") + 1, 0, 100));
                } else if (shortages == 0 && foodIndex > 150) {
                    faction.putInt("prosperity", clamp(prosperity + 1, 0, 100));
                }
                faction.putLong("supplyDay", simulatedDay);
                faction.putInt("lastDailyFoodProduction", foodProduction);
                faction.putInt("lastDailyFoodConsumption", foodConsumption);
            }
            data.put("civilization_faction", key, faction);
        }
        clock.putLong("day", day);
        data.put(CLOCK, "global", clock);
    }

    private static int occupationCount(LivingSocietyData data, String dimension, String faction, String occupation) {
        int total = 0;
        for (CompoundTag settlement : data.list("civilization_settlement")) {
            if (!dimension.equals(settlement.getString("dimension"))
                    || !faction.equals(settlement.getString("faction"))) continue;
            net.minecraft.nbt.ListTag residents = settlement.getList("residentIds", net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (int index = 0; index < residents.size(); index++) {
                if (occupation.equals(residents.getCompound(index).getString("occupation"))) total++;
            }
        }
        return Math.min(256, total);
    }

    private static void applyStock(CompoundTag faction, String resource, int produced, int consumed, int cap) {
        String key = "supply_" + resource;
        int stock = faction.contains(key) ? faction.getInt(key) : 80;
        faction.putInt(key, clamp(stock + produced - consumed, 0, cap));
        faction.putInt("production_" + resource, produced);
        faction.putInt("consumption_" + resource, consumed);
    }


    /**
     * Donates real player inventory items to a discovered settlement's abstract stock ledger.
     * Donations are accepted only near an activated settlement in the player's current realm.
     */
    public static int donate(ServerPlayer player, String rawResource, int amount) {
        if (amount < 1 || amount > 64) {
            player.sendSystemMessage(Component.literal("Donation amount must be between 1 and 64."));
            return 0;
        }
        String resource = rawResource == null ? "" : rawResource.toLowerCase(java.util.Locale.ROOT);
        if (!RESOURCES.contains(resource)) {
            player.sendSystemMessage(Component.literal("Resource must be food, timber, stone, metal or arcane."));
            return 0;
        }
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String dimension = player.serverLevel().dimension().location().toString();
        CompoundTag nearest = null;
        double nearestDistance = 64.0D * 64.0D;
        for (CompoundTag settlement : data.list("civilization_settlement")) {
            if (!dimension.equals(settlement.getString("dimension"))) continue;
            BlockPos center = BlockPos.of(settlement.getLong("center"));
            double distance = center.distSqr(player.blockPosition());
            if (distance <= nearestDistance) {
                nearestDistance = distance;
                nearest = settlement;
            }
        }
        if (nearest == null) {
            player.sendSystemMessage(Component.literal("Donations must be made within 64 blocks of a discovered, activated settlement."));
            return 0;
        }
        String factionName = nearest.getString("faction");
        String factionKey = dimension + "|" + factionName;
        CompoundTag faction = data.get("civilization_faction", factionKey).orElse(null);
        if (faction == null) {
            player.sendSystemMessage(Component.literal("This settlement has no active faction ledger yet. No items were consumed."));
            return 0;
        }
        Set<Item> accepted = acceptedItems(resource);
        int available = countAccepted(player, accepted);
        int requestedItems = Math.min(amount, available);
        if (requestedItems < 1) {
            player.sendSystemMessage(Component.literal("You have no eligible " + resource
                    + " items to donate. No items were consumed."));
            return 0;
        }
        int yield = switch (resource) {
            case "food" -> 2;
            case "timber", "stone" -> 3;
            case "metal" -> 2;
            default -> 1;
        };
        int cap = switch (resource) {
            case "food" -> 10_000;
            case "timber", "stone" -> 6_000;
            case "metal" -> 4_000;
            default -> 2_000;
        };
        int currentStock = clamp(faction.getInt("supply_" + resource), 0, cap);
        int acceptedItems = Math.min(requestedItems, Math.max(0, cap - currentStock) / yield);
        int accepted = acceptedItems * yield;
        if (acceptedItems < 1) {
            player.sendSystemMessage(Component.literal("The " + factionName + " " + resource
                    + " reserve is full. No items were consumed."));
            return 0;
        }
        // Validate the reserve capacity before touching inventory: no partial or wasted donation.
        consumeAccepted(player, acceptedItems);
        faction.putInt("supply_" + resource, currentStock + accepted);
        faction.putInt("donated_" + resource,
                clamp(faction.getInt("donated_" + resource) + accepted, 0, 1_000_000));
        faction.putInt("playerInfluence", clamp(faction.getInt("playerInfluence") + 1, 0, 100));
        data.put("civilization_faction", factionKey, faction);
        CivilizationSettlementLogisticsService.creditDonation(data, dimension, factionName,
                BlockPos.of(nearest.getLong("center")), resource, accepted,
                Math.max(1, nearest.getInt("residentCount")));
        player.sendSystemMessage(Component.literal("Donated " + acceptedItems + " " + resource
                + " item(s) to " + factionName + ". The ledger accepted " + accepted + " supply."
                + (acceptedItems < amount ? " Only the accepted whole-item amount was taken; unavailable or excess items were not consumed." : "")));
        player.serverLevel().playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.ITEM_PICKUP,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 1.0F);
        com.ancientbuilders.quest.QuestService.recordEvent(player,
                com.ancientbuilders.quest.QuestEventType.CAMP_SUPPLIED, resource);
        com.ancientbuilders.civilization.CivilizationExpansionService.recordDiplomacy(player, 1);
        return 1;
    }

    private static Set<Item> acceptedItems(String resource) {
        return switch (resource) {
            case "food" -> Set.of(Items.BREAD, Items.WHEAT, Items.CARROT, Items.POTATO, Items.BEETROOT,
                    Items.APPLE, Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_CHICKEN,
                    Items.COOKED_MUTTON, Items.COOKED_RABBIT, Items.BAKED_POTATO, Items.PUMPKIN_PIE,
                    Items.MELON_SLICE, Items.SWEET_BERRIES, Items.GLOW_BERRIES);
            case "timber" -> Set.of(Items.OAK_LOG, Items.SPRUCE_LOG, Items.BIRCH_LOG, Items.JUNGLE_LOG,
                    Items.ACACIA_LOG, Items.DARK_OAK_LOG, Items.MANGROVE_LOG, Items.CHERRY_LOG,
                    Items.OAK_PLANKS, Items.SPRUCE_PLANKS, Items.BIRCH_PLANKS, Items.JUNGLE_PLANKS,
                    Items.ACACIA_PLANKS, Items.DARK_OAK_PLANKS, Items.MANGROVE_PLANKS, Items.CHERRY_PLANKS);
            case "stone" -> Set.of(Items.STONE, Items.COBBLESTONE, Items.DEEPSLATE, Items.COBBLED_DEEPSLATE,
                    Items.TUFF, Items.ANDESITE, Items.DIORITE, Items.GRANITE, Items.BLACKSTONE,
                    Items.BASALT, Items.END_STONE, Items.NETHERRACK, Items.BRICKS, Items.STONE_BRICKS);
            case "metal" -> Set.of(Items.IRON_INGOT, Items.COPPER_INGOT, Items.GOLD_INGOT,
                    Items.IRON_NUGGET, Items.GOLD_NUGGET, Items.RAW_IRON, Items.RAW_COPPER, Items.RAW_GOLD);
            default -> Set.of(Items.AMETHYST_SHARD, Items.ECHO_SHARD, Items.ENDER_PEARL,
                    Items.BLAZE_POWDER, Items.PRISMARINE_CRYSTALS, Items.PHANTOM_MEMBRANE);
        };
    }

    private static int countAccepted(ServerPlayer player, Set<Item> accepted) {
        int total = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (accepted.contains(stack.getItem())) total += stack.getCount();
        }
        return total;
    }

    private static void consumeAccepted(ServerPlayer player, Set<Item> accepted, int amount) {
        int remaining = amount;
        for (ItemStack stack : player.getInventory().items) {
            if (remaining <= 0) break;
            if (!accepted.contains(stack.getItem())) continue;
            int used = Math.min(remaining, stack.getCount());
            stack.shrink(used);
            remaining -= used;
        }
        player.getInventory().setChanged();
    }

    public static int showStatus(ServerPlayer player) {
        String dimension = player.serverLevel().dimension().location().toString();
        List<CompoundTag> factions = LivingSocietyData.get(player.getServer()).list("civilization_faction").stream()
                .filter(tag -> dimension.equals(tag.getString("dimension"))).toList();
        if (factions.isEmpty()) {
            player.sendSystemMessage(Component.literal("No supply ledger has been established for this realm yet."));
            return 0;
        }
        player.sendSystemMessage(Component.literal("--- Civilization Supply Ledger ---"));
        for (CompoundTag faction : factions) {
            player.sendSystemMessage(Component.literal(faction.getString("name") + " · "
                    + faction.getString("supplyState") + " · reserve total (food/timber/stone/metal/arcane) "
                    + faction.getInt("supply_food") + "/" + faction.getInt("supply_timber") + "/"
                    + faction.getInt("supply_stone") + "/" + faction.getInt("supply_metal") + "/"
                    + faction.getInt("supply_arcane")));
            player.sendSystemMessage(Component.literal("Daily production — food " + faction.getInt("production_food")
                    + ", timber " + faction.getInt("production_timber") + ", stone " + faction.getInt("production_stone")
                    + ", metal " + faction.getInt("production_metal") + ", arcane " + faction.getInt("production_arcane")));
            player.sendSystemMessage(Component.literal("Physical site factor — food "
                    + (faction.contains("infrastructureFactor_food") ? faction.getInt("infrastructureFactor_food") : 100)
                    + "% · timber " + (faction.contains("infrastructureFactor_timber") ? faction.getInt("infrastructureFactor_timber") : 100)
                    + "% · stone " + (faction.contains("infrastructureFactor_stone") ? faction.getInt("infrastructureFactor_stone") : 100)
                    + "% · metal " + (faction.contains("infrastructureFactor_metal") ? faction.getInt("infrastructureFactor_metal") : 100)
                    + "% · arcane " + (faction.contains("infrastructureFactor_arcane") ? faction.getInt("infrastructureFactor_arcane") : 100)
                    + "% (" + faction.getInt("infrastructureSurveyedSettlements") + " surveyed settlement(s))"));
            player.sendSystemMessage(Component.literal("Specialists — growers " + faction.getInt("producer_growers")
                    + ", stoneworkers " + faction.getInt("producer_stoneworkers")
                    + ", craftspeople " + faction.getInt("producer_craftspeople")
                    + ", researchers " + faction.getInt("producer_scholars")
                    + ", relic keepers " + faction.getInt("producer_relic_keepers")
                    + ", astronomers " + faction.getInt("producer_astronomers")));
        }
        return factions.size();
    }

    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }
}
