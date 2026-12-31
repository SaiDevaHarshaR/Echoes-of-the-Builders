package com.ancientbuilders.civilization;

import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Small persistent barter economy for the currently encountered regional civilization. */
public final class CivilizationTradeService {
    private static final String FACTION_RECORD = "civilization_faction";
    private static final int MAX_STOCK = 48;
    private static final int MAX_TRADE_COUNT = 16;

    private CivilizationTradeService() {}

    public static int showMarket(ServerPlayer player) {
        CompoundTag faction = activeFaction(player);
        if (faction == null) {
            player.sendSystemMessage(Component.literal("No regional market is known here yet."));
            return 0;
        }
        restock(player, faction);
        LivingSocietyData.get(player.getServer()).put(FACTION_RECORD, factionKey(faction), faction);
        player.sendSystemMessage(Component.literal("--- " + faction.getString("name") + " Market ---"));
        player.sendSystemMessage(Component.literal("Currency: gold nuggets · buy/sell prices are per item."));
        for (MarketItem item : goodsFor(player)) {
            int stock = faction.getInt(stockKey(item.id()));
            int buyPrice = buyPrice(item, stock, faction);
            int sellPrice = Math.max(1, item.basePrice() / 2);
            player.sendSystemMessage(Component.literal(item.id() + " — " + item.label() + " · stock " + stock
                    + " · buy " + buyPrice + " nuggets · sell " + sellPrice + " nuggets"));
        }
        player.sendSystemMessage(Component.literal("Use /ancientbuilders trade buy <item> [count] or trade sell <item> [count]."));
        return 1;
    }

    public static int buy(ServerPlayer player, String rawId, int count) {
        if (count < 1 || count > MAX_TRADE_COUNT) {
            player.sendSystemMessage(Component.literal("Trade quantity must be between 1 and " + MAX_TRADE_COUNT + "."));
            return 0;
        }
        MarketItem item = find(goodsFor(player), rawId);
        if (item == null) {
            player.sendSystemMessage(Component.literal("That item is not traded by this realm's market. Use /ancientbuilders trade."));
            return 0;
        }
        CompoundTag faction = activeFaction(player);
        if (faction == null) return 0;
        restock(player, faction);
        LivingSocietyData.get(player.getServer()).put(FACTION_RECORD, factionKey(faction), faction);
        int stock = faction.getInt(stockKey(item.id()));
        if (stock < count) {
            player.sendSystemMessage(Component.literal("The market does not have enough stock."));
            return 0;
        }
        int total = buyPrice(item, stock, faction) * count;
        if (countItems(player, Items.GOLD_NUGGET) < total) {
            player.sendSystemMessage(Component.literal("You need " + total + " gold nuggets."));
            return 0;
        }
        consume(player, Items.GOLD_NUGGET, total);
        give(player, item.item(), count);
        faction.putInt(stockKey(item.id()), stock - count);
        LivingSocietyData.get(player.getServer()).put(FACTION_RECORD, factionKey(faction), faction);
        CivilizationExpansionService.recordDiplomacy(player, 1);
        com.ancientbuilders.quest.QuestService.recordEvent(player,
                com.ancientbuilders.quest.QuestEventType.TRADE, player.serverLevel().dimension().location().toString());
        player.sendSystemMessage(Component.literal("Trade complete: bought " + count + " × " + item.label() + " for " + total + " nuggets."));
        return 1;
    }

