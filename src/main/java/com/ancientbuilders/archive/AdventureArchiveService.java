package com.ancientbuilders.archive;

import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.data.model.AdventureJournalEntry;
import com.ancientbuilders.data.model.DiscoveryRecord;
import com.ancientbuilders.progression.PlayerAbilityData;
import com.ancientbuilders.quest.QuestProgressData;
import com.ancientbuilders.quest.QuestProgressRecord;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Safe, versioned export/import of player quest progress and spoiler-neutral adventure history. */
public final class AdventureArchiveService {
    private static final String FORMAT = "ancientbuilders-adventure";
    private static final int SCHEMA = 1;
    private static final long MAX_FILE_BYTES = 5L * 1024L * 1024L;
    private static final int MAX_ARRAY_ENTRIES = 10_000;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private AdventureArchiveService() {}

    public static int export(ServerPlayer player) {
        try {
            Path directory = archiveDirectory(player);
            Files.createDirectories(directory);
            String fileName = "adventure-" + player.getUUID() + "-" + player.serverLevel().getGameTime()
                    + "-" + UUID.randomUUID() + ".json";
            Path target = directory.resolve(fileName);
            JsonObject root = new JsonObject();
            root.addProperty("format", FORMAT);
            root.addProperty("schema", SCHEMA);
            root.addProperty("exportedAt", Instant.now().toString());
            root.addProperty("sourcePlayer", player.getUUID().toString());

            JsonArray quests = new JsonArray();
            for (QuestProgressRecord record : QuestProgressData.get(player.getServer()).forPlayer(player.getUUID())) {
                JsonObject entry = new JsonObject();
                entry.addProperty("id", record.questId());
                entry.addProperty("step", record.stepIndex());
                entry.addProperty("completed", record.completed());
                quests.add(entry);
            }
            root.add("quests", quests);

            PlayerAbilityData abilityData = PlayerAbilityData.get(player.getServer());
            JsonObject abilities = new JsonObject();
            abilities.addProperty("points", abilityData.points(player.getUUID()));
            JsonArray unlocked = new JsonArray();
            abilityData.unlockedAbilities(player.getUUID()).stream().sorted().forEach(unlocked::add);
            abilities.add("unlocked", unlocked);
            root.add("abilities", abilities);

            BuilderWorldData worldData = BuilderWorldData.get(player.getServer());
            JsonArray journal = new JsonArray();
            for (AdventureJournalEntry record : worldData.journalSnapshot()) {
                JsonObject entry = new JsonObject();
                entry.addProperty("id", record.entryId().toString());
                entry.addProperty("category", record.category());
                entry.addProperty("event", record.eventKey());
                entry.addProperty("summary", record.summary());
                entry.addProperty("dimension", record.dimension());
                entry.addProperty("tick", record.gameTick());
                journal.add(entry);
            }
            root.add("journal", journal);

            JsonArray discoveries = new JsonArray();
            for (DiscoveryRecord record : worldData.discoverySnapshot()) {
                JsonObject entry = new JsonObject();
                entry.addProperty("id", record.discoveryId().toString());
                entry.addProperty("key", record.discoveryKey());
                entry.addProperty("dimension", record.dimension());
                entry.addProperty("x", record.x());
                entry.addProperty("y", record.y());
                entry.addProperty("z", record.z());
                entry.addProperty("tick", record.discoveredAtTick());
                entry.addProperty("completed", record.completed());
                discoveries.add(entry);
            }
            root.add("discoveries", discoveries);

            Files.writeString(target, GSON.toJson(root), StandardCharsets.UTF_8);
            player.sendSystemMessage(Component.literal("Adventure history exported: " + fileName));
            player.sendSystemMessage(Component.literal("Saved under this world's ancientbuilders_adventures folder."));
            return 1;
        } catch (Exception error) {
            player.sendSystemMessage(Component.literal("Adventure export failed: " + safeMessage(error)));
            return 0;
        }
    }

