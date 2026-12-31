#!/usr/bin/env python3
"""Source-level integration guards for the 0.36.0 milestone."""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[2]


def require(condition: bool, message: str) -> None:
    if not condition:
        raise SystemExit(f"FAIL: {message}")


properties = (ROOT / "gradle.properties").read_text(encoding="utf-8")
require(re.search(r"^mod_version=0\.36\.0$", properties, re.M) is not None,
        "gradle.properties must declare milestone 0.36.0")
commands = (ROOT / "src/main/java/com/ancientbuilders/command/BuilderCommands.java").read_text(encoding="utf-8")
require("development build v0.36.0" in commands,
        "the in-game status command must report the packaged source version")

# 0.36.0 canon roster, Indra/Airavata, Story Mode companions and final-war wiring.
roster_path = ROOT / "src/main/java/com/ancientbuilders/simulation/SpecialBuilderCharacter.java"
roster = roster_path.read_text(encoding="utf-8")
roster_ids = re.findall(r"^\s+([A-Z][A-Z0-9_]*)\(\"", roster, re.M)
require(len(roster_ids) == 20 and len(roster_ids) == len(set(roster_ids)),
        f"special character roster must contain 20 unique canon-approved entries (found {len(roster_ids)})")
for required_character in ("INDRA", "DREADLORD", "JESSE", "PETRA", "OLIVIA", "AXEL", "LUKAS",
                           "GABRIEL", "ELLEGAARD", "MAGNUS", "SOREN", "IVOR", "APAM_NAPAT",
                           "TRITA_APTYA", "AHI_BUDHNYA", "RBHUS"):
    require(required_character in roster_ids, f"missing canon roster entry {required_character}")
require(not any(name in roster_ids for name in ("AGNI", "VAYU", "VARUNA")),
        "the explicitly excluded major Devas must not be added to the named-character roster")
profiles = (ROOT / "src/main/java/com/ancientbuilders/simulation/SpecialBuilderProfileCatalog.java").read_text(encoding="utf-8")
require(all(name.lower() in profiles.lower() for name in ("indra", "dreadlord", "jesse", "ivor")),
        "the named cast must have character-specific dialogue guidance")
entity_types = (ROOT / "src/main/java/com/ancientbuilders/entity/ModEntityTypes.java").read_text(encoding="utf-8")
require("AIRAVATA" in entity_types and "REUBEN" in entity_types and "BUILDER = ANCIENT_BUILDER" in entity_types,
        "Airavata, Reuben and the legacy Builder entity alias must be registered")
airavata = (ROOT / "src/main/java/com/ancientbuilders/entity/AiravataEntity.java").read_text(encoding="utf-8")
require("isInvulnerableTo" not in airavata and "SpecialBuilderCharacter.INDRA" in airavata
        and "canAddPassenger" in airavata,
        "Airavata must preserve the canon-defined owner-only passenger rule without inventing invulnerability")
require((ROOT / "src/main/java/com/ancientbuilders/client/AiravataModel.java").exists()
        and (ROOT / "src/main/resources/assets/ancientbuilders/textures/entity/airavata.png").exists(),
        "Airavata needs a dedicated four-tusk model and generated texture")

story_group = (ROOT / "src/main/java/com/ancientbuilders/entity/StoryModeGroupSpawnService.java").read_text(encoding="utf-8")
builder_entity = (ROOT / "src/main/java/com/ancientbuilders/entity/BuilderEntity.java").read_text(encoding="utf-8")
require(all(character in story_group for character in ("PETRA", "OLIVIA", "AXEL", "LUKAS"))
        and "StoryModeFollowJesseGoal" in builder_entity
        and "STORY_MODE_LEADER_KEY" in builder_entity
        and "StoryModeGroupSpawnService.spawnForJesse(entity)" in
        (ROOT / "src/main/java/com/ancientbuilders/entity/SpecialBuilderEncounterService.java").read_text(encoding="utf-8"),
        "Jesse must bring four distinct, persistent Season 1 companions who follow the saved Jesse UUID")

reuben = (ROOT / "src/main/java/com/ancientbuilders/entity/ReubenEntity.java").read_text(encoding="utf-8")
require("FollowJesseGoal" in reuben and "JESSE" in reuben
        and (ROOT / "src/main/java/com/ancientbuilders/client/ReubenRenderer.java").exists(),
        "Reuben must remain a pig companion that follows Jesse")
items = (ROOT / "src/main/java/com/ancientbuilders/worldgen/ModItems.java").read_text(encoding="utf-8")
require('register("vajra"' in items and "VajraItem" in items
        and (ROOT / "src/main/resources/assets/ancientbuilders/models/item/vajra.json").exists(),
        "the Vajra item and item model must be registered")
require(not (ROOT / "src/main/resources/data/ancientbuilders/recipe/vajra.json").exists(),
        "the Vajra must not receive an invented recipe before canon-defined gifting rules")
indra_quests = (ROOT / "src/main/java/com/ancientbuilders/quest/QuestCatalog.java").read_text(encoding="utf-8")
require(all(f'"{quest_id}"' in indra_quests for quest_id in
            ("indra_the_first_audience", "indra_the_three_realm_trial", "indra_the_final_measure")),
        "Indra must have the three authored quest stages")
indra_service = (ROOT / "src/main/java/com/ancientbuilders/story/IndraQuestService.java").read_text(encoding="utf-8")
require("onContact" in indra_service and "QuestEventType.OBSERVATION" in indra_service
        and "airavata" in indra_service,
        "Indra quest progression must be tied to contact and Airavata observation")
war = (ROOT / "src/main/java/com/ancientbuilders/story/FinalWarService.java").read_text(encoding="utf-8")
require("findExisting" in war and "setWarOpponent" in war and "spawnReturningDreadlord" in war
        and "DREADLORD_RETURN_AT" not in war and "FinalWarPolicy.returnAt" in war
        and "dreadlordReturnDimension" in war and "resolveLevel" in war,
        "the final war must reuse named leaders, pair combatants and schedule the Dreadlord's return in its original dimension")
require("FinalWarService.unlockAndStart(player)" in
        (ROOT / "src/main/java/com/ancientbuilders/story/MainCampaignService.java").read_text(encoding="utf-8"),
        "the final war must be connected to the full campaign-ending gate, not a public early command")
require('Commands.literal("war")' in commands and 'Commands.literal("choose")' in commands
        and 'Commands.literal("influence")' in commands
        and 'Commands.literal("inspect")' in commands,
        "players must have status, stance and influence controls for the unlocked final war")
war_catalog = (ROOT / "src/main/java/com/ancientbuilders/story/WarFactionCatalog.java").read_text(encoding="utf-8")
war_ledger = (ROOT / "src/main/java/com/ancientbuilders/story/WarFactionLedgerService.java").read_text(encoding="utf-8")
require(war_catalog.count('new Division("') == 18 and war_catalog.count('new String[]{') == 4,
        "the war needs nine specialised divisions for each of its two factions")
require('generalSlots("dreadlord"' in war_catalog and 'generalSlots("herobrine"' in war_catalog
        and 'String.format(java.util.Locale.ROOT, "%02d"' in war_catalog
        and '"Frontier Commander"' in war_catalog and '"Shadow Quartermaster"' in war_catalog,
        "both armies need twelve generated, persistent general identities and stable command roles")
require("lastSimulatedDay" in war_ledger and "simulateIfDue" in war_ledger
        and "dailyFoodDemand" in war_ledger and "loyalty" in war_ledger and "troops" in war_ledger,
        "the two war economies must persist supplies, troop counts, morale and general loyalty with daily updates")
require("WarFactionLedgerService.initialize" in war and "WarFactionLedgerService.simulateIfDue" in war
        and 'WarFactionLedgerService.summary(data, "dreadlord")' in war,
        "the faction ledger must initialize at the campaign gate, tick and appear in player war status")

catalog = (ROOT / "src/main/java/com/ancientbuilders/quest/QuestCatalog.java").read_text(encoding="utf-8")
quest_ids = re.findall(r'new QuestDefinition\("([a-z0-9_]+)"', catalog)
quest_count = len(quest_ids)
require(quest_count >= 144, f"quest catalog must contain at least 144 authored definitions (found {quest_count})")
require(len(quest_ids) == len(set(quest_ids)), "quest IDs must be unique so registration cannot overwrite a quest silently")

expansion = (ROOT / "src/main/java/com/ancientbuilders/civilization/CivilizationExpansionService.java").read_text(encoding="utf-8")
require("CivilizationSupplyChainService.simulate(server, data)" in expansion,
        "supply-chain simulation is not connected to global civilization progression")
world_events = (ROOT / "src/main/java/com/ancientbuilders/event/WorldSimulationEvents.java").read_text(encoding="utf-8")
require("OffscreenMigrationService.simulate(server)" in world_events,
        "household migration ledger is not connected to the server scheduler")

commands = (ROOT / "src/main/java/com/ancientbuilders/command/BuilderCommands.java").read_text(encoding="utf-8")
for command in ("supply", "migration", "story", "choice", "sidequests", "sidechoice"):
    require(f'Commands.literal("{command}")' in commands,
            f"missing /ancientbuilders {command} inspection/progression command")

