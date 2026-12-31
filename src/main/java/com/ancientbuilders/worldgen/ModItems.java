package com.ancientbuilders.worldgen;

import com.ancientbuilders.AncientBuilders;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/** Ancient relics use familiar vanilla-shaped models, with bespoke server-side behaviour. */
public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(BuiltInRegistries.ITEM, AncientBuilders.MOD_ID);

    public static final Supplier<Item> MEMORY_RELIC = ITEMS.register("memory_relic",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> WARDING_RELIC = ITEMS.register("warding_relic",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> WAYFINDER_RELIC = ITEMS.register("wayfinder_relic",
            () -> new Item(new Item.Properties().stacksTo(1)));
    // No recipe or automatic reward is registered: only Indra may choose to gift the Vajra.
    public static final Supplier<Item> VAJRA = ITEMS.register("vajra",
            () -> new com.ancientbuilders.item.VajraItem(new Item.Properties().stacksTo(1)));

    private ModItems() {}
}
