package com.ancientbuilders.network;

import com.ancientbuilders.civilization.CivilizationSettlementLogisticsService;
import com.ancientbuilders.civilization.SettlementStockpileRegistry;
import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.data.model.BuilderProfileRecord;
import com.ancientbuilders.data.model.DiscoveryRecord;
import com.ancientbuilders.data.model.RelationshipRecord;
import com.ancientbuilders.family.OffscreenMigrationService;
import com.ancientbuilders.progression.AbilityService;
import com.ancientbuilders.progression.PlayerAbilityData;
import com.ancientbuilders.quest.QuestCatalog;
import com.ancientbuilders.quest.QuestDefinition;
import com.ancientbuilders.quest.QuestProgressData;
import com.ancientbuilders.quest.QuestProgressRecord;
import com.ancientbuilders.society.LivingSocietyData;
import com.ancientbuilders.story.CampaignNarrativeService;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Builds spoiler-bounded, read-only journal pages from authoritative server data.
 * The page whitelist is deliberately finite; a client cannot request arbitrary SavedData keys.
 */
public final class JournalSnapshotService {
    private static final Set<String> PAGES = Set.of("overview", "campaign", "quests", "bonds", "atlas",
            "discoveries", "civilizations", "families", "abilities", "equipment", "diplomacy",
            "research", "supply", "market", "history", "legacy", "travel", "conversations", "side_stories", "milestones");

    private JournalSnapshotService() {}

    public static String normalizePage(String page) {
        String normalized = page == null ? "" : page.toLowerCase(Locale.ROOT).strip();
        return PAGES.contains(normalized) ? normalized : "overview";
    }

    public static JournalPageResponsePayload create(ServerPlayer player, String requestedPage) {
        String page = normalizePage(requestedPage);
        StringBuilder body = new StringBuilder(2_048);
        switch (page) {
            case "campaign" -> campaign(player, body);
            case "quests" -> quests(player, body);
            case "bonds" -> relationships(player, body);
            case "atlas" -> atlas(player, body);
            case "equipment" -> equipment(player, body);
            case "diplomacy" -> diplomacy(player, body);
            case "milestones" -> milestones(player, body);
            case "discoveries" -> discoveries(player, body);
            case "civilizations" -> civilizations(player, body);
            case "families" -> families(player, body);
            case "abilities" -> abilities(player, body);
            case "research" -> research(player, body);
            case "supply" -> supply(player, body);
            case "market" -> market(player, body);
            case "history" -> history(player, body);
            case "legacy" -> legacy(player, body);
            case "travel" -> travel(player, body);
            case "conversations" -> conversations(player, body);
            case "side_stories" -> sideStories(player, body);
            default -> overview(player, body);
        }
        if (body.length() == 0) body.append("No records are available yet. Continue exploring and speaking with residents.");
        String title = switch (page) {
            case "campaign" -> "Campaign Journal";
            case "quests" -> "Quest Journal";
            case "bonds" -> "Relationship Web";
            case "atlas" -> "Known-World Atlas";
            case "equipment" -> "Equipment & Inventory";
            case "diplomacy" -> "Diplomacy & Standing";
            case "discoveries" -> "Discoveries & Field Notes";
            case "civilizations" -> "Civilizations & Factions";
            case "families" -> "Households & Generations";
            case "abilities" -> "Ancient Abilities";
            case "research" -> "Research";
            case "supply" -> "Civilization Supply Ledger";
            case "market" -> "Regional Market";
            case "history" -> "World History";
            case "legacy" -> "Your Legacy";
            case "travel" -> "Household Travel";
            case "conversations" -> "Builder Conversations";
            case "side_stories" -> "Optional Stories";
            case "milestones" -> "Journey Milestones";
            default -> "Adventure Overview";
        };
        return new JournalPageResponsePayload(page, title, body.toString());
    }

    private static void overview(ServerPlayer player, StringBuilder out) {
        BuilderWorldData world = BuilderWorldData.get(player.getServer());
        LivingSocietyData society = LivingSocietyData.get(player.getServer());
        CompoundTag campaign = society.get("main_campaign", player.getUUID().toString()).orElseGet(CompoundTag::new);
        int completedQuests = (int) QuestProgressData.get(player.getServer()).forPlayer(player.getUUID())
                .stream().filter(QuestProgressRecord::completed).count();
        int activeQuests = (int) QuestProgressData.get(player.getServer()).forPlayer(player.getUUID())
                .stream().filter(record -> !record.completed()).count();
        line(out, "Realm: " + player.serverLevel().dimension().location());
        line(out, "Journey time: " + formatTicks(campaign.getLong("playTicks")));
        line(out, "Campaign: chapter " + Math.min(30, Math.max(0, campaign.getInt("chapter"))) + " / 30");
        line(out, "Builder records: " + world.livingBuilderCount() + " living / " + world.builderCount() + " known");
        line(out, "Relationships: " + world.relationshipsFor(player.getUUID()).size());
        line(out, "Discoveries: " + world.discoveryCount() + " world records");
        line(out, "Quests: " + activeQuests + " active · " + completedQuests + " completed");
        line(out, "Journal entries: " + world.journalEntryCount());
        line(out, "Settlements: " + society.count("civilization_settlement") + " recorded across the realms");
        line(out, "Use the tabs above to inspect the details stored for this world.");
    }