# Physical entity movement must be deferred until both natural chunk availability checks pass.
family = (ROOT / "src/main/java/com/ancientbuilders/family/BuilderFamilyService.java").read_text(encoding="utf-8")
require("tryMaterializePhysicalMigration" in family and "builder.teleportTo(destination" in family,
        "physical migration must use the entity transfer path")
require("destination.hasChunkAt(requested)" in family and "level.hasChunkAt(candidate)" in family,
        "migration must not force-load a destination chunk")
require("migrationInProgress" in family and "findSafeMigrationPosition" in family,
        "migration needs re-entry protection and collision-safe destination selection")
migration = (ROOT / "src/main/java/com/ancientbuilders/family/OffscreenMigrationService.java").read_text(encoding="utf-8")
require("physicalMigrationPending" in migration and "migrationDestination" in migration,
        "migration scheduler must write a persistent per-member destination intent")
require('!member.hasUUID("id")' in migration,
        "migration must skip malformed member entries without a stable entity UUID")

# Market inventory must be a bounded transfer from resource reserves, not an independent free restock.
supply = (ROOT / "src/main/java/com/ancientbuilders/civilization/CivilizationSupplyChainService.java").read_text(encoding="utf-8")
for resource in ("food", "timber", "stone", "metal", "arcane"):
    require(f'"{resource}"' in supply, f"missing {resource} production/consumption ledger")
require("shortageDays" in supply and "applyStock" in supply,
        "supply shortages and daily production/consumption must be simulated")
trade = (ROOT / "src/main/java/com/ancientbuilders/civilization/CivilizationTradeService.java").read_text(encoding="utf-8")
require("resourceFor(item.id())" in trade and "availableAboveReserve" in trade,
        "market restocking must transfer available units out of faction reserves")
require("reserve - transfer" in trade,
        "market restocking must debit the faction resource reserve")
require("updateMarketStocks" not in supply,
        "old parallel free market inventory creation path must stay removed")
settlement = (ROOT / "src/main/java/com/ancientbuilders/civilization/CivilizationSettlementService.java").read_text(encoding="utf-8")
require('member.putString("occupation"' in settlement and 'existing.putString("occupation"' in settlement,
        "settlement resident ledgers must persist and backfill resident occupations")
require("occupationCount(data, dimension, name" in supply and '"producer_growers"' in supply
        and '"producer_stoneworkers"' in supply and '"producer_astronomers"' in supply,
        "daily abstract resource output must be driven by actual persisted specialist roles")

# The 100-hour gathering waits for four safe Builder placements and retries without loading chunks.
main_campaign = (ROOT / "src/main/java/com/ancientbuilders/story/MainCampaignService.java").read_text(encoding="utf-8")
require("spawned >= 4" in main_campaign and "finalGatheringNextAttempt" in main_campaign
        and "level.hasChunkAt(spawn)" in main_campaign,
        "final gathering must retry until four Builders are safely assembled without forced chunk loading")

# Physical player donations must be prevalidated before inventory mutation.
supply_donations = (ROOT / "src/main/java/com/ancientbuilders/civilization/CivilizationSupplyChainService.java").read_text(encoding="utf-8")
require("int requestedItems = Math.min(amount, available)" in supply_donations
        and "int acceptedItems = Math.min(requestedItems, Math.max(0, cap - currentStock) / yield)" in supply_donations
        and supply_donations.index('data.get("civilization_faction", factionKey)') < supply_donations.index("consumeAccepted(player, acceptedItems)"),
        "settlement donations must accept only available whole items and validate reserve capacity before consuming inventory")
require('player.serverLevel().dimension().location().toString()' in supply_donations
        and '64.0D * 64.0D' in supply_donations,
        "settlement donations must remain dimension-local and proximity-gated")
network = (ROOT / "src/main/java/com/ancientbuilders/network/JournalNetwork.java").read_text(encoding="utf-8")
snapshot = (ROOT / "src/main/java/com/ancientbuilders/network/JournalSnapshotService.java").read_text(encoding="utf-8")
trade_service = (ROOT / "src/main/java/com/ancientbuilders/civilization/CivilizationTradeService.java").read_text(encoding="utf-8")
ui = (ROOT / "src/main/java/com/ancientbuilders/client/BuilderJournalScreen.java").read_text(encoding="utf-8")
require('"market"' in snapshot and 'case "market" -> market(player, body)' in snapshot
        and "journalOffers(player)" in snapshot,
        "journal must expose a realm-specific market snapshot")
require('case "supply_donate"' in network and 'case "market_trade"' in network
        and 'Set.of("food", "timber", "stone", "metal", "arcane")' in network
        and '"market".equals(request.page())' in network,
        "supply and market journal actions must use explicit server-side page/action allowlists")
require("journalOffers(ServerPlayer player)" in trade_service and "buyPrice(item, stock, faction)" in trade_service
        and "countItems(player, item.item())" in trade_service,
        "market offers must display current stock, dynamic buy price and real player-owned item counts")
require("int acceptedCount = Math.min(count, Math.max(0, MAX_STOCK - stock))" in trade_service
        and trade_service.index("int acceptedCount = Math.min(count, Math.max(0, MAX_STOCK - stock))")
        < trade_service.index("consume(player, item.item(), acceptedCount)"),
        "selling to a full market must never consume unstoreable inventory items")
require('new Page("Market", "market")' in ui and "choices.size() < 6" in ui
        and "decisionRows * 23" in ui and "panelWidth < 450 ? 2" in ui,
        "journal actions must support a responsive multi-row layout for market buy/sell and all five donations")
require('@@DECISION|supply_donate|' not in snapshot or 'Donate up to 8' in snapshot,
        "supply page must describe bounded donation actions")

# Off-screen daily decisions remain bounded, saved, deterministic and honest about physical actions.
autonomy = (ROOT / "src/main/java/com/ancientbuilders/civilization/OffscreenAutonomyService.java").read_text(encoding="utf-8")
planner = (ROOT / "src/main/java/com/ancientbuilders/simulation/OffscreenDecisionPlanner.java").read_text(encoding="utf-8")
require("MAX_RESIDENT_DECISIONS_PER_DAY = 256" in autonomy and 'society.put(RECORD, residentKey, autonomy)' in autonomy
        and 'clock.putInt("cursor"' in autonomy,
        "off-screen resident autonomy must be persisted with a rotating daily budget")
require("level.getEntity(residentId) == null" in autonomy and "level.hasChunkAt" not in autonomy
        and "never simulated as completed off-screen" in autonomy,
        "off-screen autonomy must not force-load chunks or claim physical actions")
require("worldSeed" in planner and "residentId" in planner and "day" in planner
        and "Math.floorMod" not in planner,
        "off-screen resident decisions must be deterministic from world/resident/day inputs")

# Settlement caravans must conserve reserves, persist in-flight shipments and avoid chunk loading.
logistics = (ROOT / "src/main/java/com/ancientbuilders/civilization/CivilizationSettlementLogisticsService.java").read_text(encoding="utf-8")
require('private static final String TRANSIT = "settlement_logistics_transit"' in logistics
        and "arrivalDay" in logistics and "arriveDueShipments" in logistics,
        "caravan cargo must persist between dispatch and arrival")
require("transitTotal(shipments, dimension, factionName, resource)" in logistics
        and "resourceCap(resource)" in logistics,
        "faction supply totals must include in-transit cargo within the configured resource cap")
require("transitIncomingTotal" in logistics and "pendingIncoming" in
        (ROOT / "src/main/java/com/ancientbuilders/civilization/SettlementCaravanPlanner.java").read_text(encoding="utf-8"),
        "caravan planning must count committed inbound cargo without treating it as dispatchable stock")
require('private static final int MAX_RECORDS = 60_000;' in
        (ROOT / "src/main/java/com/ancientbuilders/society/LivingSocietyData.java").read_text(encoding="utf-8"),
        "saved society record capacity must leave room for resident autonomy alongside households and settlement records")
require("arrives day" in
        (ROOT / "src/main/java/com/ancientbuilders/network/JournalSnapshotService.java").read_text(encoding="utf-8"),
        "journal supply view must expose bounded pending shipment routes and arrival days")
require("hasChunkAt" not in logistics and "addFreshEntity" not in logistics,
        "abstract caravan ledgers must not force-load chunks or create transport entities")
commands_for_sim = (ROOT / "src/main/java/com/ancientbuilders/command/BuilderCommands.java").read_text(encoding="utf-8")
require('Commands.literal("autonomy")' in commands_for_sim and 'Commands.literal("caravans")' in commands_for_sim
        and 'Commands.literal("stockpile")' in commands_for_sim,
        "new off-screen autonomy and caravan status commands must be registered")
layout = (ROOT / "src/main/java/com/ancientbuilders/civilization/SettlementInfrastructureLayout.java").read_text(encoding="utf-8")
worldgen_site = (ROOT / "src/main/java/com/ancientbuilders/worldgen/CivilizationSiteFeature.java").read_text(encoding="utf-8")
require(all(value in layout for value in (
            "new Offset(-7, 1, -12)", "new Offset(-7, 1, 12)",
            "new Offset(7, 1, -12)", "new Offset(7, 1, 12)"))
        and "z + (z > 0 ? 1 : -1)" in worldgen_site,
        "designated market storage coordinates must match the physical settlement prefab")