    public static int importArchive(ServerPlayer player, String requestedName) {
        try {
            Path source = resolveSafeArchivePath(archiveDirectory(player), requestedName);
            if (!Files.isRegularFile(source)) {
                player.sendSystemMessage(Component.literal("Archive not found in this world's ancientbuilders_adventures folder."));
                return 0;
            }
            long size = Files.size(source);
            if (size <= 0 || size > MAX_FILE_BYTES) {
                player.sendSystemMessage(Component.literal("Archive size is invalid or exceeds 5 MB."));
                return 0;
            }
            JsonElement parsed = JsonParser.parseString(Files.readString(source, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) throw new IllegalArgumentException("Archive root must be an object");
            JsonObject root = parsed.getAsJsonObject();
            if (!root.has("format") || !FORMAT.equals(root.get("format").getAsString())) {
                throw new IllegalArgumentException("This is not an Ancient Builders adventure archive");
            }
            if (!root.has("schema") || root.get("schema").getAsInt() != SCHEMA) {
                throw new IllegalArgumentException("Unsupported archive schema version");
            }

            long tick = player.serverLevel().getGameTime();
            int merged = 0;
            JsonArray quests = boundedArray(root, "quests");
            for (JsonElement element : quests) {
                if (!element.isJsonObject()) continue;
                JsonObject item = element.getAsJsonObject();
                String id = boundedString(item, "id", 48);
                int step = boundedInt(item, "step", 0, 100);
                boolean completed = item.has("completed") && item.get("completed").getAsBoolean();
                merged += QuestProgressData.get(player.getServer()).mergeImported(
                        player.getUUID(), id, step, completed, tick);
            }

            JsonObject abilities = root.has("abilities") && root.get("abilities").isJsonObject()
                    ? root.getAsJsonObject("abilities") : new JsonObject();
            int points = abilities.has("points") ? boundedInt(abilities, "points", 0, 100) : 0;
            Set<String> unlocks = new HashSet<>();
            JsonArray unlocked = boundedArray(abilities, "unlocked");
            for (JsonElement item : unlocked) {
                if (item.isJsonPrimitive()) unlocks.add(item.getAsString());
            }
            merged += PlayerAbilityData.get(player.getServer()).mergeImported(player.getUUID(), points, unlocks);

            List<AdventureJournalEntry> journal = readJournal(boundedArray(root, "journal"));
            List<DiscoveryRecord> discoveries = readDiscoveries(boundedArray(root, "discoveries"));
            merged += BuilderWorldData.get(player.getServer()).mergeAdventureHistory(journal, discoveries);
            player.sendSystemMessage(Component.literal("Adventure archive imported. " + merged + " records merged."));
            player.sendSystemMessage(Component.literal("Existing progress was preserved; old-world ability cooldowns were not imported."));
            return 1;
        } catch (Exception error) {
            player.sendSystemMessage(Component.literal("Adventure import failed: " + safeMessage(error)));
            return 0;
        }
    }

    public static int list(ServerPlayer player) {
        try {
            Path directory = archiveDirectory(player);
            Files.createDirectories(directory);
            List<Path> archives;
            try (var stream = Files.list(directory)) {
                archives = stream.filter(Files::isRegularFile)
                        .filter(path -> path.getFileName().toString().endsWith(".json"))
                        .limit(30).toList();
            }
            player.sendSystemMessage(Component.literal("--- Adventure Archives ---"));
            if (archives.isEmpty()) player.sendSystemMessage(Component.literal("No archives saved yet."));
            for (Path path : archives) player.sendSystemMessage(Component.literal(path.getFileName().toString()));
            return archives.size();
        } catch (IOException error) {
            player.sendSystemMessage(Component.literal("Could not list adventure archives."));
            return 0;
        }
    }

    private static List<AdventureJournalEntry> readJournal(JsonArray array) {
        List<AdventureJournalEntry> results = new ArrayList<>();
        for (int i = 0; i < Math.min(array.size(), MAX_ARRAY_ENTRIES); i++) {
            JsonElement element = array.get(i);
            if (!element.isJsonObject()) continue;
            JsonObject item = element.getAsJsonObject();
            try {
                results.add(new AdventureJournalEntry(UUID.fromString(boundedString(item, "id", 36)),
                        boundedString(item, "category", 48), boundedString(item, "event", 96),
                        boundedString(item, "summary", 512), boundedString(item, "dimension", 128),
                        Math.max(0L, item.get("tick").getAsLong())));
            } catch (RuntimeException ignored) { }
        }
        return results;
    }

    private static List<DiscoveryRecord> readDiscoveries(JsonArray array) {
        List<DiscoveryRecord> results = new ArrayList<>();
        for (int i = 0; i < Math.min(array.size(), MAX_ARRAY_ENTRIES); i++) {
            JsonElement element = array.get(i);
            if (!element.isJsonObject()) continue;
            JsonObject item = element.getAsJsonObject();
            try {
                results.add(new DiscoveryRecord(UUID.fromString(boundedString(item, "id", 36)),
                        boundedString(item, "key", 96), boundedString(item, "dimension", 128),
                        boundedInt(item, "x", -30_000_000, 30_000_000),
                        boundedInt(item, "y", -2_048, 2_048),
                        boundedInt(item, "z", -30_000_000, 30_000_000),
                        Math.max(0L, item.get("tick").getAsLong()),
                        item.has("completed") && item.get("completed").getAsBoolean()));
            } catch (RuntimeException ignored) { }
        }
        return results;
    }

    private static JsonArray boundedArray(JsonObject object, String key) {
        if (!object.has(key) || !object.get(key).isJsonArray()) return new JsonArray();
        JsonArray input = object.getAsJsonArray(key);
        if (input.size() > MAX_ARRAY_ENTRIES) throw new IllegalArgumentException("Archive contains too many " + key + " records");
        return input;
    }

    private static String boundedString(JsonObject object, String key, int maximum) {
        if (!object.has(key) || !object.get(key).isJsonPrimitive()) return "";
        String value = object.get(key).getAsString();
        if (value.length() > maximum) throw new IllegalArgumentException("Archive field is too long: " + key);
        return value;
    }

    private static int boundedInt(JsonObject object, String key, int minimum, int maximum) {
        if (!object.has(key) || !object.get(key).isJsonPrimitive()) return minimum;
        return Math.max(minimum, Math.min(maximum, object.get(key).getAsInt()));
    }

    private static Path archiveDirectory(ServerPlayer player) {
        return player.getServer().getWorldPath(LevelResource.ROOT).resolve("ancientbuilders_adventures");
    }

    private static Path resolveSafeArchivePath(Path directory, String name) {
        if (name == null || !name.matches("[A-Za-z0-9_.-]{1,120}\\.json")) {
            throw new IllegalArgumentException("Use a plain .json filename from the archive folder");
        }
        Path safeDirectory = directory.toRealPath();
        Path resolved = directory.resolve(name).normalize();
        if (!resolved.getParent().equals(directory.normalize())) {
            throw new IllegalArgumentException("Archive path is not allowed");
        }
        if (Files.exists(resolved)) {
            Path realFile = resolved.toRealPath();
            if (!realFile.startsWith(safeDirectory) || !Files.isRegularFile(realFile)) {
                throw new IllegalArgumentException("Archive must be a regular file inside the archive folder");
            }
            return realFile;
        }
        return resolved;
    }

    private static String safeMessage(Exception error) {
        String message = error.getMessage();
        if (message == null || message.isBlank()) return "invalid archive or file access error";
        return message.length() > 160 ? message.substring(0, 160) : message;
    }
}