    public static int sell(ServerPlayer player, String rawId, int count) {
        if (count < 1 || count > MAX_TRADE_COUNT) {
            player.sendSystemMessage(Component.literal("Trade quantity must be between 1 and " + MAX_TRADE_COUNT + "."));
            return 0;
        }
        MarketItem item = find(goodsFor(player), rawId);
        if (item == null) {
            player.sendSystemMessage(Component.literal("That item is not accepted by this realm's market. Use /ancientbuilders trade."));
            return 0;
        }
        CompoundTag faction = activeFaction(player);
        if (faction == null) return 0;
        restock(player, faction);
        LivingSocietyData.get(player.getServer()).put(FACTION_RECORD, factionKey(faction), faction);
        int stock = Math.max(0, faction.getInt(stockKey(item.id())));
        int acceptedCount = Math.min(count, Math.max(0, MAX_STOCK - stock));
        if (acceptedCount < 1) {
            player.sendSystemMessage(Component.literal("The market storage for " + item.label()
                    + " is full. No items were consumed."));
            return 0;
        }
        int owned = countItems(player, item.item());
        if (owned < acceptedCount) {
            player.sendSystemMessage(Component.literal("You have " + owned + " " + item.label()
                    + "; the market can accept up to " + acceptedCount + " right now."));
            return 0;
        }
        int payout = Math.max(1, item.basePrice() / 2) * acceptedCount;
        // Check market capacity and player inventory before consuming anything.
        consume(player, item.item(), acceptedCount);
        give(player, Items.GOLD_NUGGET, payout);
        faction.putInt(stockKey(item.id()), stock + acceptedCount);
        LivingSocietyData.get(player.getServer()).put(FACTION_RECORD, factionKey(faction), faction);
        CivilizationExpansionService.recordDiplomacy(player, 1);
        com.ancientbuilders.quest.QuestService.recordEvent(player,
                com.ancientbuilders.quest.QuestEventType.TRADE, player.serverLevel().dimension().location().toString());
        player.sendSystemMessage(Component.literal("Trade complete: sold " + acceptedCount + " × " + item.label()
                + " for " + payout + " nuggets." + (acceptedCount < count
                ? " The remaining items stayed in your inventory because market storage is full." : "")));
        return 1;
    }


    /** Bounded, current-realm market snapshot for the server-authoritative journal. */
    public static List<MarketOffer> journalOffers(ServerPlayer player) {
        if (player == null || player.getServer() == null) return List.of();
        CompoundTag faction = activeFaction(player);
        if (faction == null) return List.of();
        restock(player, faction);
        LivingSocietyData.get(player.getServer()).put(FACTION_RECORD, factionKey(faction), faction);
        List<MarketOffer> offers = new java.util.ArrayList<>();
        for (MarketItem item : goodsFor(player)) {
            int stock = Math.max(0, faction.getInt(stockKey(item.id())));
            int buy = buyPrice(item, stock, faction);
            int sell = Math.max(1, item.basePrice() / 2);
            int owned = countItems(player, item.item());
            offers.add(new MarketOffer(item.id(), item.label(), stock, buy, sell, owned));
        }
        return List.copyOf(offers);
    }

    public record MarketOffer(String id, String label, int stock, int buyPrice, int sellPrice, int owned) {}

    private static CompoundTag activeFaction(ServerPlayer player) {
        CivilizationExpansionService.ensureInitialized(player.getServer());
        String dimension = player.serverLevel().dimension().location().toString();
        return LivingSocietyData.get(player.getServer()).list(FACTION_RECORD).stream()
                .filter(record -> dimension.equals(record.getString("dimension")))
                .min(Comparator.comparingInt(record -> record.getInt("tension")))
                .orElse(null);
    }

    private static void restock(ServerPlayer player, CompoundTag faction) {
        long day = player.getServer().overworld().getDayTime() / 24_000L;
        if (!faction.contains("lastMarketDay")) {
            for (MarketItem item : goodsFor(player)) {
                String resource = resourceFor(item.id());
                int reserve = Math.max(0, faction.getInt("supply_" + resource));
                int initial = Math.min(8, Math.max(1, reserve / 24));
                faction.putInt(stockKey(item.id()), initial);
                faction.putInt("supply_" + resource, Math.max(0, reserve - initial));
            }
            faction.putLong("lastMarketDay", day);
            return;
        }
        long elapsed = Math.max(0L, Math.min(7L, day - faction.getLong("lastMarketDay")));
        if (elapsed == 0) return;
        for (MarketItem item : goodsFor(player)) {
            String resource = resourceFor(item.id());
            String stockKey = stockKey(item.id());
            int reserve = Math.max(0, faction.getInt("supply_" + resource));
            int marketStock = Math.max(0, faction.getInt(stockKey));
            int dailyProduction = Math.max(0, faction.getInt("production_" + resource));
            int requested = (int) Math.min(12L, elapsed * Math.max(0, dailyProduction / 2));
            // Do not restock by creating goods: move units from the stored reserve into market stock.
            int availableAboveReserve = Math.max(0, reserve - 24);
            int transfer = Math.min(Math.min(requested, availableAboveReserve), MAX_STOCK - marketStock);
            faction.putInt(stockKey, marketStock + transfer);
            faction.putInt("supply_" + resource, reserve - transfer);
        }
        faction.putLong("lastMarketDay", day);
    }

