package com.ancientbuilders.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Indra-bound divine weapon. Its powers remain dormant until Indra's personal decision is implemented. */
public final class VajraItem extends Item {
    public VajraItem(Properties properties) { super(properties); }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("A divine weapon belonging to Indra."));
        tooltip.add(Component.literal("Its forms and powers answer only to Indra's will."));
    }
}
