package com.ancientbuilders.progression;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.LinkedHashMap;
import java.util.Map;

/** First playable ability set; effects are ordinary Minecraft status effects. */
public final class AbilityService {
    private static final Map<String, Ability> ABILITIES = new LinkedHashMap<>();
    static {
        // Exploration path: movement and environmental survival.
        ABILITIES.put("trailblazer", new Ability("Trailblazer", "Movement Speed II for 10 seconds", 20 * 60,
                player -> player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1))));
        ABILITIES.put("night_sight", new Ability("Night Sight", "Night Vision for 45 seconds", 20 * 60 * 3,
                player -> player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 900, 0))));
        ABILITIES.put("deep_breath", new Ability("Deep Breath", "Water Breathing for 30 seconds", 20 * 60 * 3,
                player -> player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 600, 0))));
        ABILITIES.put("soft_landing", new Ability("Soft Landing", "Slow Falling for 15 seconds", 20 * 60 * 2,
                player -> player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0))));
        ABILITIES.put("leap", new Ability("Leap", "Jump Boost III for 8 seconds", 20 * 90,
                player -> player.addEffect(new MobEffectInstance(MobEffects.JUMP, 160, 2))));

        // Guardian path: defensive abilities with deliberately longer cooldowns.
        ABILITIES.put("stoneguard", new Ability("Stoneguard", "Resistance I for 8 seconds", 20 * 60,
                player -> player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 0))));
        ABILITIES.put("fire_ward", new Ability("Fire Ward", "Fire Resistance for 20 seconds", 20 * 60 * 4,
                player -> player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0))));
        ABILITIES.put("vitality", new Ability("Vitality", "Regeneration II for 6 seconds", 20 * 60 * 3,
                player -> player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1))));
        ABILITIES.put("steadfast", new Ability("Steadfast", "Absorption II for 10 seconds", 20 * 60 * 3,
                player -> player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1))));

        // Scholar/artisan path: short windows of focus and strength.
        ABILITIES.put("focus", new Ability("Focus", "Haste II for 10 seconds", 20 * 60,
                player -> player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 200, 1))));
        ABILITIES.put("battle_focus", new Ability("Battle Focus", "Strength I for 8 seconds", 20 * 60 * 3,
                player -> player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 0))));
        ABILITIES.put("ember_skin", new Ability("Ember Skin", "Fire Resistance and brief Resistance", 20 * 60 * 5,
                player -> {
                    player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 240, 0));
                    player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 0));
                }));
        ABILITIES.put("quick_recovery", new Ability("Quick Recovery", "Regeneration I for 10 seconds", 20 * 60 * 4,
                player -> player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0))));
    }

    private AbilityService() {}

    public static boolean isKnownAbility(String id) {
        return id != null && ABILITIES.containsKey(id);
    }

    public static void grantPoint(ServerPlayer player, int amount) {
        if (PlayerAbilityData.get(player.getServer()).grant(player.getUUID(), amount)) {
            player.sendSystemMessage(Component.literal("You earned " + amount + " RPG ability point(s). Use /ancientbuilders ability list."));
        }
    }

    /** Compact ability descriptions for the dynamic journal screen. */
    public static java.util.List<String> journalLines(ServerPlayer player) {
        PlayerAbilityData data = PlayerAbilityData.get(player.getServer());
        java.util.ArrayList<String> lines = new java.util.ArrayList<>();
        ABILITIES.forEach((id, ability) -> lines.add((data.unlocked(player.getUUID(), id) ? "[UNLOCKED] " : "[LOCKED] ")
                + id + " — " + ability.name() + ": " + ability.description()));
        return java.util.List.copyOf(lines);
    }

    public static int list(ServerPlayer player) {
        PlayerAbilityData data = PlayerAbilityData.get(player.getServer());
        player.sendSystemMessage(Component.literal("--- Abilities | points: " + data.points(player.getUUID()) + " | "
                + data.unlockedAbilities(player.getUUID()).size() + "/" + ABILITIES.size() + " unlocked ---"));
        ABILITIES.forEach((id, ability) -> player.sendSystemMessage(Component.literal(
                id + " — " + ability.description() + (data.unlocked(player.getUUID(), id) ? " [unlocked]" : " [locked]"))));
        return ABILITIES.size();
    }

    public static int unlock(ServerPlayer player, String id) {
        Ability ability = ABILITIES.get(id);
        if (ability == null) {
            player.sendSystemMessage(Component.literal("Unknown ability. Use /ancientbuilders ability list."));
            return 0;
        }
        PlayerAbilityData data = PlayerAbilityData.get(player.getServer());
        if (data.unlocked(player.getUUID(), id)) {
            player.sendSystemMessage(Component.literal("That ability is already unlocked."));
            return 0;
        }
        if (!data.unlock(player.getUUID(), id)) {
            player.sendSystemMessage(Component.literal("You need an ability point. Complete journal entries to earn points."));
            return 0;
        }
        player.sendSystemMessage(Component.literal("Unlocked: " + ability.name()));
        return 1;
    }

    public static int cast(ServerPlayer player, String id) {
        Ability ability = ABILITIES.get(id);
        if (ability == null) {
            player.sendSystemMessage(Component.literal("Unknown ability. Use /ancientbuilders ability list."));
            return 0;
        }
        PlayerAbilityData data = PlayerAbilityData.get(player.getServer());
        if (!data.unlocked(player.getUUID(), id)) {
            player.sendSystemMessage(Component.literal("Unlock this ability first."));
            return 0;
        }
        long now = player.serverLevel().getGameTime();
        long lastCast = data.lastCast(player.getUUID(), id);
        long remaining = lastCast == Long.MIN_VALUE ? 0L : ability.cooldownTicks() - (now - lastCast);
        if (remaining > 0) {
            player.sendSystemMessage(Component.literal("Ability recharging: " + ((remaining + 19) / 20) + " seconds."));
            return 0;
        }
        ability.action().cast(player);
        data.recordCast(player.getUUID(), id, now);
        player.sendSystemMessage(Component.literal(ability.name() + " activated."));
        return 1;
    }

    private record Ability(String name, String description, int cooldownTicks, AbilityAction action) {}
    @FunctionalInterface private interface AbilityAction { void cast(ServerPlayer player); }
}
