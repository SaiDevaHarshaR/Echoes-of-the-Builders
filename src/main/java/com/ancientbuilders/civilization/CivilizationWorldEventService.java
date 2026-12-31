package com.ancientbuilders.civilization;

import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.data.model.AdventureJournalEntry;
import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;
import java.util.Random;

/** Rare, persistent, dimension-specific events. These are atmospheric and political, never forced griefing. */
@EventBusSubscriber(modid = "ancientbuilders", bus = EventBusSubscriber.Bus.GAME)
public final class CivilizationWorldEventService {
    private static final String EVENT_RECORD = "civilization_world_event";
    private static final long CHECK_INTERVAL = 200L;
    private static final long EVENT_DELAY = 600L;
    private static final long EVENT_DURATION = 7_200L;

    private CivilizationWorldEventService() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % CHECK_INTERVAL != 0L) return;
        for (ServerLevel level : server.getAllLevels()) tickLevel(level);
    }

    private static void tickLevel(ServerLevel level) {
        CivilizationExpansionService.ensureInitialized(level.getServer());
        LivingSocietyData data = LivingSocietyData.get(level.getServer());
        String dimension = level.dimension().location().toString();
        long day = Math.floorDiv(level.getDayTime(), 24_000L);
        long now = level.getDayTime();
        CompoundTag record = data.get(EVENT_RECORD, dimension).orElseGet(CompoundTag::new);

        if (!record.contains("scheduledDay") || record.getLong("scheduledDay") != day) {
            record = new CompoundTag();
            record.putLong("scheduledDay", day);
            String eventId = chooseEvent(level, day);
            record.putString("event", eventId);
            if (!eventId.isBlank()) {
                record.putLong("starts", now + EVENT_DELAY);
                record.putLong("ends", now + EVENT_DELAY + EVENT_DURATION);
                CivilizationExpansionService.applyWorldEvent(level, eventId);
            }
            data.put(EVENT_RECORD, dimension, record);
        }

        String eventId = record.getString("event");
        if (eventId.isBlank() || now < record.getLong("starts") || now > record.getLong("ends")) return;

        if (!record.getBoolean("announced")) {
            record.putBoolean("announced", true);
            data.put(EVENT_RECORD, dimension, record);
            String message = messageFor(eventId);
            for (ServerPlayer player : level.players()) {
                player.sendSystemMessage(Component.literal(message));
                com.ancientbuilders.quest.QuestService.recordEvent(player,
                        com.ancientbuilders.quest.QuestEventType.WORLD_EVENT, eventId);
            }
            BuilderWorldData.get(level.getServer()).appendJournalEntry(AdventureJournalEntry.create(
                    "civilization_event", eventId, message, dimension, level.getServer().getTickCount()));
        }

        if (now % 100L == 0L) {
            ParticleOptions particle = particleFor(eventId);
            for (ServerPlayer player : level.players()) {
                level.sendParticles(particle, player.getX(), player.getY() + 1.0D, player.getZ(),
                        4, 2.2D, 1.1D, 2.2D, 0.01D);
            }
        }
    }

    private static String chooseEvent(ServerLevel level, long day) {
        long seed = level.getSeed() ^ (day * 0x9E3779B97F4A7C15L)
                ^ (long) level.dimension().location().toString().hashCode() * 0xC2B2AE3D27D4EB4FL;
        Random random = new Random(seed);
        // A quiet day is the normal outcome; unusual events remain genuinely rare.
        if (random.nextDouble() >= 0.055D) return "";
        List<String> pool = switch (level.dimension().location().toString()) {
            case "minecraft:the_nether" -> List.of("ember_surge", "ancient_war_echo", "great_gathering", "dimensional_disturbance");
            case "minecraft:the_end" -> List.of("celestial_alignment", "dimensional_disturbance", "ancient_war_echo", "great_gathering");
            default -> List.of("celestial_alignment", "ancient_war_echo", "great_gathering", "dimensional_disturbance");
        };
        return pool.get(random.nextInt(pool.size()));
    }

    private static String messageFor(String eventId) {
        return switch (eventId) {
            case "ancient_war_echo" -> "A distant echo of an ancient war passes through this realm. The civilizations remember old divisions.";
            case "great_gathering" -> "A rare gathering is underway. Old paths of trade and fellowship briefly open between the civilizations.";
            case "celestial_alignment" -> "The sky shifts into an unusual alignment. Ancient instruments and records seem to resonate.";
            case "dimensional_disturbance" -> "A dimensional disturbance ripples through the realm. Strange energy gathers and fades around you.";
            case "ember_surge" -> "An ember surge moves through the Nether. The old forges answer with a distant glow.";
            default -> "An unusual event stirs the ancient civilizations.";
        };
    }

    private static ParticleOptions particleFor(String eventId) {
        return switch (eventId) {
            case "ancient_war_echo" -> ParticleTypes.SOUL;
            case "great_gathering" -> ParticleTypes.HAPPY_VILLAGER;
            case "ember_surge" -> ParticleTypes.FLAME;
            case "dimensional_disturbance" -> ParticleTypes.PORTAL;
            default -> ParticleTypes.END_ROD;
        };
    }

    public static int showCurrentEvent(ServerPlayer player) {
        String dimension = player.serverLevel().dimension().location().toString();
        CompoundTag record = LivingSocietyData.get(player.getServer())
                .get(EVENT_RECORD, dimension).orElseGet(CompoundTag::new);
        String id = record.getString("event");
        long now = player.serverLevel().getDayTime();
        if (id.isBlank() || now < record.getLong("starts") || now > record.getLong("ends")) {
            player.sendSystemMessage(Component.literal("No rare civilization event is active in this dimension."));
            return 0;
        }
        player.sendSystemMessage(Component.literal("Active event: " + id.replace('_', ' ')
                + " · approximately " + Math.max(0L, (record.getLong("ends") - now) / 20L) + " seconds remain."));
        return 1;
    }
}