require("new Offset(-16, 1, -14)" in layout and "new Offset(20, 1, 7)" in layout
        and "homes[i][0] - 1, 1, homes[i][1] + 1" in worldgen_site
        and "Blocks.CRAFTING_TABLE.defaultBlockState()" in worldgen_site,
        "all eight generated homes must expose a surveyed crafting surface within the resident's local search radius")

# Narrative and choices are authored in source and stored per-player/world.
campaign_story = (ROOT / "src/main/java/com/ancientbuilders/story/CampaignNarrativeService.java").read_text(encoding="utf-8")
scene_count = len(re.findall(r"new ChapterScene\(", campaign_story))
require(scene_count == 72, f"expected 72 authored campaign scenes, found {scene_count}")
require(len(re.findall(r'choice\("[a-z0-9_]+"', campaign_story)) == 216,
        "all 72 main campaign scenes must offer three persistent choices")
require('chapterIndex + 1' in campaign_story and '<option>. You can make this decision later.' in campaign_story,
        "player-facing campaign choice prompts must use one-based command numbering")
require("story_" in campaign_story and "choicePending" in campaign_story and "hasChoice" in campaign_story,
        "campaign choices must unlock, persist and be queryable")
choice_command = (ROOT / "src/main/java/com/ancientbuilders/command/BuilderCommands.java").read_text(encoding="utf-8")
require('IntegerArgumentType.integer(1, 72)' in choice_command,
        "campaign choice command must expose all seventy-two numbered chapters")
main_campaign = (ROOT / "src/main/java/com/ancientbuilders/story/MainCampaignService.java").read_text(encoding="utf-8")
require('"A Future Without Instructions"' in main_campaign and 'case 55 ->' in main_campaign,
        "long-form campaign chapter names and final progression gate must cover all 56 chapters")
require("campaignSchemaVersion" in main_campaign and "previousArcEnding" in main_campaign
        and "final_gathering_v5" in main_campaign and "record.putInt(\"campaignSchemaVersion\", 8)" in main_campaign
        and "case 71 ->" in main_campaign and "The Meeting That Continues" in main_campaign
        and "The Gathering Still Has Room" in main_campaign
        and "A Cargo That Arrives" in main_campaign and "The Roads We Leave Behind" in main_campaign,
        "players migrating from earlier campaign arcs must receive the 72-scene arc without losing prior choices")
legacy_campaign = (ROOT / "src/main/java/com/ancientbuilders/civilization/CivilizationExpansionService.java").read_text(encoding="utf-8")
require("campaignVersion" in legacy_campaign and "priorArcAlreadyApplied" in legacy_campaign,
        "expanded campaign migration must not apply old faction-ending effects twice")
require('case 12 -> count(r, "SETTLEMENT_SURVEYED:*") >= 3' in main_campaign
        and 'count(r, "STOCKPILE_USED:deposit") >= 1' in main_campaign
        and 'count(r, "STOCKPILE_USED:withdraw") >= 1' in main_campaign,
        "the expanded campaign must require physical settlement survey and real stockpile use")
side_story = (ROOT / "src/main/java/com/ancientbuilders/story/SideStoryService.java").read_text(encoding="utf-8")
side_story_ids = re.findall(r'\bstory\("([a-z0-9_]+)"', side_story)
side_story_count = len(side_story_ids)
require(side_story_count == 88, f"expected 88 authored side stories, found {side_story_count}")
require(len(side_story_ids) == len(set(side_story_ids)), "optional story IDs must be unique so every branch can persist independently")
side_story_choices = len(re.findall(r'\bchoice\("[a-z0-9_]+"', side_story))
require(side_story_choices == 264, f"expected 264 authored optional story choices, found {side_story_choices}")
require("record.putBoolean(\"pending\", false)" in side_story and "record.getBoolean(\"pending\")" in side_story
        and "chosenTick" in side_story and "data.put(RECORD, key, record)" in side_story,
        "side-story choices must be persisted with one-time resolution")
require("journalDecisionMarkers" in side_story and "unlocked" in side_story,
        "only discovered optional-story decisions may be exposed in the journal")
require('story("the_herbalists_harvest"' in side_story and 'story("the_returning_green"' in side_story,
        "herbalist work should unlock distinct optional story consequences")

# J-key navigation hub and the complete visual roster must be connected to the runtime models.
keybinds = (ROOT / "src/main/java/com/ancientbuilders/client/BuilderDialogueKeybinds.java").read_text(encoding="utf-8")
journal_screen = (ROOT / "src/main/java/com/ancientbuilders/client/BuilderJournalScreen.java").read_text(encoding="utf-8")
require("GLFW_KEY_J" in keybinds and "new BuilderJournalScreen()" in
        (ROOT / "src/main/java/com/ancientbuilders/client/BuilderClientTickEvents.java").read_text(encoding="utf-8"),
        "J-key journal hub must be registered and opened")
require('Page("Side Stories", "side_stories")' in journal_screen
        and 'Page("Conversations", "conversations")' in journal_screen
        and 'Page("Milestones", "milestones")' in journal_screen
        and 'Page("Atlas", "atlas")' in journal_screen
        and 'Page("Equipment", "equipment")' in journal_screen
        and 'Page("Diplomacy", "diplomacy")' in journal_screen
        and "Quest Journal" in journal_screen,
        "journal hub must expose the atlas, equipment, diplomacy, milestones, quests, stories and conversations")
network = (ROOT / "src/main/java/com/ancientbuilders/network/JournalNetwork.java").read_text(encoding="utf-8")
snapshot = (ROOT / "src/main/java/com/ancientbuilders/network/JournalSnapshotService.java").read_text(encoding="utf-8")
require("JournalSnapshotService.create(player, request.page())" in network
        and "JournalPageResponsePayload" in network and '"conversations"' in snapshot
        and '"side_stories"' in snapshot and '"milestones"' in snapshot,
        "journal pages must be server-authoritative, whitelisted and include conversations, side stories and milestones")
decision_payload = (ROOT / "src/main/java/com/ancientbuilders/network/JournalDecisionRequestPayload.java").read_text(encoding="utf-8")
require("JournalDecisionRequestPayload.TYPE" in network and "handleDecision" in network
        and "CampaignNarrativeService.choose(player, chapter, request.option())" in network
        and "SideStoryService.choose(player, request.id(), request.option())" in network
        and 'case "quest_start"' in network and '"quests".equals(request.page())' in network
        and 'QuestService.start(player, request.id())' in network,
        "journal campaign/story choices and quest starts must be validated by server-side services")
campaign_story = (ROOT / "src/main/java/com/ancientbuilders/story/CampaignNarrativeService.java").read_text(encoding="utf-8")
require("journalDecisionMarkers" in snapshot and "journalDecisionMarkers" in campaign_story
        and "@@DECISION|campaign|" in campaign_story and "@@DECISION|side_story|" in side_story
        and "JournalNetwork.submitDecision" in journal_screen and "DecisionChoice" in journal_screen
        and "addRenderableWidget(button)" in journal_screen
        and '"@@DECISION|quest_start|"' in snapshot and "mouseClicked" in journal_screen
        and "selectedAtlasMarker" in journal_screen and "selectedBondMarker" in journal_screen,
        "journal choices, quest starts and selectable atlas/relationship nodes must work through the in-game UI")
require("highContrast = !highContrast" in journal_screen and "largeText = !largeText" in journal_screen
        and 'keyCode == 266' in journal_screen and 'keyCode == 267' in journal_screen,
        "journal UI must offer accessibility toggles and keyboard page navigation")
require("normalizePage(page)" in decision_payload,
        "decision response pages must be restricted to the journal page whitelist")
require("Please wait a moment" in network,
        "journal rate limiting must return a visible response instead of leaving the UI loading")
dialogue_screen = (ROOT / "src/main/java/com/ancientbuilders/client/BuilderDialogueScreen.java").read_text(encoding="utf-8")
require("receiveReply" in dialogue_screen and "No reply arrived" in dialogue_screen and "waitingTicks > 800" in dialogue_screen,
        "dialogue composer must remain conversational and recover from lost/timed-out replies")

builder_model = (ROOT / "src/main/java/com/ancientbuilders/client/BuilderModel.java").read_text(encoding="utf-8")
boss_model = (ROOT / "src/main/java/com/ancientbuilders/client/AncientSentinelModel.java").read_text(encoding="utf-8")
for regalia in ("archivist_glyph", "wayfinder_compass", "mason_circlet", "cartographer_lens",
                "herbalist_leaves", "sentinel_crest", "artisan_tools", "envoy_collar", "scribe_feather",
                "relic_amulet", "farmer_brim", "weaver_band", "astronomer_orbit", "trader_coins",
                "caretaker_scarf", "scholar_cap"):
    require(regalia in builder_model, f"missing resident runtime silhouette {regalia}")
for silhouette in ("stone_mantle", "cinder_shroud", "oracle_mantle", "verdant_boughs", "astral_wings", "echo_plates"):
    require(silhouette in boss_model, f"missing guardian runtime silhouette {silhouette}")