    private static void campaign(ServerPlayer player, StringBuilder out) {
        CompoundTag record = LivingSocietyData.get(player.getServer())
                .get("main_campaign", player.getUUID().toString()).orElseGet(CompoundTag::new);
        int chapter = Math.max(0, Math.min(30, record.getInt("chapter")));
        line(out, "Progress: " + chapter + " / 30 chapters");
        line(out, "Recorded play time: " + formatTicks(record.getLong("playTicks")));
        line(out, "The final meeting is gated by the adventure's discoveries and the 100-hour journey condition.");
        line(out, "Legacy paths:");
        for (String score : List.of("knowledge", "care", "harmony", "resolve", "exploration", "reflection")) {
            line(out, "  " + title(score) + ": " + Math.max(0, record.getInt("score_" + score)));
        }
        line(out, "Unlocked chapter decisions:");
        for (int i = 0; i < chapter; i++) {
            String choice = record.getString("story_" + i + "_choice");
            line(out, "  Chapter " + (i + 1) + ": " + (choice.isBlank() ? "decision pending" : "decision recorded"));
        }
        CampaignNarrativeService.appendJournalStatus(player, out);
        for (String marker : CampaignNarrativeService.journalDecisionMarkers(player)) line(out, marker);
    }

    private static void quests(ServerPlayer player, StringBuilder out) {
        List<QuestProgressRecord> records = QuestProgressData.get(player.getServer()).forPlayer(player.getUUID());
        Map<String, QuestProgressRecord> byId = new LinkedHashMap<>();
        records.forEach(record -> byId.put(record.questId(), record));
        long completed = records.stream().filter(QuestProgressRecord::completed).count();
        long active = records.stream().filter(record -> !record.completed()).count();
        line(out, "Active: " + active + " · Completed: " + completed + " · Catalog: " + QuestCatalog.all().size());
        if (records.isEmpty()) line(out, "No quest chain has been started yet. Explore ancient sites and meet residents.");
        records.stream().sorted(Comparator.comparing(QuestProgressRecord::completed)
                        .thenComparing(QuestProgressRecord::questId)).limit(28).forEach(record -> {
            QuestDefinition definition = QuestCatalog.find(record.questId()).orElse(null);
            if (definition == null) return;
            String state = record.completed() ? "COMPLETE" : "IN PROGRESS";
            line(out, state + " · " + definition.title());
            line(out, "  " + definition.description());
            if (!record.completed()) {
                int objectiveIndex = Math.min(record.stepIndex(), definition.objectives().size() - 1);
                line(out, "  Current: " + definition.objectives().get(objectiveIndex).description()
                        + " (" + record.stepIndex() + "/" + definition.objectives().size() + ")");
            }
        });
        int offered = 0;
        for (QuestDefinition definition : QuestCatalog.all()) {
            if (offered >= 3) break;
            if (byId.containsKey(definition.id())) continue;
            line(out, "AVAILABLE · " + definition.title());
            line(out, "  " + definition.description());
            line(out, "  First objective: " + definition.objectives().get(0).description());
            String label = safeMarker(definition.title());
            line(out, "@@DECISION|quest_start|" + definition.id() + "|start|Start: " + label + "@@");
            offered++;
        }
        if (offered == 0) line(out, "Every currently defined quest chain has been started or completed.");
        line(out, "Quest starts are recorded by the server. Only validated world events advance objectives.");
    }

    private static void relationships(ServerPlayer player, StringBuilder out) {
        BuilderWorldData world = BuilderWorldData.get(player.getServer());
        Map<UUID, String> names = new LinkedHashMap<>();
        for (BuilderProfileRecord profile : world.builderSnapshot()) names.put(profile.builderId(), profile.profileLabel());
        List<RelationshipRecord> records = world.relationshipsFor(player.getUUID());
        line(out, "Known connections: " + records.size());
        if (records.isEmpty()) line(out, "Relationships form through repeated encounters, conversation, help and observed choices.");
        records.stream().limit(30).forEach(relation -> {
            UUID other = relation.firstParticipantId().equals(player.getUUID())
                    ? relation.secondParticipantId() : relation.firstParticipantId();
            String label = safeMarker(names.getOrDefault(other, "Known participant"));
            line(out, "@@BOND|" + relation.affinity() + "|" + relation.trust() + "|"
                    + safeMarker(relation.relationshipType()) + "|" + label + "@@");
            line(out, label + " · " + relation.relationshipType());
            line(out, "  Affinity " + relation.affinity() + " · Trust " + relation.trust());
        });
        line(out, "The centre of the web is you. Edges show recorded connections; no relationship is inferred from proximity alone.");
    }