    private static List<MarketItem> goodsFor(ServerPlayer player) {
        return switch (player.serverLevel().dimension().location().toString()) {
            case "minecraft:the_nether" -> List.of(
                    new MarketItem("quartz", "Nether Quartz", Items.QUARTZ, 2),
                    new MarketItem("blaze_powder", "Blaze Powder", Items.BLAZE_POWDER, 6),
                    new MarketItem("glowstone", "Glowstone Dust", Items.GLOWSTONE_DUST, 3),
                    new MarketItem("magma_cream", "Magma Cream", Items.MAGMA_CREAM, 5));
            case "minecraft:the_end" -> List.of(
                    new MarketItem("chorus", "Chorus Fruit", Items.CHORUS_FRUIT, 2),
                    new MarketItem("ender_pearl", "Ender Pearl", Items.ENDER_PEARL, 7),
                    new MarketItem("purpur", "Purpur Block", Items.PURPUR_BLOCK, 4),
                    new MarketItem("shulker_shell", "Shulker Shell", Items.SHULKER_SHELL, 20));
            default -> List.of(
                    new MarketItem("copper", "Copper Ingot", Items.COPPER_INGOT, 2),
                    new MarketItem("amethyst", "Amethyst Shard", Items.AMETHYST_SHARD, 4),
                    new MarketItem("book", "Book", Items.BOOK, 5),
                    new MarketItem("emerald", "Emerald", Items.EMERALD, 9));
        };
    }

    private static MarketItem find(List<MarketItem> goods, String id) {
        String key = id == null ? "" : id.toLowerCase(Locale.ROOT);
        return goods.stream().filter(item -> item.id().equals(key)).findFirst().orElse(null);
    }

    private static int buyPrice(MarketItem item, int stock, CompoundTag faction) {
        int reserve = faction.getInt("supply_" + resourceFor(item.id()));
        int scarcity = reserve < 12 ? 3 : reserve < 48 ? 1 : reserve > 500 ? -1 : 0;
        return Math.max(1, item.basePrice() + (stock < 4 ? 2 : stock > 24 ? -1 : 0) + scarcity);
    }

    private static String resourceFor(String itemId) {
        return switch (itemId) {
            case "copper", "emerald", "shulker_shell" -> "metal";
            case "amethyst", "blaze_powder", "glowstone", "ender_pearl" -> "arcane";
            case "book" -> "timber";
            case "quartz", "purpur" -> "stone";
            case "magma_cream", "chorus" -> "food";
            default -> "food";
        };
    }

    private static int countItems(ServerPlayer player, Item item) {
        return player.getInventory().items.stream().filter(stack -> stack.is(item))
                .mapToInt(ItemStack::getCount).sum();
    }

    private static void consume(ServerPlayer player, Item item, int count) {
        int remaining = count;
        for (ItemStack stack : player.getInventory().items) {
            if (remaining <= 0) break;
            if (!stack.is(item)) continue;
            int taken = Math.min(remaining, stack.getCount());
            stack.shrink(taken);
            remaining -= taken;
        }
    }

    private static void give(ServerPlayer player, Item item, int count) {
        int remaining = count;
        while (remaining > 0) {
            int amount = Math.min(64, remaining);
            ItemStack stack = new ItemStack(item, amount);
            if (!player.getInventory().add(stack)) player.drop(stack, false);
            remaining -= amount;
        }
    }

    private static String stockKey(String id) { return "market_" + id; }
    private static String factionKey(CompoundTag faction) {
        return faction.getString("dimension") + "|" + faction.getString("name");
    }

    private record MarketItem(String id, String label, Item item, int basePrice) {}
}