for animation_guard in ("specialCooldownTicks()", "windup", "impact", "recovery", "case 0", "default ->"):
    require(animation_guard in boss_model, f"missing runtime boss attack animation stage {animation_guard}")
for builder_animation in ("case REST", "case WORK", "case SOCIALIZE", "case TRAVEL",
                          "case EXPLORE", "case SEEK_SHELTER", "identityPhase"):
    require(builder_animation in builder_model, f"missing activity-driven Builder animation {builder_animation}")


# All sixteen resident professions map to the same indexed skin and regalia roster.
occupation = (ROOT / "src/main/java/com/ancientbuilders/simulation/BuilderOccupation.java").read_text(encoding="utf-8")
entity = (ROOT / "src/main/java/com/ancientbuilders/entity/BuilderEntity.java").read_text(encoding="utf-8")
work_goal = (ROOT / "src/main/java/com/ancientbuilders/entity/BuilderWorkGoal.java").read_text(encoding="utf-8")
enum_match = re.search(r"public enum BuilderOccupation \{(.*?)\n\n    private static final", occupation, re.S)
require(enum_match is not None and len(re.findall(r"\b[A-Z][A-Z_]+\b", enum_match.group(1))) == 16,
        "sixteen persisted Builder occupations must be available")
require("getOccupation().visualIndex()" in entity and "visualIndex()" in occupation,
        "Builder profession must drive its matching visual layer")
reservations = (ROOT / "src/main/java/com/ancientbuilders/entity/WorksiteReservationRegistry.java").read_text(encoding="utf-8")
require("WorksiteReservationRegistry.isAvailable" in work_goal
        and "WorksiteReservationRegistry.claim" in work_goal
        and "WorksiteReservationRegistry.release" in work_goal
        and "RESERVATION_RENEWAL_TICKS" in work_goal
        and "WorksiteReservationRegistry.beginSession" in work_goal
        and "public static synchronized void beginSession" in reservations
        and "MAX_RESERVATIONS = 16_384" in reservations
        and "pruneExpired" in reservations,
        "active Builder work sites must use bounded, expiring ownership leases")
require("HERB_GATHERED" in work_goal and "SweetBerryBushBlock.AGE" in work_goal
        and "Block.dropResources(herbState" in work_goal
        and "RULE_MOBGRIEFING" in work_goal,
        "herbalists must harvest ripe berry bushes, reset them for regrowth and use vanilla loot under mobGriefing")

for role in ("ARCHIVIST", "CARTOGRAPHER", "HERBALIST", "SENTINEL", "ENVOY", "SCRIBE",
             "RELIC_KEEPER", "WEAVER", "ASTRONOMER", "TRADER"):
    require(role in work_goal, f"missing specialist work-site behaviour for {role}")

# Exported Blockbench clips must now be consumed by the actual native entity models.
animation_player = (ROOT / "src/main/java/com/ancientbuilders/client/animation/BlockbenchAnimationPlayer.java").read_text(encoding="utf-8")
sampler = (ROOT / "src/main/java/com/ancientbuilders/client/animation/AnimationKeyframeSampler.java").read_text(encoding="utf-8")
require("AnimationKeyframeSampler.sample" in animation_player and "Minecraft.getInstance().getResourceManager()" in animation_player,
        "runtime animation player must load and sample exported clips from the resource manager")
require("BlockbenchAnimationPlayer.apply" in builder_model and "animation." in builder_model,
        "named Builder models must play their actual Blockbench animation clips")
require("BlockbenchAnimationPlayer.apply" in boss_model and "guardian_" in boss_model,
        "guardian models must play their actual Blockbench animation clips")
boss_entity = (ROOT / "src/main/java/com/ancientbuilders/boss/AncientSentinelEntity.java").read_text(encoding="utf-8")
require("SPECIAL_ATTACK_TICKS" in boss_entity and "SynchedEntityData" in boss_entity
        and "getSpecialAttackTicks" in boss_entity,
        "guardian attack animation countdown must be synchronized from the server")
for channel in ("rotation", "position", "scale"):
    require(f'parseChannel(channels, "{channel}")' in animation_player,
            f"runtime Blockbench player must apply the {channel} channel")
require("loop" in animation_player and "Math.toRadians" in animation_player,
        "runtime animation playback must honour looping and convert rotation degrees")
reload_events = (ROOT / "src/main/java/com/ancientbuilders/client/animation/AnimationResourceReloadEvents.java").read_text(encoding="utf-8")
require("RegisterClientReloadListenersEvent" in reload_events and "BlockbenchAnimationPlayer.clearCache()" in reload_events,
        "resource reloads must invalidate cached Blockbench clips")
# Every exported clip bone must map to an actual part in the corresponding Java runtime model.
import json
resource_root = ROOT / "src/main/resources/assets/ancientbuilders"
for animation_path in (resource_root / "animations").glob("*.animation.json"):
    raw = json.loads(animation_path.read_text(encoding="utf-8"))
    for clip in raw.get("animations", {}).values():
        for bone_name in clip.get("bones", {}):
            if animation_path.name.startswith("guardian_"):
                supported = {"torso", "core", "head", "left_arm", "right_arm", "left_leg", "right_leg"}
            else:
                supported = {"body", "head", "left_arm", "right_arm", "left_leg", "right_leg"}
            require(bone_name in supported,
                    f"{animation_path.name} references unmapped runtime bone {bone_name}")
require("linear interpolation" in sampler and "time %= end" in sampler,
        "keyframe sampler must support linear interpolation and clip looping")
require("sampleInto" in sampler and "float[] first = new float[3]" in animation_player
        and "float[] value = new float[3]" in animation_player,
        "runtime animation sampling must reuse render-call scratch vectors")

# Expanded active abilities are real server-side status-effect casts with bounded cooldowns.
abilities = (ROOT / "src/main/java/com/ancientbuilders/progression/AbilityService.java").read_text(encoding="utf-8")
ability_ids = re.findall(r'ABILITIES\.put\("([a-z_]+)"', abilities)
require(len(ability_ids) == 13, f"expected 13 registered RPG abilities, found {len(ability_ids)}")
require(len(set(ability_ids)) == len(ability_ids), "ability IDs must be unique")
for expected_ability in ("trailblazer", "night_sight", "deep_breath", "soft_landing", "leap",
                         "stoneguard", "fire_ward", "vitality", "steadfast", "focus",
                         "battle_focus", "ember_skin", "quick_recovery"):
    require(expected_ability in ability_ids, f"missing RPG ability {expected_ability}")
require("cooldownTicks()" in abilities and "lastCast" in abilities,
        "active abilities must persist and enforce individual cooldowns")

# AI output is bounded before parsing; memory is selected with topic relevance and per-Builder continuity.
ai = (ROOT / "src/main/java/com/ancientbuilders/ai/AiDialogueService.java").read_text(encoding="utf-8")
require("MAX_RESPONSE_BYTES = 64 * 1024" in ai and "BodyHandlers.ofInputStream()" in ai,
        "AI provider responses must be byte-bounded before JSON parsing")
require("/v1beta/interactions" in ai and 'body.addProperty("system_instruction", systemContext)' in ai,
        "Gemini must use the current Interactions API with a per-request system instruction")
require(":generateContent?key=" not in ai,
        "Gemini API keys must not be placed in a legacy generateContent query URL")
endpoint_policy = (ROOT / "src/main/java/com/ancientbuilders/ai/CustomEndpointPolicy.java").read_text(encoding="utf-8")
require("CustomEndpointPolicy.parse(endpoint)" in ai and "isLoopback(host)" in endpoint_policy
        and "getUserInfo()" in endpoint_policy,
        "custom AI endpoints must use HTTPS remotely, loopback-only HTTP and no embedded credentials")
require('body.addProperty("store", false)' in ai and 'generation.addProperty("max_output_tokens", 220)' in ai,
        "Gemini requests must be stateless and output-token bounded")
require('.header("x-goog-api-key", key)' in ai,
        "Gemini API key must be carried in the documented header, not the URL query")
require('step.getAsJsonArray("content")' in ai and '"model_output".equals(type)' in ai,
        "Gemini Interactions response steps must be parsed")
memory = (ROOT / "src/main/java/com/ancientbuilders/dialogue/BuilderDialogueService.java").read_text(encoding="utf-8")
require("memoriesForDialogue(" in memory and "recentForBuilder(" in memory,
        "AI dialogue context must include ranked memory and per-Builder continuity")
require("UNTRUSTED MEMORY DATA (JSON" in memory and "UNTRUSTED CONVERSATION CONTINUITY (JSON" in memory,
        "player-authored memories and transcript snippets must be serialized as untrusted structured data")
memory_importance = (ROOT / "src/main/java/com/ancientbuilders/dialogue/MemoryImportance.java").read_text(encoding="utf-8")
world_data = (ROOT / "src/main/java/com/ancientbuilders/data/BuilderWorldData.java").read_text(encoding="utf-8")
offline_dialogue = (ROOT / "src/main/java/com/ancientbuilders/ai/OfflineDialogue.java").read_text(encoding="utf-8")
for category in ("player_interest", "player_boundary", "player_correction", "player_preference"):
    require(category in memory_importance and category in offline_dialogue and category in world_data,
            f"important {category} memories must be classified, consolidated and reflected in offline dialogue")
