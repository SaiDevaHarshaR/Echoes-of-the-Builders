package com.ancientbuilders.civilization;

import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Owner-responsive relic effects. Effects are temporary and drawbacks are explicit. */
public final class RelicService {
    private RelicService() {}

    public static void grantBossRelic(ServerPlayer player, int bossVariant) {
        ItemStack reward = switch (Math.floorMod(bossVariant, 3)) {
            case 0 -> new ItemStack(com.ancientbuilders.worldgen.ModItems.MEMORY_RELIC.get());
            case 1 -> new ItemStack(com.ancientbuilders.worldgen.ModItems.WARDING_RELIC.get());
            default -> new ItemStack(com.ancientbuilders.worldgen.ModItems.WAYFINDER_RELIC.get());
        };
        if (!player.addItem(reward.copy())) player.drop(reward, false);
        player.sendSystemMessage(Component.literal("The encounter leaves behind an ancient relic. Study it at a Memory Anchor to improve its resonance."));
    }

    public static boolean activate(ServerPlayer player, ItemStack stack) {
        Item item = stack.getItem();
        String relic;
        if (item == com.ancientbuilders.worldgen.ModItems.MEMORY_RELIC.get()) relic = "memory";
        else if (item == com.ancientbuilders.worldgen.ModItems.WARDING_RELIC.get()) relic = "warding";
        else if (item == com.ancientbuilders.worldgen.ModItems.WAYFINDER_RELIC.get()) relic = "wayfinder";
        else return false;

        if (player.getCooldowns().isOnCooldown(item)) {
            player.sendSystemMessage(Component.literal("The relic is still resonating. Give it time to settle."));
            return true;
        }

        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String key = player.getUUID() + "|" + relic;
        CompoundTag bond = data.get("relic_bond", key).orElseGet(CompoundTag::new);
        int uses = Math.min(1000, bond.getInt("uses") + 1);
        bond.putInt("uses", uses);
        bond.putString("lastDimension", player.serverLevel().dimension().location().toString());
        bond.putLong("lastUse", player.getServer().getTickCount());
        data.put("relic_bond", key, bond);

        CompoundTag research = data.get("civilization_research", player.getUUID().toString()).orElseGet(CompoundTag::new);
        int attunement = relic.equals("memory") ? research.getInt("memory")
                : relic.equals("warding") ? research.getInt("mysticism") : research.getInt("engineering");
        int duration = 160 + Math.min(160, uses * 8) + Math.min(120, attunement * 4);
        boolean deeplyAttuned = attunement >= 8;

        switch (relic) {
            case "memory" -> {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, duration, 0));
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, duration / 2, 0));
                if (!deeplyAttuned) player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
            }
            case "warding" -> {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration / 2, 0));
                if (!deeplyAttuned) player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 0));
                else player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 0));
            }
            default -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 0));
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, duration / 2, 0));
                if (!deeplyAttuned) player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
            }
        }
        if (uses % 3 == 0) player.getFoodData().addExhaustion(1.0F);
        player.getCooldowns().addCooldown(item, 20 * 60);
        player.sendSystemMessage(Component.literal("The " + relic + " relic responds to your accumulated research. "
                + (deeplyAttuned ? "Its resonance is stable." : "Its power carries a temporary drawback; deeper study may improve control.")));
        return true;
    }
}