    private static void atlas(ServerPlayer player, StringBuilder out) {
        String dimension = player.serverLevel().dimension().location().toString();
        int originX = player.blockPosition().getX();
        int originZ = player.blockPosition().getZ();
        line(out, "Realm: " + dimension + " · map centre: your current position");
        line(out, "@@ATLAS_ORIGIN|" + originX + "|" + originZ + "@@");
        int shown = 0;
        List<CompoundTag> settlements = LivingSocietyData.get(player.getServer()).list("civilization_settlement").stream()
                .filter(tag -> dimension.equals(tag.getString("dimension")))
                .sorted(Comparator.comparing(tag -> tag.getString("faction"))).toList();
        for (CompoundTag settlement : settlements) {
            if (shown >= 24) break;
            net.minecraft.core.BlockPos centre = net.minecraft.core.BlockPos.of(settlement.getLong("center"));
            int dx = centre.getX() - originX;
            int dz = centre.getZ() - originZ;
            if ((long) dx * dx + (long) dz * dz > 1_024L * 1_024L) continue;
            String faction = safeMarker(settlement.getString("faction"));
            line(out, "@@ATLAS|" + centre.getX() + "|" + centre.getZ() + "|settlement|" + faction + "@@");
            line(out, "Settlement · " + faction + " · " + dx + ", " + dz + " from you · "
                    + Math.max(0, settlement.getInt("residentCount")) + " registered residents");
            shown++;
        }
        for (DiscoveryRecord discovery : BuilderWorldData.get(player.getServer()).discoverySnapshot()) {
            if (shown >= 36) break;
            if (!dimension.equals(discovery.dimension())) continue;
            int dx = discovery.x() - originX;
            int dz = discovery.z() - originZ;
            if ((long) dx * dx + (long) dz * dz > 1_024L * 1_024L) continue;
            String label = safeMarker(title(discovery.discoveryKey()));
            line(out, "@@ATLAS|" + discovery.x() + "|" + discovery.z() + "|discovery|" + label + "@@");
            line(out, "Discovery · " + label + " · " + dx + ", " + dz + " from you"
                    + (discovery.completed() ? " · investigated" : " · not yet investigated"));
            shown++;
        }
        line(out, "Mapped points: " + shown + " · range: 1,024 blocks · only recorded settlements and discovered sites are shown.");
        if (shown == 0) line(out, "No settlements or discoveries have been recorded near this location yet. Explore to reveal places on the atlas.");
    }

    private static void milestones(ServerPlayer player, StringBuilder out) {
        BuilderWorldData world = BuilderWorldData.get(player.getServer());
        LivingSocietyData society = LivingSocietyData.get(player.getServer());
        QuestProgressData progress = QuestProgressData.get(player.getServer());
        CompoundTag legacy = society.get("civilization_player", player.getUUID().toString()).orElseGet(CompoundTag::new);
        CompoundTag campaign = society.get("main_campaign", player.getUUID().toString()).orElseGet(CompoundTag::new);
        List<QuestProgressRecord> quests = progress.forPlayer(player.getUUID());
        long completed = quests.stream().filter(QuestProgressRecord::completed).count();
        long active = quests.stream().filter(record -> !record.completed()).count();
        int relationships = world.relationshipsFor(player.getUUID()).size();
        int discoveries = legacy.getInt("discoveries");
        int peacefulResolutions = legacy.getInt("bossResolutions");
        int research = legacy.getInt("researchTotal");
        int properties = legacy.getInt("properties");
        int diplomacy = legacy.getInt("diplomacy");
        int chapter = Math.max(0, Math.min(30, campaign.getInt("chapter")));
        long hours = Math.max(0L, campaign.getLong("playTicks")) / 72_000L;
        line(out, "A record of what you have actually done. These are derived from saved world and player records; no hidden story conditions are exposed.");
        milestone(out, "First recorded connection", relationships >= 1, relationships + " known relationship(s)");
        milestone(out, "Ten discoveries", discoveries >= 10, discoveries + "/10 discoveries");
        milestone(out, "Twenty discoveries", discoveries >= 20, discoveries + "/20 discoveries");
        milestone(out, "Forty discoveries", discoveries >= 40, discoveries + "/40 discoveries");
        milestone(out, "First peaceful guardian resolution", peacefulResolutions >= 1, peacefulResolutions + " peaceful resolution(s)");
        milestone(out, "Six guardian resolutions", peacefulResolutions >= 6, peacefulResolutions + "/6 recorded resolutions");
        milestone(out, "Research apprentice", research >= 10, research + "/10 research points");
        milestone(out, "Research scholar", research >= 50, research + "/50 research points");
        milestone(out, "First restoration", properties >= 1, properties + " restored property/properties");
        milestone(out, "Diplomatic standing", diplomacy >= 10, diplomacy + "/10 diplomacy points");
        milestone(out, "Ten completed quest chains", completed >= 10, completed + "/10 completed · " + active + " active");
        milestone(out, "Halfway through the main chapters", chapter >= 15, chapter + "/30 chapters");
        milestone(out, "All authored main chapters", chapter >= 30, chapter + "/30 chapters");
        milestone(out, "The long journey", hours >= 100, hours + "/100 recorded hours");
        line(out, "Recorded society size: " + society.count("civilization_settlement") + " settlements · "
                + society.count("family_household") + " households · " + world.livingBuilderCount() + " living Builders.");
        line(out, "This page is a progress ledger, not a hidden ending guide. It does not reveal undiscovered story names or conditions.");
    }