require("memorySimilarity" in world_data and "isConsolidatableCategory" in world_data,
        "similar preferences/boundaries should consolidate without merging unrelated promises or losses")
selector = (ROOT / "src/main/java/com/ancientbuilders/dialogue/DialogueMemorySelector.java").read_text(encoding="utf-8")
for durable_category in ("player_goal", "major_loss"):
    require(durable_category in memory_importance and durable_category in offline_dialogue
            and durable_category in selector,
            f"durable {durable_category} facts must be classified, prioritized and recalled offline")
require("DialogueMemorySelector.select" in world_data and '"promise"' in selector and '"betrayal"' in selector
        and '"family_event"' in selector and '"player_boundary"' in selector and '"major_loss"' in selector
        and "MAX_CONTEXT_MEMORIES = 12" in memory,
        "dialogue memory retrieval must use the full bounded twelve-memory context and reserve diverse critical facts")
require("MAX_CONCURRENT_PROVIDER_CALLS = 16" in ai and "ACTIVE_PROVIDER_CALLS" in ai
        and "dispatchError" in ai and "capacityStatus()" in ai,
        "AI provider traffic must have a bounded concurrency gate and safe counter cleanup")
circuit = (ROOT / "src/main/java/com/ancientbuilders/ai/ProviderCircuitBreaker.java").read_text(encoding="utf-8")
require("PROVIDER_CIRCUIT.isCoolingDown" in ai and "PROVIDER_CIRCUIT.recordFailure" in ai
        and "PROVIDER_CIRCUIT.recordSuccess" in ai and "MAX_COOLDOWN_SECONDS = 180L" in circuit,
        "provider failover must use an isolated, bounded exponential circuit breaker")
require("major_loss" in offline_dialogue and "warning_given" in offline_dialogue,
        "offline dialogue must respond to major loss and remembered warnings")
gate = (ROOT / "src/main/java/com/ancientbuilders/dialogue/DialogueRequestGate.java").read_text(encoding="utf-8")
require("lastAcceptedTick.compute" in gate and "inFlight.add" in gate,
        "dialogue cooldown must not slide on rejected requests and concurrent replies must be gated")
require("REQUEST_GATE.begin" in memory and "REQUEST_GATE.finish" in memory,
        "every provider request must claim and release the per-player in-flight gate")
require("PlayerLoggedOutEvent" in memory and "REQUEST_GATE.clear" in memory,
        "per-player dialogue cooldown and in-flight state must clear on logout")
require("requestSetupError" in memory and "REQUEST_GATE.finish" in memory,
        "synchronous dialogue setup errors must release the in-flight gate")

family_service = (ROOT / "src/main/java/com/ancientbuilders/family/BuilderFamilyService.java").read_text(encoding="utf-8")
family_planner = (ROOT / "src/main/java/com/ancientbuilders/family/HouseholdLifeEventPlanner.java").read_text(encoding="utf-8")
require("simulateHouseholdLifeEvents" in family_service and "lifeEvents" in family_service
        and "family_event" in family_service and "adjustRelationship" in family_service
        and "HouseholdLifeEventPlanner.plan" in family_service,
        "off-screen household days must produce bounded history, individual memory and relationship updates")
require("Optional<Event> plan" in family_planner and "livingMembers < 1" in family_planner
        and "isCheckDue" in family_planner and "day - lastCheckDay >= 5L" in family_planner,
        "off-screen life-event planner must remain pure, deterministic and safe for empty households")
require("context.enqueueWork" in network and "context.enqueueWork" in
        (ROOT / "src/main/java/com/ancientbuilders/network/JournalClientNetworkEvents.java").read_text(encoding="utf-8"),
        "server SavedData and client journal widgets must be accessed on their respective game threads")
print(f"PASS: 0.36.0 integration guards; {quest_count} quest definitions; {scene_count} campaign scenes / {scene_count * 3} decisions; "
      f"{side_story_count} side stories / {side_story_choices} choices; 14 resident recipes; off-screen autonomy, saved caravan transit, "
      f"household-life simulation, migration, market, expanded journal UI and resilient AI memory wiring.")


# 0.30.0 interaction completeness: the full 20-section journal and AI memory retention safeguards.
require(ui.count('new Page("') == 20,
        "the journal must expose all twenty intended sections")
memory_store = (ROOT / "src/main/java/com/ancientbuilders/data/BuilderWorldData.java").read_text(encoding="utf-8")
retention = (ROOT / "src/main/java/com/ancientbuilders/dialogue/MemoryRetentionPolicy.java").read_text(encoding="utf-8")
ai = (ROOT / "src/main/java/com/ancientbuilders/ai/AiDialogueService.java").read_text(encoding="utf-8")
require("MemoryRetentionPolicy.evictionIndex" in memory_store
        and "MemoryRetentionPolicy.globalEvictionCandidate" in memory_store
        and '"promise"' in retention and '"major_loss"' in retention
        and '"betrayal"' in retention,
        "durable Builder memories must be protected at both per-Builder and global storage-cap eviction")
windows_smoke = (ROOT / "scripts/model-record-smoke-test/run.ps1").read_text(encoding="utf-8")
require("dialogue\\MemoryRetentionPolicy.java" in windows_smoke
        and "ai\\ProviderCircuitBreaker.java" in windows_smoke,
        "Windows PowerShell smoke runner must compile the same memory-retention and circuit-breaker helpers")
require("providerHealthStatus()" in ai and "providerHealthStatus()" in snapshot
        and "PROVIDER_CIRCUIT.isCoolingDown" in ai,
        "the journal must expose a secret-safe provider health/cooldown diagnostic")
require('"market"' in snapshot and '"atlas"' in snapshot and '"equipment"' in snapshot
        and '"diplomacy"' in snapshot and '"milestones"' in snapshot,
        "bounded server snapshots must cover the complete journal view set")

route_planner = (ROOT / "src/main/java/com/ancientbuilders/civilization/CaravanRouteEventPlanner.java").read_text(encoding="utf-8")
logistics = (ROOT / "src/main/java/com/ancientbuilders/civilization/CivilizationSettlementLogisticsService.java").read_text(encoding="utf-8")
require("CaravanRouteEventPlanner.evaluate" in logistics and "processRouteEvents" in logistics
        and "delayCount" in logistics and "routeStatus" in logistics
        and "Event.RECOVER" in route_planner and "previousDelays >= 2" in route_planner,
        "caravan route incidents must be deterministic, recoverable and bounded without cargo destruction")

crisis_planner = (ROOT / "src/main/java/com/ancientbuilders/civilization/SettlementCrisisPlanner.java").read_text(encoding="utf-8")
supply_service = (ROOT / "src/main/java/com/ancientbuilders/civilization/CivilizationSupplyChainService.java").read_text(encoding="utf-8")
require("SettlementCrisisPlanner.evaluate" in supply_service and "SettlementCrisisPlanner.foodConsumption" in supply_service
        and "Response.SEEK_AID" in crisis_planner and "aidRequestCount" in supply_service
        and "crisisResponse" in snapshot,
        "settlement scarcity must conserve food, record aid requests and expose the current response in the journal")


# 0.30.0 physical settlement survey and infrastructure-backed production.
infrastructure_metrics = (ROOT / "src/main/java/com/ancientbuilders/civilization/SettlementInfrastructureMetrics.java").read_text(encoding="utf-8")
infrastructure_service = (ROOT / "src/main/java/com/ancientbuilders/civilization/CivilizationInfrastructureService.java").read_text(encoding="utf-8")
supply_service = (ROOT / "src/main/java/com/ancientbuilders/civilization/CivilizationSupplyChainService.java").read_text(encoding="utf-8")
expansion_service = (ROOT / "src/main/java/com/ancientbuilders/civilization/CivilizationExpansionService.java").read_text(encoding="utf-8")
require("SettlementInfrastructureMetrics.scaleProduction" in supply_service
        and "infrastructureFactor_food" in supply_service
        and "infrastructureFactor_arcane" in supply_service,
        "physical settlement site quality must affect bounded resource production")
require("CivilizationInfrastructureService.simulate(server, data)" in expansion_service,
        "physical site survey must run before supply-chain simulation")
require("level.hasChunkAt" in infrastructure_service and "getBlockEntity" in infrastructure_service
        and "instanceof Container" in infrastructure_service,
        "infrastructure survey must inspect only loaded chunks and real designated containers")
require("infrastructureSurveyPartial" in infrastructure_service
        and "infrastructureNextAttemptTick" in infrastructure_service
        and "RETRY_TICKS" in infrastructure_service
        and "infrastructure_survey_clock" in infrastructure_service,
        "partial surveys must retry without treating unloaded site chunks as empty infrastructure")
require("SETTLEMENT_SURVEYED" in infrastructure_service
        and 'infrastructure_player_seen' in infrastructure_service,
        "physical settlement discovery must advance server-validated quest/story events only once per player and settlement")
stockpile_service = (ROOT / "src/main/java/com/ancientbuilders/civilization/SettlementStockpileService.java").read_text(encoding="utf-8")
work_goal = (ROOT / "src/main/java/com/ancientbuilders/entity/BuilderWorkGoal.java").read_text(encoding="utf-8")
layout = (ROOT / "src/main/java/com/ancientbuilders/civilization/SettlementInfrastructureLayout.java").read_text(encoding="utf-8")
require("Block.dropResources(cropState" in work_goal and "GameRules.RULE_MOBGRIEFING" in work_goal
        and "getStateForAge(0)" in work_goal,
        "resident growers must harvest mature crops with vanilla drops and replant only when mobGriefing is enabled")
require("planDeposit" in stockpile_service and "planWithdraw" in stockpile_service
        and "copyInventory" in stockpile_service and "copyContainer" in stockpile_service
        and "applyPlan(player, selected.container(), plan)" in stockpile_service
        and "playerSlots = Math.min(36, inventory.getContainerSize())" in stockpile_service
        and "INTERACTION_RANGE_SQUARED" in stockpile_service
        and "refreshPhysicalStock(level, data, nearby.settlement())" in stockpile_service
        and "SettlementStockpileAuditService.recordCompleteSnapshot" in stockpile_service
        and "if (!level.hasChunkAt(pos))" in stockpile_service,
        "physical stockpile transfers must simulate both inventories before applying one bounded real-item transfer")
require("STOCKPILE_USED" in stockpile_service and "the_shared_storehouse" in
        (ROOT / "src/main/java/com/ancientbuilders/quest/QuestCatalog.java").read_text(encoding="utf-8"),
        "real stockpile transactions must advance the staged storehouse quest")
stockpile_registry = (ROOT / "src/main/java/com/ancientbuilders/civilization/SettlementStockpileRegistry.java").read_text(encoding="utf-8")
production_service = (ROOT / "src/main/java/com/ancientbuilders/civilization/ResidentProductionService.java").read_text(encoding="utf-8")
production_planner = (ROOT / "src/main/java/com/ancientbuilders/simulation/ResidentProductionPlanner.java").read_text(encoding="utf-8")
require("MAX_REGISTERED_PER_SETTLEMENT" in stockpile_registry and "Blocks.BARREL" in stockpile_registry
        and "owner" in stockpile_registry and "settlementKey" in stockpile_registry
        and "hasChunkAt(pos)" in stockpile_registry
        and "invalidateSettlementSurvey(data, nearest.key())" in stockpile_registry
        and "invalidateSettlementSurvey(data, settlementKey)" in stockpile_registry
        and 'putBoolean("physicalStockSnapshotStale", true)' in stockpile_registry,
        "extra settlement storage must be explicitly registered, owner-bound, bounded, loaded-chunk-only and trigger a fresh survey")
require('Commands.literal("register")' in commands and 'Commands.literal("unregister")' in commands
        and "SettlementStockpileRegistry.register" in commands and "SettlementStockpileRegistry.unregister" in commands,
        "players must have explicit register/unregister commands for added stockpile barrels")
# 0.30.0 physical stockpile observation, reconciliation boundaries and expanded production.
audit_service = (ROOT / "src/main/java/com/ancientbuilders/civilization/SettlementStockpileAuditService.java").read_text(encoding="utf-8")
snapshot_planner = (ROOT / "src/main/java/com/ancientbuilders/civilization/StockpileSnapshotPlanner.java").read_text(encoding="utf-8")
events = (ROOT / "src/main/java/com/ancientbuilders/civilization/CivilizationEvents.java").read_text(encoding="utf-8")
require("SettlementStockpileAuditService.simulate(server, data)" in expansion
        and "AUDIT_INTERVAL_TICKS = 200L" in audit_service
        and "physicalStockSnapshotStale" in audit_service
        and "if (!complete)" in audit_service,
        "registered stockpiles must be audited on a bounded schedule and partial/unloaded scans must preserve the previous snapshot")
require("StockpileSnapshotPlanner.build(samples)" in audit_service
        and "fingerprint" in snapshot_planner and "MAX_RESOURCE_ITEMS" in snapshot_planner
        and "physicalStockSnapshotRevision" in audit_service
        and "recordCompleteSnapshot" in audit_service
        and "StockpileAuditClockPolicy.isDue" in audit_service,
        "physical stockpile observations need deterministic fingerprints, capped aggregates and persisted revisions")
require("BlockEvent.BreakEvent" in events and "SettlementStockpileRegistry.onBlockBroken" in events
        and "public static boolean onBlockBroken" in stockpile_registry
        and "pruneInvalidLoaded" in stockpile_registry,
        "broken or replaced registered barrels must be removed when loaded without inspecting unloaded chunks")
require('Commands.literal("status")' in commands and "SettlementStockpileAuditService.showStatus" in commands,
        "players need a stockpile audit status command")
require("STOCKPILE_AUDITED" in (ROOT / "src/main/java/com/ancientbuilders/quest/QuestEventType.java").read_text(encoding="utf-8")
        and 'story("the_stockpile_after_change"' in (ROOT / "src/main/java/com/ancientbuilders/story/SideStoryService.java").read_text(encoding="utf-8"),
        "observed physical stock changes must connect to witnessed quest and side-story progression")

require("planCraftInSingleContainer" in production_service and "applyProductionPlan" in production_service
        and "container.setChanged()" in production_service
        and "canProduce(recipe, available, outputCapacity)" in production_service
        and production_service.index("int outputCapacity = capacityFor(after") < production_service.index("canProduce(recipe, available, outputCapacity)")
        and "MAX_BATCHES_PER_BUILDER_DAY" in production_service
        and "ITEM_PRODUCED" in production_service,
        "resident workshops must consume inputs, use post-consumption output capacity and commit bounded outputs to one real barrel")
require("minecraft:stone_bricks" in production_planner and "minecraft:recovery_compass" in production_planner
        and "minecraft:writable_book" in production_planner and "minecraft:arrow" in production_planner
        and "minecraft:compass" in production_planner and "minecraft:white_banner" in production_planner
        and "minecraft:golden_apple" in production_planner and "minecraft:white_carpet" in production_planner
        and len(re.findall(r'recipe\("[a-z_]+", "minecraft:crafting_table"', production_planner)) == 14
        and "canProduce" in production_planner and "mayRunBatch" in production_planner
        and 'recipe("stoneworker", "minecraft:crafting_table"' in production_planner,
        "fourteen physical production recipes must map vanilla ingredients to outputs with capacity and cooldown guards")
require("ResidentProductionService.tryProduce" in work_goal
        and "the_resident_workshop" in (ROOT / "src/main/java/com/ancientbuilders/quest/QuestCatalog.java").read_text(encoding="utf-8")
        and "the_registered_storehouse" in (ROOT / "src/main/java/com/ancientbuilders/quest/QuestCatalog.java").read_text(encoding="utf-8"),
        "resident production and registered stockpiles must feed witnessed quest progression")
require("recordSettlementProduction" in production_service
        and "settlement_physical_production" in production_service
        and "Resident production batches:" in (ROOT / "src/main/java/com/ancientbuilders/network/JournalSnapshotService.java").read_text(encoding="utf-8")
        and "Resident production:" in (ROOT / "src/main/java/com/ancientbuilders/civilization/CivilizationInfrastructureService.java").read_text(encoding="utf-8"),
        "resident work orders must persist bounded per-settlement totals and expose them to the journal and status command")
work_goal = (ROOT / "src/main/java/com/ancientbuilders/entity/BuilderWorkGoal.java").read_text(encoding="utf-8")
require("Block.dropResources(cropState" in work_goal and "GameRules.RULE_MOBGRIEFING" in work_goal
        and "cropBlock.getStateForAge(0)" in work_goal and "CROP_HARVESTED" in work_goal,
        "growers must harvest mature crops with vanilla loot, respect mobGriefing, replant and emit a witness event")
require("the_growers_harvest" in (ROOT / "src/main/java/com/ancientbuilders/quest/QuestCatalog.java").read_text(encoding="utf-8")
        and "case CROP_HARVESTED" in main_campaign,
        "physical grower harvests must feed the authored quest and player legacy systems")
require("hasChunkAt(candidate)" in work_goal and "hasChunkAt(fallback)" in work_goal,
        "Builder worksite search must not probe unloaded chunks or pick an unloaded fallback")
require("BuiltInRegistries.BLOCK.getKey(cropState.getBlock()).getPath()" in work_goal,
        "Grower crop events must use the actual harvested block identity")
require("SettlementInfrastructureLayout.storage()" in infrastructure_service
        and "SettlementStockpileRegistry.positions(data, settlement)" in infrastructure_service
        and "SettlementStockpileRegistry.containers(level, data, settlement)" in stockpile_service
        and "public static List<Offset> storage()" in layout,
        "infrastructure surveys and stockpile operations must share the prefab layout and explicit registrations")
require("physical_" in infrastructure_service
        and "kept separate from abstract reserves and caravan cargo" in infrastructure_service
        and "physical stock" in (ROOT / "src/main/java/com/ancientbuilders/network/JournalSnapshotService.java").read_text(encoding="utf-8").lower(),
        "observed physical stock must remain distinct from abstract reserve ledgers")