    private static void milestone(StringBuilder out, String name, boolean complete, String progress) {
        line(out, (complete ? "✓ " : "○ ") + name + " · " + progress);
    }

    private static void equipment(ServerPlayer player, StringBuilder out) {
        line(out, "Equipment is read from your current server inventory; this page does not change or consume items.");
        line(out, "Armour:");
        for (net.minecraft.world.entity.EquipmentSlot slot : List.of(
                net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET)) {
            net.minecraft.world.item.ItemStack stack = player.getItemBySlot(slot);
            line(out, "  " + title(slot.getName()) + ": " + (stack.isEmpty() ? "Empty" : itemLabel(stack)));
        }
        net.minecraft.world.item.ItemStack offhand = player.getOffhandItem();
        line(out, "Off-hand: " + (offhand.isEmpty() ? "Empty" : itemLabel(offhand)));
        Map<String, Integer> totals = new LinkedHashMap<>();
        for (net.minecraft.world.item.ItemStack stack : player.getInventory().items) {
            if (stack.isEmpty()) continue;
            totals.merge(itemLabel(stack), stack.getCount(), Integer::sum);
        }
        line(out, "Main inventory · " + totals.size() + " distinct item stacks:");
        if (totals.isEmpty()) line(out, "  No carried items.");
        totals.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry::getKey)).limit(20)
                .forEach(entry -> line(out, "  " + entry.getKey() + " × " + entry.getValue()));
        line(out, "This is a snapshot, not a storage container. Items in chests and settlement reserves are shown on the Supply page.");
    }

    private static String itemLabel(net.minecraft.world.item.ItemStack stack) {
        String name = stack.getHoverName().getString();
        if (stack.isDamageableItem()) {
            int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
            return name + " · durability " + remaining + "/" + stack.getMaxDamage();
        }
        return name;
    }

    private static void diplomacy(ServerPlayer player, StringBuilder out) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String dimension = player.serverLevel().dimension().location().toString();
        CompoundTag standing = data.get("civilization_player", player.getUUID().toString()).orElseGet(CompoundTag::new);
        line(out, "Your recorded diplomacy score: " + standing.getInt("diplomacy"));
        line(out, "Discoveries: " + standing.getInt("discoveries") + " · peaceful boss resolutions: "
                + standing.getInt("bossResolutions"));
        List<CompoundTag> factions = data.list("civilization_faction").stream()
                .filter(tag -> dimension.equals(tag.getString("dimension")))
                .sorted(Comparator.comparing(tag -> tag.getString("name"))).limit(16).toList();
        line(out, "Known regional factions: " + factions.size() + " · current realm only");
        if (factions.isEmpty()) line(out, "No regional faction ledger is known here yet.");
        for (CompoundTag faction : factions) {
            line(out, faction.getString("name") + " · " + faction.getString("state"));
            line(out, "  Trade " + faction.getInt("trade") + "/100 · tension " + faction.getInt("tension")
                    + "/100 · prosperity " + faction.getInt("prosperity") + " · technology " + faction.getInt("technology"));
        }
        line(out, "Faction tension is a regional simulation value, not a personal friendship score. Individual Builder bonds remain on the Bonds page.");
    }

    private static String safeMarker(String value) {
        if (value == null || value.isBlank()) return "Unknown";
        return value.replace('|', '/').replace('\n', ' ').replace('\r', ' ').replace('@', ' ')
                .substring(0, Math.min(64, value.length()));
    }

    private static void discoveries(ServerPlayer player, StringBuilder out) {
        BuilderWorldData world = BuilderWorldData.get(player.getServer());
        List<DiscoveryRecord> records = world.discoverySnapshot();
        long completed = records.stream().filter(DiscoveryRecord::completed).count();
        line(out, "Recorded sites: " + records.size() + " · completed investigations: " + completed);
        records.stream().sorted(Comparator.comparingLong(DiscoveryRecord::discoveredAtTick).reversed())
                .limit(32).forEach(record -> {
                    line(out, (record.completed() ? "Investigated" : "Recorded") + " · " + title(record.discoveryKey()));
                    line(out, "  " + record.dimension() + " at " + record.x() + ", " + record.y() + ", " + record.z());
                });
    }

    private static void civilizations(ServerPlayer player, StringBuilder out) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        List<CompoundTag> factions = data.list("civilization_faction");
        line(out, "Known factions: " + factions.size() + " · Settlements: " + data.count("civilization_settlement"));
        factions.stream().sorted(Comparator.comparing(tag -> tag.getString("dimension")))
                .limit(18).forEach(faction -> {
                    line(out, faction.getString("name") + " · " + faction.getString("dimension"));
                    line(out, "  Population " + faction.getInt("population") + " · prosperity " + faction.getInt("prosperity")
                            + " · technology " + faction.getInt("technology") + " · tension " + faction.getInt("tension"));
                    line(out, "  State: " + faction.getString("state") + " · tradition: " + faction.getString("tradition"));
                });
        if (factions.isEmpty()) line(out, "Factions will be recorded as the civilization systems initialise in each realm.");
    }

    private static void families(ServerPlayer player, StringBuilder out) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String dimension = player.serverLevel().dimension().location().toString();
        List<CompoundTag> members = data.list("family_member").stream()
                .filter(tag -> dimension.equals(tag.getString("dimension")))
                .sorted(Comparator.comparingInt(tag -> tag.getInt("generation"))).limit(28).toList();
        line(out, "Households: " + data.count("family_household") + " · registered family members: " + data.count("family_member"));
        if (members.isEmpty()) line(out, "No family members are currently recorded in this realm. Household records appear as Builders establish families.");
        for (CompoundTag member : members) {
            line(out, member.getString("name") + " · " + member.getString("role") + " · generation " + member.getInt("generation"));
            line(out, "  Age " + member.getInt("ageDays") + " days · " + (member.getBoolean("alive") ? "living" : "remembered deceased"));
            if (member.contains("lastFamilyEvent")) line(out, "  Recent family event: " + member.getString("lastFamilyEvent"));
        }
        List<CompoundTag> households = data.list("family_household").stream()
                .filter(tag -> dimension.equals(tag.getString("dimension")))
                .sorted(Comparator.comparingLong((CompoundTag tag) -> tag.getLong("lastLifeEventDay")).reversed())
                .limit(8).toList();
        for (CompoundTag household : households) {
            net.minecraft.nbt.ListTag events = household.getList("lifeEvents", net.minecraft.nbt.Tag.TAG_COMPOUND);
            if (events.isEmpty()) continue;
            line(out, "Household history · " + household.getString("founderName"));
            for (int index = Math.max(0, events.size() - 2); index < events.size(); index++) {
                CompoundTag event = events.getCompound(index);
                line(out, "  Day " + event.getLong("day") + " · " + event.getString("summary"));
            }
        }
    }

    private static void abilities(ServerPlayer player, StringBuilder out) {
        PlayerAbilityData data = PlayerAbilityData.get(player.getServer());
        line(out, "Ability points: " + data.points(player.getUUID()));
        line(out, "Unlocked: " + data.unlockedAbilities(player.getUUID()).size());
        for (String entry : AbilityService.journalLines(player)) line(out, entry);
    }

    private static void research(ServerPlayer player, StringBuilder out) {
        CompoundTag record = LivingSocietyData.get(player.getServer())
                .get("civilization_research", player.getUUID().toString()).orElseGet(CompoundTag::new);
        line(out, "Research tracks are advanced through activated memory anchors and related studies.");
        for (String track : List.of("engineering", "mysticism", "memory", "linguistics", "nether_studies", "end_studies")) {
            line(out, title(track) + ": " + Math.max(0, record.getInt(track)) + " / 100");
        }
    }

    private static void supply(ServerPlayer player, StringBuilder out) {
        String dimension = player.serverLevel().dimension().location().toString();
        List<CompoundTag> factions = LivingSocietyData.get(player.getServer()).list("civilization_faction").stream()
                .filter(tag -> dimension.equals(tag.getString("dimension"))).toList();
        if (factions.isEmpty()) {
            line(out, "No supply ledger is established for this realm yet.");
            return;
        }
        LivingSocietyData society = LivingSocietyData.get(player.getServer());
        CompoundTag transit = society.get("settlement_logistics_transit", "global").orElseGet(CompoundTag::new);
        ListTag shipments = transit.getList("shipments", Tag.TAG_COMPOUND);
        for (CompoundTag faction : factions) {
            String crisisResponse = faction.getString("crisisResponse");
            if (crisisResponse.isBlank()) crisisResponse = "normal";
            line(out, faction.getString("name") + " · " + faction.getString("supplyState")
                    + " · response " + crisisResponse.replace('_', ' '));
            int pendingShipments = 0;
            long pendingCargo = 0L;
            long nextArrival = Long.MAX_VALUE;
            for (int index = 0; index < shipments.size(); index++) {
                CompoundTag shipment = shipments.getCompound(index);
                if (!dimension.equals(shipment.getString("dimension"))
                        || !faction.getString("name").equals(shipment.getString("faction"))) continue;
                pendingShipments++;
                pendingCargo += Math.max(0, shipment.getInt("amount"));
                nextArrival = Math.min(nextArrival, shipment.getLong("arrivalDay"));
            }
            line(out, "  In transit: " + pendingShipments + " shipment(s) · " + pendingCargo
                    + " reserve units" + (nextArrival == Long.MAX_VALUE ? "" : " · next arrival day " + nextArrival));
            int shownShipments = 0;
            for (int index = 0; index < shipments.size() && shownShipments < 4; index++) {
                CompoundTag shipment = shipments.getCompound(index);
                if (!dimension.equals(shipment.getString("dimension"))
                        || !faction.getString("name").equals(shipment.getString("faction"))) continue;
                String source = shortSettlementKey(shipment.getString("source"), dimension);
                String destination = shortSettlementKey(shipment.getString("destination"), dimension);
                String routeStatus = shipment.getString("routeStatus");
                if (routeStatus.isBlank()) routeStatus = "in_transit";
                String physicalActor = shipment.getString("physicalActorUuid").isBlank()
                        ? "cart awaits a naturally loaded route segment" : "visible cart actor recorded";
                long departureTime = shipment.contains("departureGameTime")
                        ? shipment.getLong("departureGameTime") : shipment.getLong("departureDay") * 24_000L;
                long arrivalTime = shipment.contains("arrivalGameTime")
                        ? shipment.getLong("arrivalGameTime") : shipment.getLong("arrivalDay") * 24_000L;
                long now = player.getServer().overworld().getDayTime();
                int progressPercent = CaravanRouteGeometry.progressPercent(departureTime, arrivalTime, now);
                long remainingDays = CaravanRouteGeometry.remainingDays(arrivalTime, now);
                line(out, "    Route " + source + " → " + destination + " · "
                        + shipment.getInt("amount") + " " + shipment.getString("resource")
                        + " · " + routeStatus.replace('_', ' ')
                        + " · " + progressPercent + "% travelled"
                        + " · " + (remainingDays == 0L ? "arrival due" : "~" + remainingDays + " day(s) remaining")
                        + " · arrives day " + shipment.getLong("arrivalDay")
                        + " · " + physicalActor
                        + (shipment.getInt("delayCount") > 0 ? " · delays " + shipment.getInt("delayCount") : ""));
                shownShipments++;
            }
            for (String resource : List.of("food", "timber", "stone", "metal", "arcane")) {
                line(out, "  " + title(resource) + " reserve total (stored + in transit): "
                        + faction.getInt("supply_" + resource) + " · +" + faction.getInt("production_" + resource)
                        + " produced · -" + faction.getInt("consumption_" + resource) + " consumed per day");
            }
            line(out, "  Producers: growers " + faction.getInt("producer_growers") + " · stoneworkers "
                    + faction.getInt("producer_stoneworkers") + " · craftspeople " + faction.getInt("producer_craftspeople")
                    + " · scholars " + faction.getInt("producer_scholars"));
            line(out, "  Off-screen focus: research " + faction.getInt("autonomyResearchFocus")
                    + " · diplomacy " + faction.getInt("autonomyDiplomacyFocus")
                    + " · defence " + faction.getInt("autonomyDefenceFocus")
                    + " · supply " + faction.getInt("autonomySupplyFocus"));
        }
        List<CompoundTag> settlements = society.list("civilization_settlement").stream()
                .filter(tag -> dimension.equals(tag.getString("dimension")))
                .sorted(Comparator.comparing(CivilizationSettlementLogisticsService::recordKey)).limit(12).toList();
        for (CompoundTag settlement : settlements) {
            CompoundTag logistics = society.get("settlement_logistics",
                    CivilizationSettlementLogisticsService.recordKey(settlement)).orElse(null);
            if (logistics == null) continue;
            if (settlement.getBoolean("infrastructureSurveyComplete")) {
                line(out, "Physical site survey · farms " + settlement.getInt("infrastructureFarmTiles")
                        + " tiles / " + settlement.getInt("infrastructureGrowingCrops") + " crops · workstations "
                        + settlement.getInt("infrastructureWorkstations") + " · forges "
                        + settlement.getInt("infrastructureForgeSites") + " · archives "
                        + settlement.getInt("infrastructureArchiveSites") + " · storage "
                        + settlement.getInt("infrastructureStorageContainers") + " · registered extra barrels "
                        + SettlementStockpileRegistry.registeredCount(society, settlement));
                line(out, "  Physical stock observed (not added to reserve): food " + settlement.getInt("physical_food")
                        + " · timber " + settlement.getInt("physical_timber") + " · stone "
                        + settlement.getInt("physical_stone") + " · metal " + settlement.getInt("physical_metal")
                        + " · arcane " + settlement.getInt("physical_arcane")
                        + (settlement.getBoolean("physicalStockSnapshotStale") ? " · snapshot may be stale until all stock chunks load" : ""));
            } else {
                line(out, "Physical site survey pending · visit the settlement while its chunks are loaded.");
            }
            line(out, "Settlement reserve ledger · " + settlement.getString("faction") + " · residents "
                    + settlement.getInt("residentCount") + " · food " + logistics.getInt("food")
                    + " · timber " + logistics.getInt("timber") + " · stone " + logistics.getInt("stone")
                    + " · metal " + logistics.getInt("metal") + " · arcane " + logistics.getInt("arcane"));
            CompoundTag physicalProduction = society.get("settlement_physical_production",
                    CivilizationSettlementLogisticsService.recordKey(settlement)).orElseGet(CompoundTag::new);
            line(out, "  Resident production batches: " + physicalProduction.getInt("totalBatches")
                    + " total / " + physicalProduction.getInt("batchesToday") + " today"
                    + (physicalProduction.getString("lastOccupation").isBlank() ? " · no recorded batches" : " · latest "
                    + physicalProduction.getString("lastOccupation") + " → " + physicalProduction.getString("lastOutput")));
            ListTag routes = logistics.getList("recentRoutes", Tag.TAG_COMPOUND);
            if (!routes.isEmpty()) {
                CompoundTag recent = routes.getCompound(routes.size() - 1);
                line(out, "  Latest caravan: " + recent.getString("direction") + " "
                        + recent.getInt("amount") + " " + recent.getString("resource") + " · day " + recent.getLong("day"));
            }
        }
        List<CompoundTag> physicalCargo = society.list("physical_cargo_shipment").stream()
                .filter(shipment -> dimension.equals(shipment.getString("dimension")))
                .sorted(Comparator.comparingLong(shipment -> shipment.getLong("createdGameTime"))).toList();
        long physicalItemsInTransit = physicalCargo.stream()
                .filter(shipment -> shipment.getBoolean("sourceDebitVerified")
                        && !"DELIVERED".equals(shipment.getString("status"))
                        && !"ABORTED_UNCHANGED".equals(shipment.getString("status")))
                .mapToLong(shipment -> Math.max(0, shipment.getInt("amount"))).sum();
        long physicalAwaitingSourceCheck = physicalCargo.stream()
                .filter(shipment -> !shipment.getBoolean("sourceDebitVerified")
                        && !"DELIVERED".equals(shipment.getString("status"))
                        && !"ABORTED_UNCHANGED".equals(shipment.getString("status"))).count();
        long physicalDelivered = physicalCargo.stream()
                .filter(shipment -> "DELIVERED".equals(shipment.getString("status"))).count();
        long physicalNeedsReview = physicalCargo.stream()
                .filter(shipment -> shipment.getString("status").contains("REVIEW_REQUIRED")).count();
        line(out, "PHYSICAL ITEM CARGO · " + physicalCargo.size() + " recorded shipment(s) · "
                + physicalItemsInTransit + " source-debited items in transit/awaiting handoff · "
                + physicalAwaitingSourceCheck + " dispatch(es) awaiting source verification · "
                + physicalDelivered + " delivered · " + physicalNeedsReview + " require review.");
        int physicalShown = 0;
        for (int index = physicalCargo.size() - 1; index >= 0 && physicalShown < 4; index--) {
            CompoundTag shipment = physicalCargo.get(index);
            String recovery = shipment.getString("recoveryResolution");
            line(out, "  " + shipment.getString("itemId") + " ×" + shipment.getInt("amount")
                    + " · " + shipment.getString("status").replace('_', ' ')
                    + " · " + BlockPos.of(shipment.getLong("sourcePos")).toShortString()
                    + " → " + BlockPos.of(shipment.getLong("destinationPos")).toShortString()
                    + (recovery.isBlank() ? "" : " · review " + recovery));
            physicalShown++;
        }
        line(out, "Caravans redistribute existing abstract reserves between settlements of the same faction and realm. Those reserve shipments are distinct from physical item cargo.");
        line(out, "Physical cargo uses a chest minecart containing the actual removed ItemStacks. The source barrel is fingerprinted before/after debit; delivery journals the cart and destination barrel before/after handoff. It travels only within the same dimension/faction and only across naturally loaded safe terrain. Unloaded terrain is never force-loaded.");
        line(out, "Mixed or unknown transfer states are frozen for review, not auto-repaired. Physical cargo is not merged into abstract faction reserves. Use /ancientbuilders stockpile destinations, dispatch <index> <item_id> <amount>, and cargo to manage or inspect these shipments.");
        line(out, "Physical site surveys inspect loaded prefab farms, workstations and designated storage barrels. Observed chest stock is separate from abstract reserves; physical items are never silently consumed or credited.");
        line(out, "PLAYER CONTRIBUTION · Near an activated settlement (within 64 blocks), donate up to eight matching inventory items. The server checks reserve capacity before consuming anything.");
        for (String resource : List.of("food", "timber", "stone", "metal", "arcane")) {
            line(out, "@@DECISION|supply_donate|" + resource + "|8|Donate up to 8 " + resource + "@@");
        }
    }

    private static void market(ServerPlayer player, StringBuilder out) {
        List<com.ancientbuilders.civilization.CivilizationTradeService.MarketOffer> offers =
                com.ancientbuilders.civilization.CivilizationTradeService.journalOffers(player);
        if (offers.isEmpty()) {
            line(out, "No regional market is established in this realm yet. Discover or activate a civilization settlement first.");
            return;
        }
        line(out, "Current-realm market · prices are per item · currency: gold nuggets.");
        int shown = 0;
        for (var offer : offers) {
            if (shown >= 3) break;
            line(out, offer.label() + " · stock " + offer.stock() + " · buy " + offer.buyPrice()
                    + " nuggets · sell " + offer.sellPrice() + " nuggets · you carry " + offer.owned());
            String item = safeMarker(offer.label());
            if (offer.stock() > 0) {
                line(out, "@@DECISION|market_trade|" + offer.id() + "|buy|Buy 1 " + item + "@@");
            }
            if (offer.owned() > 0) {
                line(out, "@@DECISION|market_trade|" + offer.id() + "|sell|Sell 1 " + item + "@@");
            }
            shown++;
        }
        line(out, "Every journal trade exchanges one item. Stock is moved from realm reserves; the market does not create goods. Server-side checks validate stock, item ownership and gold nuggets.");
    }

    private static void history(ServerPlayer player, StringBuilder out) {
        List<com.ancientbuilders.data.model.AdventureJournalEntry> entries =
                BuilderWorldData.get(player.getServer()).recentJournalEntries(35);
        line(out, "Showing the latest " + entries.size() + " of " + BuilderWorldData.get(player.getServer()).journalEntryCount() + " world journal entries.");
        for (var entry : entries) {
            line(out, "[" + title(entry.category()) + "] " + entry.summary());
            line(out, "  " + entry.dimension() + " · world tick " + entry.gameTick());
        }
    }

    private static void legacy(ServerPlayer player, StringBuilder out) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        CompoundTag legacy = data.get("civilization_player", player.getUUID().toString()).orElseGet(CompoundTag::new);
        CompoundTag campaign = data.get("main_campaign", player.getUUID().toString()).orElseGet(CompoundTag::new);
        line(out, "Discoveries: " + legacy.getInt("discoveries"));
        line(out, "Boss resolutions: " + legacy.getInt("bossResolutions"));
        line(out, "Research: " + legacy.getInt("researchTotal") + " · diplomacy: " + legacy.getInt("diplomacy"));
        line(out, "Claimed properties: " + legacy.getInt("properties") + " · days in world: " + legacy.getInt("daysInWorld"));
        line(out, "Recorded path scores:");
        for (String path : List.of("knowledge", "care", "harmony", "resolve", "exploration", "reflection")) {
            line(out, "  " + title(path) + ": " + campaign.getInt("score_" + path));
        }
        CompoundTag choices = data.get("player_choice_ledger", player.getUUID().toString()).orElseGet(CompoundTag::new);
        line(out, "Recorded narrative decisions with persistent consequence entries: " + choices.getInt("choiceCount"));
    }

    private static void travel(ServerPlayer player, StringBuilder out) {
        List<CompoundTag> routes = LivingSocietyData.get(player.getServer()).list("household_migration").stream()
                .filter(tag -> tag.getBoolean("travelling") || tag.getBoolean("arrived"))
                .limit(24).toList();
        line(out, "Active or recently completed long-distance household journeys: " + routes.size());
        for (CompoundTag route : routes) {
            line(out, route.getString("source") + " → " + route.getString("destination"));
            line(out, "  " + route.getString("stage") + " · " + route.getInt("progress") + "%");
        }
        line(out, "Physical migration waits for natural source-chunk loading and an already-loaded destination chunk.");
    }

    private static void sideStories(ServerPlayer player, StringBuilder out) {
        List<String> rows = com.ancientbuilders.story.SideStoryService.journalLines(player);
        line(out, "Discovered optional story records: " + rows.stream().filter(row -> row.startsWith("[Decision")
                || row.startsWith("[Recorded]")).count());
        for (String row : rows) line(out, row);
        for (String marker : com.ancientbuilders.story.SideStoryService.journalDecisionMarkers(player)) line(out, marker);
        line(out, "Undiscovered story titles and hidden conditions are intentionally not shown here.");
    }

    private static void conversations(ServerPlayer player, StringBuilder out) {
        line(out, com.ancientbuilders.ai.AiDialogueService.capacityStatus());
        line(out, com.ancientbuilders.ai.AiDialogueService.providerHealthStatus());
        line(out, "AI text cannot issue game commands or change world state. The server validates all choices and actions.");
        List<String> turns = com.ancientbuilders.dialogue.DialogueHistoryService.journalLines(player, 16);
        line(out, "Saved individual conversations: " + turns.size() / 2 + " of the most recent turns.");
        if (turns.isEmpty()) {
            line(out, "No completed Builder conversations have been saved yet. Speak to a resident to begin a remembered conversation.");
            return;
        }
        for (String turn : turns) line(out, turn);
        line(out, "Conversation memory is kept in this world save and separated by Builder identity.");
    }

    private static String shortSettlementKey(String key, String dimension) {
        String prefix = dimension + "|";
        return key.startsWith(prefix) ? key.substring(prefix.length()) : key;
    }

    private static String title(String value) {
        if (value == null || value.isBlank()) return "Unknown";
        String[] words = value.replace(':', ' ').replace('_', ' ').split("\\s+");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.isBlank()) continue;
            if (result.length() > 0) result.append(' ');
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return result.toString();
    }

    private static String formatTicks(long ticks) {
        long minutes = Math.max(0, ticks) / 1_200L;
        return (minutes / 60) + "h " + (minutes % 60) + "m";
    }

    private static void line(StringBuilder builder, String value) {
        if (builder.length() >= 11_800) return;
        String safe = value == null ? "" : value.replace('\u00a7', ' ').replace('\r', ' ')
                .replaceAll("[\\p{Cntrl}&&[^\\n\\t]]", " ");
        builder.append(safe, 0, Math.min(safe.length(), Math.max(0, 11_800 - builder.length()))).append('\n');
    }
}