require("SettlementInfrastructureMetrics" in (ROOT / "scripts/model-record-smoke-test/run.sh").read_text(encoding="utf-8")
        and "SettlementInfrastructureMetrics" in (ROOT / "scripts/model-record-smoke-test/run.ps1").read_text(encoding="utf-8")
        and "ResidentProductionPlanner" in (ROOT / "scripts/model-record-smoke-test/run.sh").read_text(encoding="utf-8")
        and "ResidentProductionPlanner" in (ROOT / "scripts/model-record-smoke-test/run.ps1").read_text(encoding="utf-8")
        and "StockpileSnapshotPlanner" in (ROOT / "scripts/model-record-smoke-test/run.sh").read_text(encoding="utf-8")
        and "StockpileSnapshotPlanner" in (ROOT / "scripts/model-record-smoke-test/run.ps1").read_text(encoding="utf-8")
        and "StockpileAuditClockPolicy" in (ROOT / "scripts/model-record-smoke-test/run.sh").read_text(encoding="utf-8")
        and "StockpileAuditClockPolicy" in (ROOT / "scripts/model-record-smoke-test/run.ps1").read_text(encoding="utf-8")
        and "CaravanTerrainRoutePlanner.java" in (ROOT / "scripts/model-record-smoke-test/run.sh").read_text(encoding="utf-8")
        and "CaravanTerrainRoutePlanner.java" in (ROOT / "scripts/model-record-smoke-test/run.ps1").read_text(encoding="utf-8")
        and "CaravanRoutePlanPolicy.java" in (ROOT / "scripts/model-record-smoke-test/run.sh").read_text(encoding="utf-8")
        and "CaravanRoutePlanPolicy.java" in (ROOT / "scripts/model-record-smoke-test/run.ps1").read_text(encoding="utf-8")
        and "CaravanTerrainSafetyPolicy.java" in (ROOT / "scripts/model-record-smoke-test/run.sh").read_text(encoding="utf-8")
        and "CaravanTerrainSafetyPolicy.java" in (ROOT / "scripts/model-record-smoke-test/run.ps1").read_text(encoding="utf-8")
        and "CaravanTerrainTraversalPolicy.java" in (ROOT / "scripts/model-record-smoke-test/run.sh").read_text(encoding="utf-8")
        and "CaravanTerrainTraversalPolicy.java" in (ROOT / "scripts/model-record-smoke-test/run.ps1").read_text(encoding="utf-8")
        and "StockpileTransactionJournalPolicy.java" in (ROOT / "scripts/model-record-smoke-test/run.sh").read_text(encoding="utf-8")
        and "StockpileTransactionJournalPolicy.java" in (ROOT / "scripts/model-record-smoke-test/run.ps1").read_text(encoding="utf-8")
        and "InventoryMutationJournalPolicy.java" in (ROOT / "scripts/model-record-smoke-test/run.sh").read_text(encoding="utf-8")
        and "InventoryMutationJournalPolicy.java" in (ROOT / "scripts/model-record-smoke-test/run.ps1").read_text(encoding="utf-8"),
        "Linux and Windows smoke runners must compile infrastructure, production, stockpile audit and terrain-route policy helpers")


# 0.33.0 physical caravan route execution and stockpile snapshot integration.
physical_caravans = (ROOT / "src/main/java/com/ancientbuilders/civilization/PhysicalCaravanService.java").read_text(encoding="utf-8")
route_geometry = (ROOT / "src/main/java/com/ancientbuilders/civilization/CaravanRouteGeometry.java").read_text(encoding="utf-8")
quest_catalog = (ROOT / "src/main/java/com/ancientbuilders/quest/QuestCatalog.java").read_text(encoding="utf-8")
require("EntityType.MINECART.create(level)" in physical_caravans
        and "physicalActorUuid" in physical_caravans
        and "EntityJoinLevelEvent" in physical_caravans
        and "tagFor(shipment.getLong(\"id\"))" in physical_caravans,
        "in-transit shipments must have persistent, de-duplicated visible minecart actors")
require("recordWitnesses" in physical_caravans
        and 'data.putIfAbsent("caravan_observed"' in physical_caravans
        and "CARAVAN_WITNESSED" in physical_caravans
        and '"the_caravan_witness"' in quest_catalog,
        "players near a visible cart must receive at most one persistent witness event per shipment")
require("onMarkerInteract" in physical_caravans and "onMarkerAttack" in physical_caravans
        and "setCancellationResult(InteractionResult.FAIL)" in physical_caravans
        and "setInvulnerable(true)" in physical_caravans,
        "visible caravan markers must not become rideable vehicles or minecart item loot sources")
require(physical_caravans.index("level.hasChunkAt(probe)") < physical_caravans.index("level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES"),
        "physical caravan terrain sampling must confirm an already loaded chunk before reading its heightmap")
require("PhysicalCaravanService.discardLoadedActor(server, shipment)" in logistics
        and "departureGameTime" in logistics and "arrivalGameTime" in logistics
        and 'shipment.putLong("arrivalGameTime", shipment.getLong("arrivalGameTime") + 24_000L)' in logistics,
        "shipment ETA, delay extension and physical actor cleanup must share the persisted route record")
require("CaravanRouteGeometry.progress" in physical_caravans
        and "CaravanRouteGeometry.sample" in physical_caravans
        and "Math.floor" in physical_caravans,
        "visible route position must be deterministic and follow saved in-game travel progress")
terrain_route = (ROOT / "src/main/java/com/ancientbuilders/civilization/CaravanTerrainRoutePlanner.java").read_text(encoding="utf-8")
require("PriorityQueue" in terrain_route and "maxExpandedNodes" in terrain_route
        and "MAX_WAYPOINTS = 289" in terrain_route and "Diagonal movement cannot cut" in terrain_route
        and "boundRoute" in terrain_route and "waypoints().get(1)" in physical_caravans
        and "yawTowards" in physical_caravans
        and "CaravanRoutePlanPolicy.canReuse" in physical_caravans
        and "CaravanRoutePlanPolicy.shouldRetry" in physical_caravans
        and "CaravanRoutePlanPolicy.nextSegmentTarget" in physical_caravans
        and "CaravanRoutePlanPolicy.shouldWaitForSavedActor" in physical_caravans
        and "BlockPos routeOrigin" in physical_caravans
        and "savedActorPosition" in physical_caravans
        and "CaravanRoutePlanPolicy.nextSegmentTarget" in physical_caravans
        and "advanceStoredRouteIndex" in physical_caravans
        and "planLoadedSegment" in physical_caravans and "waiting_for_loaded_safe_path" in physical_caravans
        and "MAX_LOCAL_ROUTE_SAMPLES = 289" in physical_caravans
        and "CaravanTerrainSafetyPolicy.isHazardousBlock" in physical_caravans,
        "caravan markers must follow adjacent waypoints, advance in bounded local segments, avoid known hazards and wait for saved entities in unloaded chunks")
traversal = (ROOT / "src/main/java/com/ancientbuilders/civilization/CaravanTerrainTraversalPolicy.java").read_text(encoding="utf-8")
require("traversalCost" in terrain_route and "next.traversalCost()" in terrain_route
        and "CaravanTerrainTraversalPolicy.cost(groundId)" in physical_caravans
        and "minecraft:dirt_path" in traversal and "minecraft:rail" in traversal
        and "minecraft:soul_sand" in traversal,
        "caravan path planning must weight prepared roads/rails below difficult terrain while keeping the heuristic lower-bound safe")
stockpile_transfer = (ROOT / "src/main/java/com/ancientbuilders/civilization/SettlementStockpileService.java").read_text(encoding="utf-8")
require("planDeposit" in stockpile_transfer and "planWithdraw" in stockpile_transfer
        and "applyPlan" in stockpile_transfer and "private record TransferPlan" in stockpile_transfer
        and "sorted(Comparator.comparingDouble" in stockpile_transfer,
        "player stockpile transfers must simulate both inventories and commit one nearest barrel per operation")
transaction_policy = (ROOT / "src/main/java/com/ancientbuilders/civilization/StockpileTransactionJournalPolicy.java").read_text(encoding="utf-8")
require("createPreparedJournal" in stockpile_transfer and "stockpile_transfer_journal" in stockpile_transfer
        and "reconcilePendingForPair" in stockpile_transfer and "StockpileTransactionJournalPolicy.classify" in stockpile_transfer
        and "showJournalStatus" in stockpile_transfer and "acknowledgeJournal" in stockpile_transfer
        and "ABORTED_BOTH_UNCHANGED" in transaction_policy and "COMMITTED_BOTH_APPLIED" in transaction_policy
        and "REVIEW_REQUIRED" in transaction_policy,
        "player stockpile transfers must persist before/after fingerprints and conservatively reconcile interrupted endpoint states")
production_journal = (ROOT / "src/main/java/com/ancientbuilders/civilization/ResidentProductionService.java").read_text(encoding="utf-8")
living_society_data = (ROOT / "src/main/java/com/ancientbuilders/society/LivingSocietyData.java").read_text(encoding="utf-8")
capacity_policy = (ROOT / "src/main/java/com/ancientbuilders/society/BoundedRecordCapacityPolicy.java").read_text(encoding="utf-8")
require("public boolean put(" in living_society_data
        and "canFitNewRecords" in living_society_data
        and "BoundedRecordCapacityPolicy.canWrite" in living_society_data
        and "requiredNewRecords" in production_journal
        and "putIfAbsent(\"settlement_production_applied\"" in production_journal
        and "if (!data.put(\"stockpile_transfer_journal\"" in stockpile_transfer
        and "canFitNewRecords" in capacity_policy
        and "BoundedRecordCapacityPolicy.java" in (ROOT / "scripts/model-record-smoke-test/run.sh").read_text(encoding="utf-8")
        and "BoundedRecordCapacityPolicy.java" in (ROOT / "scripts/model-record-smoke-test/run.ps1").read_text(encoding="utf-8"),
        "bounded SavedData must report capacity failures and refuse inventory mutations unless all required recovery records can be persisted")
production_policy = (ROOT / "src/main/java/com/ancientbuilders/civilization/InventoryMutationJournalPolicy.java").read_text(encoding="utf-8")
require("builder_production_journal" in production_journal and "resolvePendingProduction" in production_journal
        and "builderProductionAfter" in production_journal and "settlement_production_applied" in production_journal
        and "InventoryMutationJournalPolicy.classify" in production_journal
        and "recordSettlementProduction" in production_journal
        and "REVIEW_REQUIRED" in production_journal and "ABORTED_UNCHANGED" in production_journal
        and "APPLIED" in production_policy and "UNCHANGED" in production_policy,
        "resident recipe execution must journal the barrel before/after state and replay its SavedData counters idempotently after restart")
require('Commands.literal("journal")' in commands and 'Commands.literal("acknowledge")' in commands
        and "SettlementStockpileService.showJournalStatus" in commands
        and "SettlementStockpileService.acknowledgeJournal" in commands,
        "stockpile recovery history and operator acknowledgement must be exposed through server commands")
route_geometry = (ROOT / "src/main/java/com/ancientbuilders/civilization/CaravanRouteGeometry.java").read_text(encoding="utf-8")
require("progressPercent" in route_geometry and "remainingDays" in route_geometry
        and "CaravanRouteGeometry.progressPercent" in snapshot
        and "CaravanRouteGeometry.remainingDays" in snapshot
        and "CaravanRouteGeometry.progressPercent" in logistics
        and "CaravanRouteGeometry.remainingDays" in logistics,
        "journal and caravan command must show route progress and remaining in-game ETA")
work_goal = (ROOT / "src/main/java/com/ancientbuilders/entity/BuilderWorkGoal.java").read_text(encoding="utf-8")
quest_events = (ROOT / "src/main/java/com/ancientbuilders/quest/QuestEventType.java").read_text(encoding="utf-8")
quest_catalog = (ROOT / "src/main/java/com/ancientbuilders/quest/QuestCatalog.java").read_text(encoding="utf-8")
require("performStationWork" in work_goal and "recordOccupationOrder" in work_goal
        and "questDay_" in work_goal and "WORK_ORDER_COMPLETED" in quest_events
        and '"the_working_hands"' in quest_catalog,
        "non-producer occupations must perform visible station work and expose bounded daily witnessed work orders")
require("builder.getOccupation() != BuilderOccupation.SCOUT" in work_goal,
        "Scout waypoint work targets must not be discarded by the occupation-worksite validator")
legacy_policy = (ROOT / "src/main/java/com/ancientbuilders/simulation/WorkOrderLegacyPolicy.java").read_text(encoding="utf-8")
require("case WORK_ORDER_COMPLETED" in main_campaign
        and "WorkOrderLegacyPolicy.forOccupation" in main_campaign
        and "case SCOUT" in legacy_policy,
        "witnessed occupation work orders must feed deterministic campaign legacy paths")
require("GameRules.RULE_MOBGRIEFING" in work_goal
        and "if (!mayModifyWorld) return" in work_goal,
        "non-destructive station work must not be blocked by mobGriefing while real harvesting still respects it")


# 0.36.0 carried-forward physical cargo transfer and recovery integration.
physical_cargo = (ROOT / "src/main/java/com/ancientbuilders/civilization/PhysicalCargoCaravanService.java").read_text(encoding="utf-8")
manifest_planner = (ROOT / "src/main/java/com/ancientbuilders/civilization/PhysicalCargoManifestPlanner.java").read_text(encoding="utf-8")
shipment_policy = (ROOT / "src/main/java/com/ancientbuilders/civilization/PhysicalCargoShipmentPolicy.java").read_text(encoding="utf-8")
destination_policy = (ROOT / "src/main/java/com/ancientbuilders/civilization/PhysicalCargoDestinationPolicy.java").read_text(encoding="utf-8")
require("EntityType.CHEST_MINECART.create(level)" in physical_cargo
        and "instanceof Container cargo" in physical_cargo
        and "loadManifest" in physical_cargo
        and "ItemStack.parseOptional" in physical_cargo
        and "stack.save(level.registryAccess())" in physical_cargo,
        "physical cargo shipments must create persistent chest minecarts containing the actual item manifest")
require("PhysicalCargoManifestPlanner.plan" in physical_cargo
        and "SlotWithdrawal" in physical_cargo
        and "all-or-nothing" in manifest_planner
        and "maxManifestSlots" in manifest_planner,
        "dispatch must plan an exact, bounded, all-or-nothing manifest before removing source items")
require("physical_cargo_dispatch_journal" in physical_cargo
        and "physical_cargo_delivery_journal" in physical_cargo
        and "StockpileTransactionJournalPolicy.classify" in physical_cargo
        and "sourceBefore" in physical_cargo and "sourceAfter" in physical_cargo
        and "cargoBefore" in physical_cargo and "destinationAfter" in physical_cargo,
        "physical cargo dispatch and delivery must persist both-endpoint before/after journals")
require("hasUnresolvedSourceDebit" in physical_cargo
        and "hasDestinationReviewBlock" in physical_cargo
        and "PhysicalCargoShipmentPolicy.locksSource" in physical_cargo
        and "PhysicalCargoShipmentPolicy.locksDestination" in physical_cargo
        and "PhysicalCargoShipmentPolicy.locksDestinationJournal" in physical_cargo
        and "selectDestinationEndpoint" in physical_cargo
        and "PhysicalCargoDestinationPolicy.select" in physical_cargo
        and "manifestFingerprint" in physical_cargo
        and "hasPreparedDeliveryJournal" in physical_cargo
        and "hasCargoEndpointLock" in physical_cargo
        and "onLockedStockpileInteract" in physical_cargo
        and "PhysicalCargoShipmentPolicy.manifestMatches" in physical_cargo
        and "destinationKey.equals(CivilizationSettlementLogisticsService.recordKey(settlement))" in physical_cargo
        and "classifySourceDebit" in shipment_policy
        and "candidate.locked()" in destination_policy,
        "ambiguous cargo journals must lock their source/destination endpoints until reviewed")
require("SettlementStockpileRegistry.positions" in physical_cargo
        and "SettlementStockpileRegistry.containers" in physical_cargo
        and "same faction" in physical_cargo
        and "level.hasChunkAt" in physical_cargo
        and "nextLoadedWaypoint" in physical_cargo
        and "level.addFreshEntity(entity)" in physical_cargo
        and "onLockedStockpileInteract" in physical_cargo
        and "CaravanRoutePlanPolicy.canReuse" in physical_cargo
        and "physicalRouteWaypoints" in physical_cargo
        and "advanceStoredRouteIndex" in physical_cargo
        and "CaravanRoutePlanPolicy.cursorMatchesActor" in physical_cargo
        and "CaravanRoutePlanPolicy.isAdjacentStep" in physical_cargo
        and "entity.discard()" in physical_cargo,
        "cargo dispatch must use designated settlement barrels, same-dimension/same-faction routing and naturally loaded path samples")
require("CARGO_DELIVERED" in quest_events
        and "QuestService.recordEvent(player, QuestEventType.CARGO_DELIVERED" in physical_cargo
        and '"the_first_physical_delivery"' in quest_catalog
        and '"the_long_road_courier"' in quest_catalog
        and '"the_storehouse_between_us"' in quest_catalog,
        "completed physical cargo shipments must advance one-time quest and campaign progression")
require('Commands.literal("destinations")' in commands and 'Commands.literal("dispatch")' in commands
        and 'Commands.literal("cargo")' in commands
        and "PhysicalCargoCaravanService.dispatch" in commands,
        "players need commands to inspect physical destinations, dispatch real cargo and inspect shipment state")
for runner in (ROOT / "scripts/model-record-smoke-test/run.sh", ROOT / "scripts/model-record-smoke-test/run.ps1"):
    runner_text = runner.read_text(encoding="utf-8")
    require("PhysicalCargoManifestPlanner" in runner_text and "PhysicalCargoShipmentPolicy" in runner_text and "PhysicalCargoDestinationPolicy" in runner_text,
            "both platform regression runners must compile the pure physical cargo planners")
print("PASS: 0.36.0 physical cargo dispatch/delivery integration, cargo integrity and endpoint selection guards")
