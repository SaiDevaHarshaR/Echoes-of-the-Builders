import com.ancientbuilders.data.model.AdventureJournalEntry;
import com.ancientbuilders.data.model.BuilderMemoryRecord;
import com.ancientbuilders.data.model.DiscoveryRecord;
import com.ancientbuilders.data.model.RelationshipRecord;
import com.ancientbuilders.simulation.BuilderActivity;
import com.ancientbuilders.simulation.BuilderPersonality;
import com.ancientbuilders.simulation.BuilderOccupation;
import com.ancientbuilders.simulation.WorkOrderLegacyPolicy;
import com.ancientbuilders.simulation.ResidentProductionPlanner;
import com.ancientbuilders.simulation.BuilderRoutine;
import com.ancientbuilders.simulation.BuilderNeeds;
import com.ancientbuilders.simulation.BuilderSimulationBudget;
import com.ancientbuilders.simulation.BuilderIdentity;
import com.ancientbuilders.simulation.BuilderAlignment;
import com.ancientbuilders.simulation.SpecialBuilderCharacter;
import com.ancientbuilders.simulation.SpecialBuilderAlignmentResolver;
import com.ancientbuilders.simulation.SpecialBuilderProfileCatalog;
import com.ancientbuilders.story.FinalWarPolicy;
import com.ancientbuilders.story.WarFactionCatalog;
import com.ancientbuilders.puzzle.RuneSequence;
import com.ancientbuilders.boss.BossCombatProfile;
import com.ancientbuilders.quest.QuestCatalog;
import com.ancientbuilders.quest.QuestEventType;
import com.ancientbuilders.ai.OfflineDialogue;
import com.ancientbuilders.ai.CustomEndpointPolicy;
import com.ancientbuilders.dialogue.MemoryImportance;
import com.ancientbuilders.dialogue.DialogueRequestGate;
import com.ancientbuilders.society.BuilderRescuePolicy;
import com.ancientbuilders.client.animation.AnimationKeyframeSampler;
import com.ancientbuilders.civilization.SettlementInfrastructureMetrics;
import com.ancientbuilders.civilization.SettlementInfrastructureLayout;
import com.ancientbuilders.civilization.CaravanRouteGeometry;
import com.ancientbuilders.civilization.StockpileSnapshotPlanner;
import com.ancientbuilders.civilization.StockpileAuditClockPolicy;
import com.ancientbuilders.civilization.StockpileTransactionJournalPolicy;
import com.ancientbuilders.civilization.PhysicalCargoManifestPlanner;
import com.ancientbuilders.civilization.PhysicalCargoShipmentPolicy;
import com.ancientbuilders.civilization.PhysicalCargoDestinationPolicy;
import com.ancientbuilders.civilization.InventoryMutationJournalPolicy;
import com.ancientbuilders.society.BoundedRecordCapacityPolicy;

import java.util.UUID;
import java.util.Map;

public final class ModelRecordSmokeTest {
    public static void main(String[] args) {
        UUID alpha = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID beta = UUID.fromString("00000000-0000-0000-0000-000000000002");

        SettlementInfrastructureMetrics completeSite = new SettlementInfrastructureMetrics(
                80, 80, 48, 8, 1, 1, 7, 24, 32, 48, 16, 8);
        SettlementInfrastructureMetrics strippedSite = new SettlementInfrastructureMetrics(
                0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        require(completeSite.productionFactor("food") > strippedSite.productionFactor("food"),
                "physically intact crop plots must improve food production compared with stripped infrastructure");
        require(completeSite.productionFactor("metal") > strippedSite.productionFactor("metal"),
                "forge/workshop sites must improve metal production compared with stripped infrastructure");
        require(completeSite.productionFactor("arcane") > strippedSite.productionFactor("arcane"),
                "archive sites must improve arcane production compared with stripped infrastructure");
        require(SettlementInfrastructureMetrics.scaleProduction(10, 50) == 5
                        && SettlementInfrastructureMetrics.scaleProduction(10, 120) == 12,
                "infrastructure productivity scaling must use bounded integer percentages");
        require(Math.abs(CaravanRouteGeometry.progress(1_000L, 25_000L, 13_000L) - 0.5D) < 0.000001D,
                "visible caravan progress must be proportional to persisted in-game travel time");
        require(CaravanRouteGeometry.progress(1_000L, 25_000L, 0L) == 0.0D
                        && CaravanRouteGeometry.progress(1_000L, 25_000L, 30_000L) == 1.0D,
                "visible caravan progress must clamp before departure and after arrival");
        require(CaravanRouteGeometry.progressPercent(1_000L, 25_000L, 13_000L) == 50
                        && CaravanRouteGeometry.remainingTicks(25_000L, 13_000L) == 12_000L
                        && CaravanRouteGeometry.remainingDays(25_000L, 13_000L) == 1L,
                "caravan journal progress and ETA must match saved travel time");
        require(CaravanRouteGeometry.remainingTicks(10L, 20L) == 0L
                        && CaravanRouteGeometry.remainingDays(10L, 20L) == 0L,
                "arrived shipments must expose zero remaining time");
        require(CaravanRouteGeometry.remainingTicks(Long.MAX_VALUE, Long.MIN_VALUE) == Long.MAX_VALUE
                        && CaravanRouteGeometry.remainingDays(Long.MAX_VALUE, Long.MIN_VALUE) > 0L,
                "extreme malformed timestamps must saturate instead of overflowing the caravan ETA");
        var routeStart = CaravanRouteGeometry.sample(0, 0, 100, 40, 0.0D);
        var routeMiddle = CaravanRouteGeometry.sample(0, 0, 100, 40, 0.5D);
        var routeEnd = CaravanRouteGeometry.sample(0, 0, 100, 40, 1.0D);
        require(Math.abs(routeStart.x() - 0.5D) < 0.000001D
                        && Math.abs(routeMiddle.x() - 50.5D) < 0.000001D
                        && Math.abs(routeEnd.z() - 40.5D) < 0.000001D,
                "caravan route geometry must preserve source, midpoint and destination coordinates");
        require(CaravanRouteGeometry.horizontalDistance(0, 0, 3, 4) == 5.0D,
                "caravan route length must be stable for a 3-4-5 displacement");
        require(SettlementInfrastructureMetrics.averageFactor(java.util.List.of(), "food") == 100,
                "unavailable surveys must preserve neutral production instead of penalizing unloaded settlements");
        require(SettlementInfrastructureLayout.farms().size() == 4
                        && SettlementInfrastructureLayout.expectedFarmTiles() == 80,
                "the shared prefab layout must describe all four 20-tile growing plots");
        require(SettlementInfrastructureLayout.workstations().size() == 20
                        && SettlementInfrastructureLayout.storage().size() == 7
                        && SettlementInfrastructureLayout.workstations().containsAll(java.util.List.of(
                        new SettlementInfrastructureLayout.Offset(-16, 1, -14),
                        new SettlementInfrastructureLayout.Offset(14, 1, -14),
                        new SettlementInfrastructureLayout.Offset(-16, 1, 16),
                        new SettlementInfrastructureLayout.Offset(14, 1, 16),
                        new SettlementInfrastructureLayout.Offset(-22, 1, -5),
                        new SettlementInfrastructureLayout.Offset(20, 1, -5),
                        new SettlementInfrastructureLayout.Offset(-22, 1, 7),
                        new SettlementInfrastructureLayout.Offset(20, 1, 7))),
                "survey and stockpile systems must share twenty work sites including eight home crafting stations and seven designated barrels");
        require(ResidentProductionPlanner.recipes().size() == 14
                        && ResidentProductionPlanner.recipes().stream().map(ResidentProductionPlanner.Recipe::occupation).distinct().count() == 14,
                "fourteen distinct Builder occupations must have one bounded physical production recipe each; Grower and Herbalist use real block harvest loops");
        var breadRecipe = ResidentProductionPlanner.recipeFor("craftsperson").orElseThrow();
        require(ResidentProductionPlanner.canProduce(breadRecipe, Map.of("minecraft:wheat", 3), 1),
                "a craftsperson must be able to turn three real wheat into one bread when barrel output capacity exists");
        require(!ResidentProductionPlanner.canProduce(breadRecipe, Map.of("minecraft:wheat", 2), 1)
                        && !ResidentProductionPlanner.canProduce(breadRecipe, Map.of("minecraft:wheat", 3), 0),
                "resident production must not run without all inputs and adequate output capacity");
        var stoneRecipe = ResidentProductionPlanner.recipeFor("stoneworker").orElseThrow();
        require(stoneRecipe.stationId().equals("minecraft:crafting_table")
                        && ResidentProductionPlanner.canProduce(stoneRecipe, Map.of("minecraft:stone", 4), 4),
                "stoneworkers must be able to make four stone bricks from four stone at each home's crafting table");
        require(ResidentProductionPlanner.mayRunBatch(100, 0, false, 0, 1_200, 6)
                        && !ResidentProductionPlanner.mayRunBatch(1_299, 100, true, 1, 1_200, 6)
                        && ResidentProductionPlanner.mayRunBatch(1_300, 100, true, 1, 1_200, 6)
                        && !ResidentProductionPlanner.mayRunBatch(2_000, 100, true, 6, 1_200, 6)
                        && !ResidentProductionPlanner.mayRunBatch(50, 100, true, 1, 1_200, 6),
                "resident production must enforce first-batch eligibility, exact cooldown, daily cap and monotonic time");
        var mapRecipe = ResidentProductionPlanner.recipeFor("cartographer").orElseThrow();
        require(mapRecipe.ingredients().size() == 2
                        && ResidentProductionPlanner.canProduce(mapRecipe,
                        Map.of("minecraft:paper", 8, "minecraft:compass", 1), 1)
                        && !ResidentProductionPlanner.canProduce(mapRecipe,
                        Map.of("minecraft:paper", 8), 1),
                "multi-input map production must require both eight paper and a compass");
        require(ResidentProductionPlanner.recipeFor("unknown_role").isEmpty(),
                "unknown occupations must never receive an improvised recipe");
        var scoutRecipe = ResidentProductionPlanner.recipeFor("scout").orElseThrow();
        require(scoutRecipe.outputItemId().equals("minecraft:arrow") && scoutRecipe.outputCount() == 4
                        && ResidentProductionPlanner.canProduce(scoutRecipe, Map.of("minecraft:flint", 1,
                        "minecraft:stick", 1, "minecraft:feather", 1), 4),
                "Scouts must consume flint, sticks and feathers to make a four-arrow patrol bundle");
        var scholarRecipe = ResidentProductionPlanner.recipeFor("scholar").orElseThrow();
        require(scholarRecipe.outputItemId().equals("minecraft:compass")
                        && ResidentProductionPlanner.canProduce(scholarRecipe,
                        Map.of("minecraft:iron_ingot", 4, "minecraft:redstone", 1), 1),
                "Scholars must consume the vanilla compass ingredients instead of receiving free instruments");
        var envoyRecipe = ResidentProductionPlanner.recipeFor("envoy").orElseThrow();
        require(envoyRecipe.outputItemId().equals("minecraft:white_banner")
                        && envoyRecipe.ingredients().size() == 2,
                "Envoys must prepare a real banner from wool and a stick");
        var traderRecipe = ResidentProductionPlanner.recipeFor("trader").orElseThrow();
        require(traderRecipe.outputItemId().equals("minecraft:golden_apple")
                        && ResidentProductionPlanner.canProduce(traderRecipe,
                        Map.of("minecraft:apple", 1, "minecraft:gold_ingot", 8), 1),
                "Traders must consume the vanilla golden-apple ingredients for a luxury trade good");
        var weaverRecipe = ResidentProductionPlanner.recipeFor("weaver").orElseThrow();
        require(weaverRecipe.outputItemId().equals("minecraft:white_carpet")
                        && weaverRecipe.outputCount() == 3,
                "Weavers must produce the vanilla three-carpet output from two wool");

        var stockA = StockpileSnapshotPlanner.build(java.util.List.of(
                new StockpileSnapshotPlanner.StackSample("minecraft:bread", 12, 0),
                new StockpileSnapshotPlanner.StackSample("minecraft:oak_planks", 20, 1),
                new StockpileSnapshotPlanner.StackSample("minecraft:stone", 9, 2)));
        var stockB = StockpileSnapshotPlanner.build(java.util.List.of(
                new StockpileSnapshotPlanner.StackSample("minecraft:stone", 9, 2),
                new StockpileSnapshotPlanner.StackSample("minecraft:bread", 12, 0),
                new StockpileSnapshotPlanner.StackSample("minecraft:oak_planks", 20, 1)));
        var stockChanged = StockpileSnapshotPlanner.build(java.util.List.of(
                new StockpileSnapshotPlanner.StackSample("minecraft:bread", 13, 0),
                new StockpileSnapshotPlanner.StackSample("minecraft:oak_planks", 20, 1),
                new StockpileSnapshotPlanner.StackSample("minecraft:stone", 9, 2)));
        require(stockA.fingerprint().equals(stockB.fingerprint())
                        && !stockA.fingerprint().equals(stockChanged.fingerprint()),
                "physical stock snapshot fingerprints must be deterministic regardless of slot order and detect hopper changes");
        require(stockA.food() == 12 && stockA.timber() == 20 && stockA.stone() == 9
                        && stockA.totalItems() == 41 && stockA.stackCount() == 3,
                "physical stock snapshots must classify stack contents without merging them into reserve ledgers");
        var cappedStock = StockpileSnapshotPlanner.build(java.util.List.of(
                new StockpileSnapshotPlanner.StackSample("minecraft:bread", 64, 0),
                new StockpileSnapshotPlanner.StackSample("minecraft:bread", 64, 0)));
        require(cappedStock.food() == 128,
                "physical stock snapshots must preserve actual stack totals below the 4,096-item safety cap");
        var manyStockStacks = new java.util.ArrayList<StockpileSnapshotPlanner.StackSample>();
        for (int i = 0; i < 65; i++) {
            manyStockStacks.add(new StockpileSnapshotPlanner.StackSample("minecraft:bread", 64, 0));
        }
        manyStockStacks.add(null);
        var boundedStock = StockpileSnapshotPlanner.build(manyStockStacks);
        require(boundedStock.food() == 4_096 && boundedStock.totalItems() == 4_160
                        && boundedStock.stackCount() == 65,
                "physical snapshots must cap classified resources, retain total observations and ignore null collection entries safely");
        var extendedStack = StockpileSnapshotPlanner.build(java.util.List.of(
                new StockpileSnapshotPlanner.StackSample("example:oversized_modded_stack", 96, -1)));
        require(extendedStack.totalItems() == 96 && extendedStack.stackCount() == 1,
                "stockpile observation must safely accept modded item stack limits above vanilla 64");

        require(StockpileTransactionJournalPolicy.classify("p-before", "s-before",
                        "p-before", "p-after", "s-before", "s-after")
                        == StockpileTransactionJournalPolicy.Resolution.ABORTED_BOTH_UNCHANGED,
                "an interrupted stockpile transfer with both endpoints unchanged must be classified as safely aborted");
        require(StockpileTransactionJournalPolicy.classify("p-after", "s-after",
                        "p-before", "p-after", "s-before", "s-after")
                        == StockpileTransactionJournalPolicy.Resolution.COMMITTED_BOTH_APPLIED,
                "an interrupted stockpile transfer with both endpoints at their target state must be classified as committed");
        require(StockpileTransactionJournalPolicy.classify("p-after", "s-before",
                        "p-before", "p-after", "s-before", "s-after")
                        == StockpileTransactionJournalPolicy.Resolution.REVIEW_REQUIRED
                        && StockpileTransactionJournalPolicy.blocksFurtherTransfers(
                        StockpileTransactionJournalPolicy.Resolution.REVIEW_REQUIRED),
                "a mixed player/barrel transfer state must block new transfers pending manual review");
        require(StockpileTransactionJournalPolicy.classify("p-unknown", "s-before",
                        "p-before", "p-after", "s-before", "s-after")
                        == StockpileTransactionJournalPolicy.Resolution.REVIEW_REQUIRED,
                "an endpoint changed beyond both recorded snapshots must never be auto-repaired");
        require(StockpileTransactionJournalPolicy.classify("", "s-before",
                        "p-before", "p-after", "s-before", "s-after")
                        == StockpileTransactionJournalPolicy.Resolution.WAITING_FOR_ENDPOINT,
                "recovery must wait when one endpoint is not available for inspection");
        require(PhysicalCargoShipmentPolicy.manifestMatches("cart-fingerprint", "cart-fingerprint")
                        && !PhysicalCargoShipmentPolicy.manifestMatches("cart-fingerprint", "changed-cart")
                        && !PhysicalCargoShipmentPolicy.manifestMatches("", "changed-cart"),
                "physical cargo carts must retain their exact manifest fingerprint and treat unknown snapshots as mismatches");
        require(PhysicalCargoShipmentPolicy.classifySourceDebit(false, "", "before", "after")
                        == PhysicalCargoShipmentPolicy.SourceDebitState.WAITING
                        && PhysicalCargoShipmentPolicy.classifySourceDebit(true, "before", "before", "after")
                        == PhysicalCargoShipmentPolicy.SourceDebitState.UNCHANGED
                        && PhysicalCargoShipmentPolicy.classifySourceDebit(true, "after", "before", "after")
                        == PhysicalCargoShipmentPolicy.SourceDebitState.DEBITED
                        && PhysicalCargoShipmentPolicy.classifySourceDebit(true, "unknown", "before", "after")
                        == PhysicalCargoShipmentPolicy.SourceDebitState.REVIEW_REQUIRED,
                "physical cargo dispatch recovery must distinguish unloaded, unchanged, debited and unknown source states");
        require(PhysicalCargoShipmentPolicy.locksSource(false, "PREPARED")
                        && PhysicalCargoShipmentPolicy.locksSource(false, "REVIEW_REQUIRED")
                        && !PhysicalCargoShipmentPolicy.locksSource(true, "IN_TRANSIT")
                        && !PhysicalCargoShipmentPolicy.locksSource(false, "DELIVERED")
                        && PhysicalCargoShipmentPolicy.locksDestination("DELIVERY_REVIEW_REQUIRED")
                        && PhysicalCargoShipmentPolicy.locksDestination("DESTINATION_REVIEW_REQUIRED")
                        && !PhysicalCargoShipmentPolicy.locksDestination("IN_TRANSIT")
                        && PhysicalCargoShipmentPolicy.locksDestinationJournal("PREPARED")
                        && PhysicalCargoShipmentPolicy.locksDestinationJournal("REVIEW_REQUIRED")
                        && !PhysicalCargoShipmentPolicy.locksDestinationJournal("COMMITTED"),
                "unresolved physical cargo journals must lock only the affected source or destination endpoint");
        var manifestPlan = PhysicalCargoManifestPlanner.plan(new int[]{32, 48, 0, -5}, 64, 27);
        require(manifestPlan != null && manifestPlan.total() == 64
                        && manifestPlan.withdrawals().size() == 2
                        && manifestPlan.withdrawals().get(0).slot() == 0
                        && manifestPlan.withdrawals().get(0).count() == 32
                        && manifestPlan.withdrawals().get(1).slot() == 1
                        && manifestPlan.withdrawals().get(1).count() == 32,
                "physical cargo manifests must create deterministic all-or-nothing slot withdrawals");
        require(PhysicalCargoManifestPlanner.plan(new int[]{5, 3}, 9, 27) == null
                        && PhysicalCargoManifestPlanner.plan(new int[]{5, 3}, 8, 1) == null
                        && PhysicalCargoManifestPlanner.plan(new int[]{64}, 65, 27) == null
                        && PhysicalCargoManifestPlanner.plan(new int[]{64}, 64, 0) == null,
                "physical cargo manifests must reject insufficient stock, excessive amount and slot overflow without partial extraction");
        var destinationChoice = PhysicalCargoDestinationPolicy.select(java.util.List.of(
                new PhysicalCargoDestinationPolicy.Candidate(30L, true, false, false),
                new PhysicalCargoDestinationPolicy.Candidate(20L, false, false, false),
                new PhysicalCargoDestinationPolicy.Candidate(10L, true, true, false),
                new PhysicalCargoDestinationPolicy.Candidate(5L, true, true, true)));
        require(destinationChoice.isPresent() && destinationChoice.getAsLong() == 10L,
                "cargo destination selection must prefer a loaded endpoint that fits and skip locked endpoints");
        var unloadedBeforeFull = PhysicalCargoDestinationPolicy.select(java.util.List.of(
                new PhysicalCargoDestinationPolicy.Candidate(40L, true, false, false),
                new PhysicalCargoDestinationPolicy.Candidate(50L, false, false, false)));
        require(unloadedBeforeFull.isPresent() && unloadedBeforeFull.getAsLong() == 50L
                        && PhysicalCargoDestinationPolicy.select(java.util.List.of(
                        new PhysicalCargoDestinationPolicy.Candidate(1L, true, false, true))).isEmpty(),
                "cargo destination selection must defer to unloaded endpoints before full loaded endpoints and refuse all-locked endpoints");
        require(InventoryMutationJournalPolicy.classify("barrel-before", "barrel-before", "barrel-after")
                        == InventoryMutationJournalPolicy.Resolution.UNCHANGED
                        && InventoryMutationJournalPolicy.classify("barrel-after", "barrel-before", "barrel-after")
                        == InventoryMutationJournalPolicy.Resolution.APPLIED
                        && InventoryMutationJournalPolicy.classify("barrel-mutated-again", "barrel-before", "barrel-after")
                        == InventoryMutationJournalPolicy.Resolution.REVIEW_REQUIRED
                        && InventoryMutationJournalPolicy.classify("", "barrel-before", "barrel-after")
                        == InventoryMutationJournalPolicy.Resolution.WAITING_FOR_CONTAINER,
                "resident production recovery must distinguish unchanged, applied, changed-again and unavailable barrel states");
        require(InventoryMutationJournalPolicy.blocksMutation(InventoryMutationJournalPolicy.Resolution.REVIEW_REQUIRED)
                        && !InventoryMutationJournalPolicy.blocksMutation(InventoryMutationJournalPolicy.Resolution.APPLIED),
                "ambiguous production state must block another batch while completed work can safely resume");

        require(StockpileTransactionJournalPolicy.isTerminal(
                        StockpileTransactionJournalPolicy.Resolution.ABORTED_BOTH_UNCHANGED)
                        && !StockpileTransactionJournalPolicy.isTerminal(
                        StockpileTransactionJournalPolicy.Resolution.REVIEW_REQUIRED),
                "only definitive both-before/both-after journal outcomes may be terminal automatically");
        require(BoundedRecordCapacityPolicy.canWrite(60_000, 60_000, true)
                        && !BoundedRecordCapacityPolicy.canWrite(60_000, 60_000, false)
                        && BoundedRecordCapacityPolicy.canFitNewRecords(59_996, 60_000, 4)
                        && !BoundedRecordCapacityPolicy.canFitNewRecords(59_997, 60_000, 4)
                        && !BoundedRecordCapacityPolicy.canFitNewRecords(-1, 60_000, 1),
                "bounded SavedData must allow updates at capacity, reject new keys at capacity and reserve all records before inventory mutation");

        require(StockpileAuditClockPolicy.isDue(1, 90_000, 200, true)
                        && !StockpileAuditClockPolicy.isDue(90_199, 90_000, 200, false)
                        && StockpileAuditClockPolicy.isDue(90_200, 90_000, 200, false)
                        && !StockpileAuditClockPolicy.isDue(1, 90_000, 200, false)
                        && !StockpileAuditClockPolicy.isDue(1, 0, 0, true),
                "stockpile audits must recover from server tick reset while preserving same-session cadence and rejecting invalid intervals");

        require(SettlementInfrastructureLayout.storage().contains(new SettlementInfrastructureLayout.Offset(-7, 1, -12))
                        && SettlementInfrastructureLayout.storage().contains(new SettlementInfrastructureLayout.Offset(-7, 1, 12))
                        && SettlementInfrastructureLayout.storage().contains(new SettlementInfrastructureLayout.Offset(7, 1, -12))
                        && SettlementInfrastructureLayout.storage().contains(new SettlementInfrastructureLayout.Offset(7, 1, 12)),
                "all four market stockpile offsets must match the generated barrel positions");
        require(new SettlementInfrastructureMetrics(900, 900, 900, 900, 900, 900, 900,
                        9000, 9000, 9000, 9000, 9000).farmTiles() == 512,
                "physical survey metrics must clamp hostile or malformed values");

        require(SpecialBuilderAlignmentResolver.resolve(SpecialBuilderCharacter.NOTCH, alpha, -100)
                == BuilderAlignment.DIVINE, "Notch must always resolve as divine and benevolent");
        require(SpecialBuilderAlignmentResolver.resolve(SpecialBuilderCharacter.PRE_HEROBRINE, alpha, -100)
                == BuilderAlignment.GOOD, "Pre-Herobrine must always resolve as good");
        require(SpecialBuilderAlignmentResolver.resolve(SpecialBuilderCharacter.ENTITY_303, alpha, 20)
                == BuilderAlignment.GOOD, "positive choices should make Entity 303 helpful");
        require(SpecialBuilderAlignmentResolver.resolve(SpecialBuilderCharacter.ENTITY_303, alpha, -20)
                == BuilderAlignment.HOSTILE, "harmful choices should make Entity 303 hostile");
        require(SpecialBuilderAlignmentResolver.resolve(SpecialBuilderCharacter.ENTITY_303, alpha, 0)
                == BuilderAlignment.NEUTRAL, "mixed/unknown conduct should make Entity 303 neutral");
        require(SpecialBuilderAlignmentResolver.resolve(SpecialBuilderCharacter.HEROBRINE, alpha, 20)
                == BuilderAlignment.GOOD, "positive choices should make Herobrine good");
        require(SpecialBuilderAlignmentResolver.resolve(SpecialBuilderCharacter.HEROBRINE, alpha, -20)
                == BuilderAlignment.HOSTILE, "harmful choices should make Herobrine hostile");
        require(SpecialBuilderAlignmentResolver.resolve(SpecialBuilderCharacter.HEROBRINE, alpha, 0, 0L)
                        != SpecialBuilderAlignmentResolver.resolve(SpecialBuilderCharacter.HEROBRINE, alpha, 0, 1L),
                "near-neutral Herobrine disposition should be world-seeded");
        require(SpecialBuilderAlignmentResolver.preHerobrineEligible(false, 24),
                "positive conduct should unlock Pre-Herobrine even before Herobrine appears");
        require(SpecialBuilderAlignmentResolver.preHerobrineEligible(true, -100),
                "Herobrine's presence should also unlock Pre-Herobrine");
        require(!SpecialBuilderAlignmentResolver.preHerobrineEligible(false, 23),
                "Pre-Herobrine should remain unavailable below the conduct threshold");
        require(SpecialBuilderCharacter.fromKey("entity_303").orElseThrow() == SpecialBuilderCharacter.ENTITY_303,
                "special character parser should accept entity_303");
        require(SpecialBuilderCharacter.values().length == 20
                        && SpecialBuilderCharacter.fromKey("indra").orElseThrow() == SpecialBuilderCharacter.INDRA
                        && SpecialBuilderCharacter.AHI_BUDHNYA.key().equals("ahi_budh_nya")
                        && SpecialBuilderCharacter.fromKey("ahi_budh_nya").orElseThrow() == SpecialBuilderCharacter.AHI_BUDHNYA,
                "the named roster must include the expanded canon-approved twenty-character set");
        require(SpecialBuilderCharacter.INDRA.isInvulnerableDivine()
                        && SpecialBuilderCharacter.APAM_NAPAT.isInvulnerableDivine()
                        && SpecialBuilderCharacter.TRITA_APTYA.isInvulnerableDivine()
                        && SpecialBuilderCharacter.AHI_BUDHNYA.isInvulnerableDivine()
                        && SpecialBuilderCharacter.RBHUS.isInvulnerableDivine(),
                "Indra and the approved Rigvedic non-Deva figures must be marked invulnerable divine figures");
        require(SpecialBuilderCharacter.JESSE.isStoryModeCharacter()
                        && SpecialBuilderCharacter.PETRA.isStoryModeCharacter()
                        && SpecialBuilderCharacter.LUKAS.isStoryModeCharacter()
                        && SpecialBuilderCharacter.GABRIEL.isOrderMember()
                        && SpecialBuilderCharacter.ELLEGAARD.isOrderMember()
                        && SpecialBuilderCharacter.MAGNUS.isOrderMember()
                        && SpecialBuilderCharacter.SOREN.isOrderMember()
                        && SpecialBuilderCharacter.IVOR.isOrderMember(),
                "Season 1 cast and exactly five Order of the Stone members must be separately classified");
        require(!SpecialBuilderCharacter.JESSE.isOrderMember(),
                "Jesse must remain outside the Order of the Stone");
        require(SpecialBuilderProfileCatalog.guidance(SpecialBuilderCharacter.IVOR).contains("His decision")
                        && SpecialBuilderProfileCatalog.guidance(SpecialBuilderCharacter.DREADLORD).contains("honor-bound"),
                "named-character dialogue guidance must preserve individual canon roles");
        require(FinalWarPolicy.validChoice("herobrine") && FinalWarPolicy.validChoice("spy")
                        && FinalWarPolicy.validChoice("independent") && !FinalWarPolicy.validChoice("conquer"),
                "final-war stance parsing must be an explicit allowlist");
        require(FinalWarPolicy.shouldAttackPlayer(SpecialBuilderCharacter.DREADLORD, "herobrine")
                        && FinalWarPolicy.shouldAttackPlayer(SpecialBuilderCharacter.HEROBRINE, "dreadlord")
                        && !FinalWarPolicy.shouldAttackPlayer(SpecialBuilderCharacter.HEROBRINE, "neutral"),
                "choosing a faction must make only the opposing war leader target the player");
        require(WarFactionCatalog.all().size() == 2
                        && WarFactionCatalog.get("dreadlord").divisions().size() == 9
                        && WarFactionCatalog.get("herobrine").divisions().size() == 9
                        && WarFactionCatalog.get("dreadlord").generals().size() == 12
                        && WarFactionCatalog.get("herobrine").generals().size() == 12,
                "both war factions must have nine specialised divisions and twelve general command profiles");
        require(WarFactionCatalog.get("dreadlord").generals().stream()
                        .map(WarFactionCatalog.GeneralSlot::temperament).distinct().count() == 12
                        && WarFactionCatalog.get("herobrine").generals().stream()
                        .map(WarFactionCatalog.GeneralSlot::specialty).distinct().count() == 12,
                "each army's general profiles must have twelve distinct authored temperaments and troop specialties");
        require(FinalWarPolicy.returnAt(10_000L) == 178_000L
                        && FinalWarPolicy.returnAt(Long.MAX_VALUE - 5L) == Long.MAX_VALUE
                        && FinalWarPolicy.addInfluence(99) == 100 && FinalWarPolicy.addInfluence(100) == 100,
                "Dreadlord return timing must saturate safely and covert influence must be capped");

        boolean sawNeutral303Mischief = false;
        for (int i = 0; i < 16; i++) {
            String neutral303 = OfflineDialogue.reply("Should I do it?",
                    "Special figure: ENTITY_303\ndisposition: NEUTRAL").toLowerCase(java.util.Locale.ROOT);
            sawNeutral303Mischief |= neutral303.contains("temple") || neutral303.contains("builders")
                    || neutral303.contains("lever") || neutral303.contains("unpredictable");
        }
        require(sawNeutral303Mischief,
                "neutral Entity 303 should occasionally deliver deliberately poor in-game advice");
        String notchLine = OfflineDialogue.reply("Who are you?", "Special figure: NOTCH").toLowerCase(java.util.Locale.ROOT);
        require(notchLine.contains("protect") || notchLine.contains("preserve") || notchLine.contains("power") || notchLine.contains("wisdom"),
                "Notch offline dialogue should keep a benevolent tone");
        String preLine = OfflineDialogue.reply("What should I do?", "Special figure: PRE_HEROBRINE").toLowerCase(java.util.Locale.ROOT);
        require(preLine.contains("mistakes") || preLine.contains("help") || preLine.contains("good")
                        || preLine.contains("protect") || preLine.contains("chance"),
                "Pre-Herobrine offline dialogue should remain benevolent");

        var animationFrames = java.util.List.of(
                new AnimationKeyframeSampler.Keyframe(0.0F, 0.0F, 2.0F, 4.0F),
                new AnimationKeyframeSampler.Keyframe(1.0F, 10.0F, 4.0F, 8.0F));
        float[] midpoint = AnimationKeyframeSampler.sample(animationFrames, 0.5F, 1.0F, false);
        require(Math.abs(midpoint[0] - 5.0F) < 0.0001F && Math.abs(midpoint[1] - 3.0F) < 0.0001F,
                "Blockbench keyframes should interpolate linearly between xyz poses");
        float[] reusable = new float[3];
        AnimationKeyframeSampler.sampleInto(animationFrames, 0.25F, 1.0F, false, reusable);
        require(Math.abs(reusable[0] - 2.5F) < 0.0001F && Math.abs(reusable[2] - 5.0F) < 0.0001F,
                "render-path sampler should write into caller-owned vectors");
        var unsortedFrames = java.util.List.of(
                new AnimationKeyframeSampler.Keyframe(1.0F, 10.0F, 0.0F, 0.0F),
                new AnimationKeyframeSampler.Keyframe(0.0F, 0.0F, 0.0F, 0.0F));
        float[] unsortedMidpoint = AnimationKeyframeSampler.sample(unsortedFrames, 0.5F, 1.0F, false);
        require(Math.abs(unsortedMidpoint[0] - 5.0F) < 0.0001F,
                "external unsorted clips should still be sampled in timestamp order");
        float[] clamped = AnimationKeyframeSampler.sample(animationFrames, 4.0F, 1.0F, false);
        require(Math.abs(clamped[0] - 10.0F) < 0.0001F,
                "non-looping Blockbench clips should clamp to their final pose");
        float[] looped = AnimationKeyframeSampler.sample(animationFrames, 1.25F, 1.0F, true);
        require(Math.abs(looped[0] - 2.5F) < 0.0001F,
                "looping Blockbench clips should wrap by their declared duration");
        float[] single = AnimationKeyframeSampler.sample(
                java.util.List.of(new AnimationKeyframeSampler.Keyframe(0.25F, 3.0F, 4.0F, 5.0F)),
                8.0F, 1.0F, true);
        require(single[0] == 3.0F && single[1] == 4.0F && single[2] == 5.0F,
                "single-keyframe clips should remain stable");
        boolean rejectedInvalidKeyframe = false;
        try { new AnimationKeyframeSampler.Keyframe(0.0F, Float.NaN, 0.0F, 0.0F); }
        catch (IllegalArgumentException expected) { rejectedInvalidKeyframe = true; }
        require(rejectedInvalidKeyframe, "non-finite animation values must be rejected");

        require(CustomEndpointPolicy.parse("http://localhost:1234/v1/chat/completions").getHost().equals("localhost"),
                "local model servers should support loopback HTTP");
        require(CustomEndpointPolicy.parse("https://models.example.net/v1/chat/completions").getScheme().equals("https"),
                "remote custom model endpoints should support HTTPS");
        boolean rejectedRemoteHttp = false;
        try { CustomEndpointPolicy.parse("http://models.example.net/v1/chat/completions"); }
        catch (IllegalArgumentException expected) { rejectedRemoteHttp = true; }
        require(rejectedRemoteHttp, "remote custom endpoints must not receive bearer tokens over plain HTTP");
        boolean rejectedEmbeddedCredentials = false;
        try { CustomEndpointPolicy.parse("https://user:pass@models.example.net/api"); }
        catch (IllegalArgumentException expected) { rejectedEmbeddedCredentials = true; }
        require(rejectedEmbeddedCredentials, "custom endpoint URLs must not embed credentials");

        require(com.ancientbuilders.family.HouseholdLifeEventPlanner.isCheckDue(10L, 5L)
                        && !com.ancientbuilders.family.HouseholdLifeEventPlanner.isCheckDue(9L, 5L)
                        && !com.ancientbuilders.family.HouseholdLifeEventPlanner.isCheckDue(10L, 10L),
                "household story checks should run at five-day intervals rather than every day");
        var householdEvent = com.ancientbuilders.family.HouseholdLifeEventPlanner.plan(
                12345L, alpha, 90L, 3, 1, true);
        require(householdEvent.equals(com.ancientbuilders.family.HouseholdLifeEventPlanner.plan(
                        12345L, alpha, 90L, 3, 1, true)),
                "off-screen household events must be deterministic across save/reload");
        require(com.ancientbuilders.family.HouseholdLifeEventPlanner.plan(12345L, alpha, 90L, 0, 2, false).isEmpty(),
                "a household with no living members cannot create new life events");
        boolean sawMentorship = false;
        boolean sawRemembrance = false;
        for (long day = 0; day < 500; day++) {
            var event = com.ancientbuilders.family.HouseholdLifeEventPlanner.plan(12345L, beta, day, 3, 0, true);
            sawMentorship |= event.map(value -> value.kind().equals("mentorship")).orElse(false);
            var memorial = com.ancientbuilders.family.HouseholdLifeEventPlanner.plan(12345L, alpha, day, 2, 1, false);
            sawRemembrance |= memorial.map(value -> value.kind().equals("remembrance")).orElse(false);
        }
        require(sawMentorship, "families with younger members should sometimes preserve mentorship events");
        require(sawRemembrance, "families with deceased relatives should sometimes create remembrance events");
        var boundedEvent = new com.ancientbuilders.family.HouseholdLifeEventPlanner.Event(
                "test", "A bounded test event.", 50, -50, 200);
        require(boundedEvent.affinityDelta() == 5 && boundedEvent.trustDelta() == -5
                        && boundedEvent.memorySignificance() == 100,
                "household event relationship and memory effects must be bounded");

        DialogueRequestGate dialogueGate = new DialogueRequestGate();
        require(dialogueGate.claim(alpha, 100, 20), "first dialogue request should pass the cooldown gate");
        require(!dialogueGate.claim(alpha, 105, 20), "requests inside the accepted cooldown should be rejected");
        require(dialogueGate.claim(alpha, 120, 20),
                "a rejected attempt must not slide the accepted cooldown timestamp");
        require(dialogueGate.begin(alpha), "the first outstanding dialogue request should start");
        require(!dialogueGate.begin(alpha), "overlapping provider requests for one player must be blocked");
        require(dialogueGate.isInFlight(alpha), "pending request should be represented in the gate");
        dialogueGate.finish(alpha);
        require(!dialogueGate.isInFlight(alpha) && dialogueGate.begin(alpha),
                "completed requests should release the gate for the next conversation");
        dialogueGate.clear(alpha);
        require(!dialogueGate.isInFlight(alpha), "player gate cleanup should clear pending state");

        var routeEvent = com.ancientbuilders.civilization.CaravanRouteEventPlanner.evaluate(
                987654321L, 44L, 12L, "minecraft:the_nether", 18_000L, 0, false);
        require(routeEvent == com.ancientbuilders.civilization.CaravanRouteEventPlanner.evaluate(
                        987654321L, 44L, 12L, "minecraft:the_nether", 18_000L, 0, false),
                "caravan route events must be deterministic across reloads");
        require(com.ancientbuilders.civilization.CaravanRouteEventPlanner.evaluate(
                        987654321L, 44L, 12L, "minecraft:overworld", 100L, 2, false)
                        != com.ancientbuilders.civilization.CaravanRouteEventPlanner.Event.DELAY,
                "a caravan must not suffer more than two route delays");
        require(com.ancientbuilders.civilization.CaravanRouteEventPlanner.evaluate(
                        987654321L, 44L, 12L, "minecraft:overworld", 100L, 1, true)
                        == com.ancientbuilders.civilization.CaravanRouteEventPlanner.Event.RECOVER
                        || com.ancientbuilders.civilization.CaravanRouteEventPlanner.evaluate(
                        987654321L, 44L, 12L, "minecraft:overworld", 100L, 1, true)
                        == com.ancientbuilders.civilization.CaravanRouteEventPlanner.Event.CLEAR,
                "delayed caravans must recover or continue without cargo loss");

        boolean observedDelay = false;
        boolean observedRecovery = false;
        for (long seed = 0; seed < 10_000L; seed++) {
            observedDelay |= com.ancientbuilders.civilization.CaravanRouteEventPlanner.evaluate(
                    seed, 7L, 3L, "minecraft:the_nether", 20_000L, 0, false)
                    == com.ancientbuilders.civilization.CaravanRouteEventPlanner.Event.DELAY;
            observedRecovery |= com.ancientbuilders.civilization.CaravanRouteEventPlanner.evaluate(
                    seed, 7L, 4L, "minecraft:the_nether", 20_000L, 1, true)
                    == com.ancientbuilders.civilization.CaravanRouteEventPlanner.Event.RECOVER;
        }
        require(observedDelay && observedRecovery,
                "route planner must produce both bounded incidents and recovery across deterministic world seeds");

        var terrainCells = new java.util.ArrayList<com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Cell>();
        for (int x = 0; x <= 10; x++) {
            for (int z = 0; z <= 10; z++) {
                // A wall blocks the direct line. The only opening is around its southern end.
                if (x == 5 && z <= 9) continue;
                terrainCells.add(new com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Cell(x, 64, z, true));
            }
        }
        var terrainStart = new com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Point(1, 64, 5);
        var terrainGoal = new com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Point(9, 64, 5);
        var terrainPlan = com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.plan(
                terrainCells, terrainStart, terrainGoal, 512, 1);
        var terrainPlanRepeat = com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.plan(
                terrainCells, terrainStart, terrainGoal, 512, 1);
        require(terrainPlan != null && terrainPlan.waypoints().size() >= 3
                        && terrainPlan.waypoints().get(0).equals(terrainStart)
                        && terrainPlan.waypoints().get(terrainPlan.waypoints().size() - 1).equals(terrainGoal)
                        && terrainPlan.waypoints().equals(terrainPlanRepeat.waypoints()),
                "terrain-aware caravan A* must find a deterministic detour around blocked columns");
        require(terrainPlan.expandedNodes() <= 512 && terrainPlan.cost() > 80,
                "terrain route search must remain bounded and account for its detour cost");
        var weightedCells = new java.util.ArrayList<com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Cell>();
        for (int x = 0; x <= 4; x++) {
            weightedCells.add(new com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Cell(
                    x, 64, 0, true, 0)); // a paved/dirt-path corridor
            weightedCells.add(new com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Cell(
                    x, 64, 1, true, 14)); // rough open ground
            weightedCells.add(new com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Cell(
                    x, 64, 2, true, 14));
        }
        var weightedPlan = com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.plan(
                weightedCells,
                new com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Point(0, 64, 1),
                new com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Point(4, 64, 1), 128, 1);
        require(weightedPlan != null && weightedPlan.waypoints().stream().anyMatch(point -> point.z() == 0)
                        && weightedPlan.cost() < 100,
                "caravan A* must prefer a safe prepared corridor over a shorter but much rougher route when traversal costs justify it");
        require(com.ancientbuilders.civilization.CaravanTerrainTraversalPolicy.cost("minecraft:dirt_path")
                        < com.ancientbuilders.civilization.CaravanTerrainTraversalPolicy.cost("minecraft:soul_sand")
                        && com.ancientbuilders.civilization.CaravanTerrainTraversalPolicy.cost("minecraft:rail") == 0
                        && com.ancientbuilders.civilization.CaravanTerrainTraversalPolicy.cost("minecraft:unknown_safe_block") == 4,
                "surface traversal costs must prefer prepared roads/rails, penalise difficult ground and handle unknown blocks deterministically");
        boolean terrainStepsAdjacent = true;
        for (int index = 1; index < terrainPlan.waypoints().size(); index++) {
            var previous = terrainPlan.waypoints().get(index - 1);
            var current = terrainPlan.waypoints().get(index);
            int dx = Math.abs(current.x() - previous.x());
            int dy = Math.abs(current.y() - previous.y());
            int dz = Math.abs(current.z() - previous.z());
            terrainStepsAdjacent &= dx <= 1 && dy <= 1 && dz <= 1 && (dx + dz > 0);
        }
        require(terrainStepsAdjacent,
                "physical caravan paths must preserve every adjacent safe step instead of jumping between compressed corners");
        require(com.ancientbuilders.civilization.CaravanRoutePlanPolicy.canReuse(
                        "local_terrain_path", 140L, 60L, 9, 5, 8, 5, 2, 6, 100L, 2),
                "a fresh route segment with a nearby target and remaining waypoints should be reusable");
        require(!com.ancientbuilders.civilization.CaravanRoutePlanPolicy.canReuse(
                        "local_terrain_path", 161L, 60L, 9, 5, 8, 5, 2, 6, 100L, 2),
                "route segments must expire when their planning age exceeds the bound");
        require(!com.ancientbuilders.civilization.CaravanRoutePlanPolicy.canReuse(
                        "local_terrain_path", 100L, 60L, 15, 5, 8, 5, 2, 6, 100L, 2),
                "route segments must be replanned when the moving target drifts too far");
        require(!com.ancientbuilders.civilization.CaravanRoutePlanPolicy.canReuse(
                        "waiting_for_loaded_safe_path", 100L, 60L, 9, 5, 8, 5, 2, 6, 100L, 2),
                "blocked routes must not be mistaken for reusable paths");
        require(com.ancientbuilders.civilization.CaravanRoutePlanPolicy.cursorMatchesActor(4, 7, 4, 7)
                        && !com.ancientbuilders.civilization.CaravanRoutePlanPolicy.cursorMatchesActor(4, 7, 5, 7)
                        && com.ancientbuilders.civilization.CaravanRoutePlanPolicy.isAdjacentStep(4, 7, 5, 8)
                        && !com.ancientbuilders.civilization.CaravanRoutePlanPolicy.isAdjacentStep(4, 7, 6, 7),
                "persisted cargo route cursors must match the cart and only advance one horizontal cell at a time");
        require(!com.ancientbuilders.civilization.CaravanRoutePlanPolicy.shouldRetry(159L, 60L, 100L)
                        && com.ancientbuilders.civilization.CaravanRoutePlanPolicy.shouldRetry(160L, 60L, 100L)
                        && com.ancientbuilders.civilization.CaravanRoutePlanPolicy.shouldRetry(40L, 60L, 100L),
                "blocked terrain rescans must respect cooldowns but retry immediately after server-tick rollback");
        var longSegment = com.ancientbuilders.civilization.CaravanRoutePlanPolicy.nextSegmentTarget(
                0, 0, 100, -50, 12);
        require(longSegment.x() == 12 && longSegment.z() == -6,
                "long caravan journeys must resolve to a bounded, direction-preserving local segment");
        var closeSegment = com.ancientbuilders.civilization.CaravanRoutePlanPolicy.nextSegmentTarget(
                10, -10, 15, -7, 12);
        require(closeSegment.x() == 15 && closeSegment.z() == -7,
                "a destination already inside the local route span must remain the exact segment target");
        int segmentX = 0;
        int segmentZ = 0;
        int segmentCount = 0;
        while ((segmentX != 100 || segmentZ != -50) && segmentCount < 32) {
            var next = com.ancientbuilders.civilization.CaravanRoutePlanPolicy.nextSegmentTarget(
                    segmentX, segmentZ, 100, -50, 12);
            require(Math.max(Math.abs(next.x() - segmentX), Math.abs(next.z() - segmentZ)) <= 12,
                    "every local route segment must remain inside the bounded terrain sample span");
            require((next.x() - segmentX) * 100L >= 0L && (next.z() - segmentZ) * -50L >= 0L,
                    "successive local segments must not reverse away from the destination");
            segmentX = next.x();
            segmentZ = next.z();
            segmentCount++;
        }
        require(segmentX == 100 && segmentZ == -50 && segmentCount > 1,
                "repeated local segment planning must eventually reach distant destinations without a teleport");
        require(com.ancientbuilders.civilization.CaravanRoutePlanPolicy.shouldWaitForSavedActor(true, false, false)
                        && !com.ancientbuilders.civilization.CaravanRoutePlanPolicy.shouldWaitForSavedActor(true, true, false)
                        && !com.ancientbuilders.civilization.CaravanRoutePlanPolicy.shouldWaitForSavedActor(false, false, false)
                        && !com.ancientbuilders.civilization.CaravanRoutePlanPolicy.shouldWaitForSavedActor(true, false, true),
                "a saved caravan actor in an unloaded chunk must not be duplicated before its entity loads");
        String[] hazardousRouteBlocks = {
                "minecraft:fire", "minecraft:soul_fire", "minecraft:cactus",
                "minecraft:sweet_berry_bush", "minecraft:wither_rose", "minecraft:magma_block",
                "minecraft:campfire", "minecraft:soul_campfire", "minecraft:powder_snow",
                "minecraft:pointed_dripstone", "minecraft:hopper"
        };
        for (String blockId : hazardousRouteBlocks) {
            require(com.ancientbuilders.civilization.CaravanTerrainSafetyPolicy.isHazardousBlock(blockId),
                    "caravan terrain sampling must reject hazardous block " + blockId);
        }
        require(!com.ancientbuilders.civilization.CaravanTerrainSafetyPolicy.isHazardousBlock("minecraft:grass_block")
                        && !com.ancientbuilders.civilization.CaravanTerrainSafetyPolicy.isHazardousBlock(null),
                "ordinary terrain and null identifiers must remain safe policy inputs");
        var blockedCorner = com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.plan(
                java.util.List.of(
                        new com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Cell(0, 64, 0, true),
                        new com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Cell(1, 64, 1, true)),
                new com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Point(0, 64, 0),
                new com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Point(1, 64, 1), 32, 1);
        require(blockedCorner == null,
                "terrain route search must not diagonally cut between two blocked orthogonal cells");
        var heightBlocked = com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.plan(
                java.util.List.of(
                        new com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Cell(0, 64, 0, true),
                        new com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Cell(1, 67, 0, true)),
                new com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Point(0, 64, 0),
                new com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.Point(1, 67, 0), 32, 1);
        require(heightBlocked == null,
                "terrain routes must reject elevation jumps greater than the configured safe step");
        var boundedRoute = com.ancientbuilders.civilization.CaravanTerrainRoutePlanner.plan(
                terrainCells, terrainStart, terrainGoal, 1, 1);
        require(boundedRoute == null,
                "terrain route search must return no route instead of exceeding its node expansion budget");

        require(com.ancientbuilders.civilization.SettlementCrisisPlanner.evaluate(0, 500, 0)
                        == com.ancientbuilders.civilization.SettlementCrisisPlanner.Response.NORMAL,
                "well supplied settlements should retain normal consumption policy");
        require(com.ancientbuilders.civilization.SettlementCrisisPlanner.evaluate(2, 30, 1)
                        == com.ancientbuilders.civilization.SettlementCrisisPlanner.Response.CONSERVE,
                "early scarcity should trigger measured conservation");
        require(com.ancientbuilders.civilization.SettlementCrisisPlanner.evaluate(5, 4, 3)
                        == com.ancientbuilders.civilization.SettlementCrisisPlanner.Response.SEEK_AID,
                "sustained critical scarcity should request aid");
        require(com.ancientbuilders.civilization.SettlementCrisisPlanner.foodConsumption(100,
                        com.ancientbuilders.civilization.SettlementCrisisPlanner.Response.CONSERVE) < 100
                        && com.ancientbuilders.civilization.SettlementCrisisPlanner.foodConsumption(100,
                        com.ancientbuilders.civilization.SettlementCrisisPlanner.Response.SEEK_AID) < 86,
                "scarcity responses should reduce consumption without negative or unbounded values");

        var worksiteA = java.util.UUID.fromString("00000000-0000-0000-0000-0000000000a1");
        var worksiteB = java.util.UUID.fromString("00000000-0000-0000-0000-0000000000b2");
        String overworld = "minecraft:overworld";
        long packedWorksite = 0x123456789L;
        require(com.ancientbuilders.entity.WorksiteReservationRegistry.isAvailable(
                        overworld, packedWorksite, worksiteA, 100L),
                "unclaimed work sites should be available to residents");
        require(com.ancientbuilders.entity.WorksiteReservationRegistry.claim(
                        overworld, packedWorksite, worksiteA, 100L, 160L),
                "the first resident should claim an available work site");
        require(!com.ancientbuilders.entity.WorksiteReservationRegistry.claim(
                        overworld, packedWorksite, worksiteB, 120L, 160L),
                "another resident must not claim an active work-site lease");
        require(com.ancientbuilders.entity.WorksiteReservationRegistry.claim(
                        overworld, packedWorksite, worksiteA, 140L, 160L),
                "the lease owner should be able to renew its own reservation");
        require(com.ancientbuilders.entity.WorksiteReservationRegistry.claim(
                        "minecraft:the_nether", packedWorksite, worksiteB, 140L, 160L),
                "identical block coordinates in another dimension must be independent");
        com.ancientbuilders.entity.WorksiteReservationRegistry.release(
                overworld, packedWorksite, worksiteB);
        require(!com.ancientbuilders.entity.WorksiteReservationRegistry.isAvailable(
                        overworld, packedWorksite, worksiteB, 150L),
                "a non-owner must not release another resident's reservation");
        com.ancientbuilders.entity.WorksiteReservationRegistry.release(
                overworld, packedWorksite, worksiteA);
        require(com.ancientbuilders.entity.WorksiteReservationRegistry.claim(
                        overworld, packedWorksite, worksiteB, 151L),
                "the released work site should be claimable by another resident");
        require(com.ancientbuilders.entity.WorksiteReservationRegistry.activeCount(400L) == 0,
                "expired runtime-only worksite leases must be pruned");
        for (int i = 0; i < 5_000; i++) {
            var resident = java.util.UUID.nameUUIDFromBytes(("resident-" + i).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            require(com.ancientbuilders.entity.WorksiteReservationRegistry.claim(
                            overworld, i, resident, 500L, 40L),
                    "bounded resident reservation load should accept ordinary concurrent work sites");
        }
        require(com.ancientbuilders.entity.WorksiteReservationRegistry.activeCount(540L) == 0,
                "mass expired worksite reservations should be removed in one bounded cleanup");
        Object firstServerSession = new Object();
        com.ancientbuilders.entity.WorksiteReservationRegistry.beginSession(firstServerSession);
        require(com.ancientbuilders.entity.WorksiteReservationRegistry.claim(
                        overworld, packedWorksite, worksiteA, 10L),
                "a new server session should accept worksite leases");
        com.ancientbuilders.entity.WorksiteReservationRegistry.beginSession(firstServerSession);
        require(com.ancientbuilders.entity.WorksiteReservationRegistry.activeCount(11L) == 1,
                "re-entering the same server session must preserve active reservations");
        com.ancientbuilders.entity.WorksiteReservationRegistry.beginSession(new Object());
        require(com.ancientbuilders.entity.WorksiteReservationRegistry.activeCount(0L) == 0,
                "reopening a world with reset game time must clear stale runtime leases");

        require(BuilderSimulationBudget.routineInterval(true) == 40, "low-memory routine updates should be staggered at 40 ticks");
        require(BuilderSimulationBudget.societyInterval(true) == 2_400, "low-memory society updates should run every 120 seconds");
        require(com.ancientbuilders.quest.QuestEventType.valueOf("HERB_GATHERED")
                        == com.ancientbuilders.quest.QuestEventType.HERB_GATHERED
                        && com.ancientbuilders.quest.QuestEventType.valueOf("STOCKPILE_AUDITED")
                        == com.ancientbuilders.quest.QuestEventType.STOCKPILE_AUDITED
                        && com.ancientbuilders.quest.QuestCatalog.find("the_herbalists_gathering").isPresent()
                        && com.ancientbuilders.quest.QuestCatalog.find("the_fields_and_the_garden").isPresent(),
                "the new physical herbalist harvest must have an event and player-visible quest support");
        require(BuilderSimulationBudget.societyInterval(false) == 1_200, "normal society updates should keep the 60-second cadence");
        require(BuilderSimulationBudget.directoryInterval(true) == 400, "low-memory directory writes should be less frequent");
        int phaseA = Math.floorMod(alpha.hashCode(), 2_400);
        int phaseB = Math.floorMod(beta.hashCode(), 2_400);
        require(phaseA != phaseB, "sample Builder UUIDs should be staggered across society ticks");
        require(BuilderSimulationBudget.shouldRun(alpha, phaseA, 2_400), "an entity should run on its deterministic phase");
        require(!BuilderSimulationBudget.shouldRun(alpha, phaseA + 1, 2_400), "an entity should not run on adjacent unbudgeted ticks");

        require(MemoryImportance.significance("I promise I will return tomorrow.") >= 50,
                "durable promises should be weighted as important memories");
        require(MemoryImportance.category("I betrayed you yesterday.").equals("betrayal"),
                "serious betrayal should take precedence as the durable memory category");
        require(MemoryImportance.significance("Hello there.") < 30,
                "ordinary greetings must not pollute long-term memory");
        require(MemoryImportance.category("I prefer quiet places.").equals("player_preference"),
                "player preferences should be stored under a stable category");
        require(MemoryImportance.category("I want to learn the old Builder language.").equals("player_goal"),
                "long-term player goals should receive a distinct durable category");
        require(MemoryImportance.category("Please do not tell anyone about this.").equals("player_boundary"),
                "privacy boundaries should be treated as important durable memory");
        require(MemoryImportance.category("My sister died yesterday.").equals("major_loss")
                        && MemoryImportance.category("My sister is visiting tomorrow.").equals("family_event"),
                "major loss must take precedence over broad family-event classification");
        require(MemoryImportance.category("My mother passed away last winter.").equals("major_loss"),
                "major-loss extraction must recognize common indirect phrasing");

        com.ancientbuilders.ai.ProviderCircuitBreaker circuit = new com.ancientbuilders.ai.ProviderCircuitBreaker();
        long firstExpiry = circuit.recordFailure("gemini", 1_000_000_000L);
        require(firstExpiry == 16_000_000_000L && circuit.isCoolingDown("GEMINI", 2_000_000_000L),
                "provider circuit must apply a case-insensitive 15-second first cooldown");
        long secondExpiry = circuit.recordFailure("gemini", 20_000_000_000L);
        require(secondExpiry == 50_000_000_000L,
                "consecutive provider failures must increase the cooldown to 30 seconds");
        require(!circuit.isCoolingDown("cohere", 21_000_000_000L),
                "one provider failure must not block a different provider");
        circuit.recordSuccess("gemini");
        require(circuit.consecutiveFailures("gemini") == 0 && !circuit.isCoolingDown("gemini", 21_000_000_000L),
                "a successful provider response must close and reset its circuit");
        long maxExpiry = 0L;
        for (int failure = 0; failure < 20; failure++) maxExpiry = circuit.recordFailure("gemini", 100L);
        require(maxExpiry == 180_000_000_100L && circuit.consecutiveFailures("gemini") == 16,
                "provider cooldown and failure history must remain bounded");

        java.util.List<BuilderMemoryRecord> recallCandidates = new java.util.ArrayList<>();
        for (int i = 0; i < 8; i++) {
            recallCandidates.add(BuilderMemoryRecord.create(alpha, "player_said",
                    "Recent ordinary conversation topic number " + i, 90_000L + i, 55));
        }
        recallCandidates.add(BuilderMemoryRecord.create(alpha, "promise",
                "The player promised to return to the western settlement.", 500L, 95));
        recallCandidates.add(BuilderMemoryRecord.create(alpha, "player_boundary",
                "The player asked me not to reveal a private matter.", 800L, 90));
        recallCandidates.add(BuilderMemoryRecord.create(alpha, "family_event",
                "The player told me about their sister.", 1_000L, 75));
        var selectedMemories = com.ancientbuilders.dialogue.DialogueMemorySelector.select(
                recallCandidates, 100_000L, 6, "Will you remember that I will return?");
        require(selectedMemories.size() == 6,
                "memory selection must fill the bounded context when candidates are available");
        require(selectedMemories.stream().anyMatch(memory -> memory.category().equals("promise")),
                "an old high-significance promise must survive a flood of recent ordinary turns");
        require(selectedMemories.stream().anyMatch(memory -> memory.category().equals("player_boundary")),
                "player privacy boundaries must remain retrievable in long conversations");
        require(selectedMemories.stream().anyMatch(memory -> memory.category().equals("family_event")),
                "important family memories must remain available to dialogue context");
        require(selectedMemories.stream().map(BuilderMemoryRecord::createdAtTick).toList().equals(
                        selectedMemories.stream().map(BuilderMemoryRecord::createdAtTick).sorted().toList()),
                "selected memories must be returned in chronological narrative order");
        java.util.List<BuilderMemoryRecord> allCritical = new java.util.ArrayList<>();
        String[] criticalCategories = {"promise", "betrayal", "family_event", "major_help", "major_loss",
                "identity_revealed", "player_boundary", "player_correction", "warning_given",
                "quest_choice", "relationship_change"};
        for (int i = 0; i < criticalCategories.length; i++) {
            allCritical.add(BuilderMemoryRecord.create(alpha, criticalCategories[i],
                    "Protected event " + criticalCategories[i], i + 1L, 80));
        }
        for (int i = 0; i < 12; i++) {
            allCritical.add(BuilderMemoryRecord.create(alpha, "player_said",
                    "Recent repeated small talk " + i, 200_000L + i, 90));
        }
        var protectedContext = com.ancientbuilders.dialogue.DialogueMemorySelector.select(
                allCritical, 300_000L, 12, "Tell me what you remember.");
        require(protectedContext.size() == 12
                        && java.util.Arrays.stream(criticalCategories).allMatch(category ->
                        protectedContext.stream().anyMatch(memory -> memory.category().equals(category))),
                "the full twelve-memory dialogue budget must preserve every distinct critical category before recent small talk");

        require(BuilderRescuePolicy.eligible(true, false, 0, 10),
                "trusted, non-hostile living Builders should be rescue-eligible");
        require(!BuilderRescuePolicy.eligible(true, true, 100, 100),
                "hostile Builders must never be selected as rescuers");
        require(!BuilderRescuePolicy.eligible(false, false, 100, 100),
                "dead Builders must never be selected as rescuers");
        require(!BuilderRescuePolicy.eligible(true, false, -26, 100),
                "very hostile relationships must not qualify for rescue");
        require(BuilderRescuePolicy.chance(100, 100, false) <= 0.88D,
                "rescue probability must remain capped");
        require(BuilderRescuePolicy.chance(0, 50, true) < BuilderRescuePolicy.chance(0, 50, false),
                "rival relationships must sharply reduce rescue probability");
        require(QuestCatalog.all().size() >= 144
                        && QuestCatalog.find("the_first_physical_delivery").isPresent()
                        && QuestCatalog.find("the_long_road_courier").isPresent()
                        && QuestCatalog.find("the_storehouse_between_us").isPresent(),
                "quest catalog must include distinct physical cargo delivery progression");
        require(QuestCatalog.find("weather_observer").isPresent()
                        && QuestCatalog.find("trusted_guard").isPresent()
                        && QuestCatalog.find("gift_courier").isPresent()
                        && QuestCatalog.find("the_archivists_circuit").isPresent()
                        && QuestCatalog.find("the_last_three_trials").isPresent()
                        && QuestCatalog.find("the_wayfarers_compact").isPresent(),
                "weather, rescue and gift quest definitions must be registered");

        RelationshipRecord relation = new RelationshipRecord(beta, alpha, 140, -150, "x".repeat(80), 12);
        require(relation.firstParticipantId().equals(alpha), "relationship UUID ordering");
        require(relation.affinity() == 100 && relation.trust() == -100, "relationship value clamps");
        require(relation.relationshipType().length() == 48, "relationship type length bound");
        require(relation.key().equals(new RelationshipRecord(alpha, beta, 0, 0, "known", 0).key()),
                "relationship key must be direction independent");

        BuilderMemoryRecord memory = BuilderMemoryRecord.create(beta, "c".repeat(80), "m".repeat(600), 44, 150);
        require(memory.category().length() == 48, "memory category length bound");
        require(memory.summary().length() == 512, "memory summary length bound");
        require(memory.significance() == 100, "memory significance clamp");

        require(MemoryImportance.category("I am interested in ancient architecture") .equals("player_interest"),
                "explicit curiosity should be stored separately from a long-term goal");
        require(MemoryImportance.category("My father died last winter") .equals("major_loss"),
                "explicit major loss should be assigned a durable memory category");
        require(MemoryImportance.category("My goal is to learn the old language") .equals("player_goal"),
                "long-term goals should be classified separately from casual interests");
        require(OfflineDialogue.reply("How are you?", "[{\"category\":\"major_loss\"}]")
                        .toLowerCase(java.util.Locale.ROOT).contains("loss"),
                "offline dialogue should acknowledge a remembered major loss with care");
        require(OfflineDialogue.reply("What should I study?", "[{\"category\":\"player_interest\"}]")
                        .toLowerCase(java.util.Locale.ROOT).matches("(?s).*(interest|curiosity).*"),
                "offline dialogue should recognise remembered interests");
        require(OfflineDialogue.reply("What now?", "[{\"category\":\"warning_given\"}]")
                        .toLowerCase(java.util.Locale.ROOT).contains("warn"),
                "offline dialogue should recall warnings already given");

        var memorySource = new java.util.ArrayList<BuilderMemoryRecord>();
        for (int i = 0; i < 8; i++) memorySource.add(BuilderMemoryRecord.create(alpha, "player_said",
                "Ordinary repeated conversation " + i, 10_000L + i, 25));
        memorySource.add(BuilderMemoryRecord.create(alpha, "promise", "I promised to return to this settlement.", 500L, 85));
        memorySource.add(BuilderMemoryRecord.create(alpha, "betrayal", "The player admitted breaking trust.", 600L, 90));
        memorySource.add(BuilderMemoryRecord.create(alpha, "family_event", "The player spoke about a sibling.", 700L, 75));
        memorySource.add(BuilderMemoryRecord.create(alpha, "player_boundary", "The player asked that a subject stay private.", 800L, 95));
        memorySource.add(BuilderMemoryRecord.create(alpha, "major_loss", "The player shared a significant loss.", 900L, 90));
        memorySource.add(BuilderMemoryRecord.create(alpha, "player_correction", "The player corrected an earlier assumption.", 1_000L, 70));
        var selectedMemoriesDiverse = com.ancientbuilders.dialogue.DialogueMemorySelector.select(
                memorySource, 20_000L, 6, "Can we talk about the family and promise?");
        require(selectedMemoriesDiverse.size() == 6, "memory selection should fill the bounded context window");
        var selectedCategories = selectedMemoriesDiverse.stream().map(BuilderMemoryRecord::category).collect(java.util.stream.Collectors.toSet());
        require(selectedCategories.containsAll(java.util.Set.of("promise", "betrayal", "family_event",
                        "player_boundary", "major_loss", "player_correction")),
                "important memory categories must not be crowded out by repeated ordinary dialogue");
        require(selectedMemoriesDiverse.equals(com.ancientbuilders.dialogue.DialogueMemorySelector.select(
                        memorySource, 20_000L, 6, "Can we talk about the family and promise?")),
                "memory selection should remain deterministic for the same saved records and query");
        require(com.ancientbuilders.dialogue.DialogueMemorySelector.select(memorySource, 20_000L, 99, "")
                        .size() <= 12,
                "dialogue memory selection must enforce its hard maximum");

        var evictionRecords = new java.util.ArrayList<BuilderMemoryRecord>();
        evictionRecords.add(BuilderMemoryRecord.create(alpha, "promise", "I promised to return to the archive.", 1L, 90));
        for (int i = 0; i < 63; i++) {
            evictionRecords.add(BuilderMemoryRecord.create(alpha, "general", "Routine observation " + i, i + 2L, 10));
        }
        int ordinaryEviction = com.ancientbuilders.dialogue.MemoryRetentionPolicy.evictionIndex(
                evictionRecords, "general", 15);
        require(ordinaryEviction > 0,
                "ordinary new notes must evict a low-priority record, never an old promise");
        int criticalEviction = com.ancientbuilders.dialogue.MemoryRetentionPolicy.evictionIndex(
                evictionRecords, "major_loss", 95);
        require(criticalEviction > 0,
                "a high-priority event may replace ordinary memory while preserving a durable promise");
        var protectedOnly = java.util.List.of(
                BuilderMemoryRecord.create(alpha, "promise", "A durable promise", 1L, 95),
                BuilderMemoryRecord.create(alpha, "betrayal", "A serious betrayal", 2L, 95));
        require(com.ancientbuilders.dialogue.MemoryRetentionPolicy.evictionIndex(
                        protectedOnly, "general", 100) == -1,
                "ordinary notes must not displace durable memories even at a full memory cap");
        var globalMemoryStores = new java.util.HashMap<java.util.UUID, java.util.List<BuilderMemoryRecord>>();
        globalMemoryStores.put(alpha, protectedOnly);
        globalMemoryStores.put(beta, java.util.List.of(
                BuilderMemoryRecord.create(beta, "general", "An expendable global note", 3L, 5)));
        var globalCandidate = com.ancientbuilders.dialogue.MemoryRetentionPolicy.globalEvictionCandidate(
                globalMemoryStores, "major_loss", 95);
        require(globalCandidate != null && globalCandidate.builderId().equals(beta),
                "global memory pressure must evict ordinary notes across Builders before durable records");
        require(com.ancientbuilders.dialogue.MemoryRetentionPolicy.globalEvictionCandidate(
                        globalMemoryStores, "general", 1) == null,
                "a lower-priority note must not displace protected records at the global memory cap");

        AdventureJournalEntry journal = AdventureJournalEntry.create("cat", "event", "s".repeat(600), "minecraft:overworld", 99);
        require(journal.summary().length() == 512, "journal summary length bound");

        DiscoveryRecord discovery = DiscoveryRecord.create("discovery", "minecraft:the_nether", 1, 2, 3, 55);
        require(!discovery.completed(), "new discovery must start incomplete");

        BuilderPersonality generated = BuilderPersonality.generatedFor(alpha);
        var offscreenDecision = com.ancientbuilders.simulation.OffscreenDecisionPlanner.plan(
                987654L, alpha, 45L, "GROWER", generated, 12, 50, 20, 10);
        require(offscreenDecision.goal().equals("secure_community_supplies")
                        && offscreenDecision.category().equals("supply"),
                "low food reserves should produce a supply-priority off-screen decision");
        require(offscreenDecision.equals(com.ancientbuilders.simulation.OffscreenDecisionPlanner.plan(
                        987654L, alpha, 45L, "GROWER", generated, 12, 50, 20, 10)),
                "off-screen resident decisions must be deterministic across restarts");
        var cautiousDecision = com.ancientbuilders.simulation.OffscreenDecisionPlanner.plan(
                987654L, beta, 46L, "SENTINEL", new BuilderPersonality(20, 30, 80, 95, 70),
                500, 50, 60, 90);
        require(cautiousDecision.goal().equals("protect_community_stability")
                        && cautiousDecision.category().equals("defence"),
                "cautious sentinels should prioritise stability when regional tension is high");
        boolean rejectedNegativeOffscreenDay = false;
        try {
            com.ancientbuilders.simulation.OffscreenDecisionPlanner.plan(
                    987654L, alpha, -1L, "GROWER", generated, 20, 50, 20, 10);
        } catch (IllegalArgumentException expected) {
            rejectedNegativeOffscreenDay = true;
        }
        require(rejectedNegativeOffscreenDay, "negative off-screen decision days must be rejected");
        var crisisPersonality = new BuilderPersonality(100, 100, 0, 100, 100);
        for (long crisisDay = 0; crisisDay < 250; crisisDay++) {
            var crisisDecision = com.ancientbuilders.simulation.OffscreenDecisionPlanner.plan(
                    456789L, alpha, crisisDay, "SCOUT", crisisPersonality, 0, 100, 100, 0);
            require(crisisDecision.goal().equals("secure_community_supplies"),
                    "urgent food shortages must not be overwritten by optional personal goals");
        }
        for (long crisisDay = 0; crisisDay < 250; crisisDay++) {
            var crisisDecision = com.ancientbuilders.simulation.OffscreenDecisionPlanner.plan(
                    456789L, beta, crisisDay, "SENTINEL", crisisPersonality, 500, 100, 100, 100);
            require(crisisDecision.goal().equals("protect_community_stability"),
                    "urgent security conditions must not be overwritten by optional personal goals");
        }

        var caravanSites = java.util.List.of(
                new com.ancientbuilders.civilization.SettlementCaravanPlanner.StockSite(
                        "a", 10, java.util.Map.of("food", 100, "timber", 40)),
                new com.ancientbuilders.civilization.SettlementCaravanPlanner.StockSite(
                        "b", 10, java.util.Map.of("food", 0, "timber", 0)));
        var caravanTransfers = com.ancientbuilders.civilization.SettlementCaravanPlanner.plan(
                caravanSites, java.util.List.of("food", "timber"));
        require(!caravanTransfers.isEmpty(), "uneven settlement reserves should create caravan transfers");
        require(caravanTransfers.stream().mapToInt(
                        com.ancientbuilders.civilization.SettlementCaravanPlanner.Transfer::amount).sum() <= 64,
                "daily caravan planning must respect per-resource transfer budgets");
        require(caravanTransfers.equals(com.ancientbuilders.civilization.SettlementCaravanPlanner.plan(
                        caravanSites, java.util.List.of("food", "timber"))),
                "caravan plans must be deterministic across restarts");
        for (String resource : java.util.List.of("food", "timber")) {
            int before = caravanSites.stream().mapToInt(site -> site.stock(resource)).sum();
            int moved = caravanTransfers.stream().filter(transfer -> transfer.resource().equals(resource))
                    .mapToInt(com.ancientbuilders.civilization.SettlementCaravanPlanner.Transfer::amount).sum();
            require(moved >= 0 && before == caravanSites.stream().mapToInt(site -> site.stock(resource)).sum(),
                    "planning must not mutate source snapshots");
            require(moved <= com.ancientbuilders.civilization.SettlementCaravanPlanner.MAX_UNITS_PER_RESOURCE_PER_DAY,
                    "per-resource daily caravan budget must be enforced");
            java.util.Map<String, Integer> simulated = new java.util.HashMap<>();
            caravanSites.forEach(site -> simulated.put(site.id(), site.stock(resource)));
            for (var transfer : caravanTransfers.stream().filter(t -> t.resource().equals(resource)).toList()) {
                require(transfer.amount() <= com.ancientbuilders.civilization.SettlementCaravanPlanner.MAX_UNITS_PER_ROUTE,
                        "each caravan route must respect its cargo limit");
                int available = simulated.get(transfer.sourceId());
                require(available >= transfer.amount(), "a caravan cannot dispatch unavailable reserves");
                simulated.put(transfer.sourceId(), available - transfer.amount());
                simulated.put(transfer.destinationId(), simulated.get(transfer.destinationId()) + transfer.amount());
            }
            require(before == simulated.values().stream().mapToInt(Integer::intValue).sum(),
                    "applying all planned transfers must conserve the resource total");
            require(simulated.values().stream().allMatch(stock -> stock >= 0),
                    "caravan execution must never create negative reserves");
        }
        var committedInboundSites = java.util.List.of(
                new com.ancientbuilders.civilization.SettlementCaravanPlanner.StockSite(
                        "a", 10, java.util.Map.of("food", 50)),
                new com.ancientbuilders.civilization.SettlementCaravanPlanner.StockSite(
                        "b", 10, java.util.Map.of("food", 34), java.util.Map.of("food", 16)));
        require(com.ancientbuilders.civilization.SettlementCaravanPlanner.plan(
                        committedInboundSites, java.util.List.of("food")).isEmpty(),
                "committed in-transit cargo must count toward destination stock and prevent duplicate dispatches");
        var physicalDispatchSites = java.util.List.of(
                new com.ancientbuilders.civilization.SettlementCaravanPlanner.StockSite(
                        "a", 10, java.util.Map.of("food", 80)),
                new com.ancientbuilders.civilization.SettlementCaravanPlanner.StockSite(
                        "b", 10, java.util.Map.of("food", 0), java.util.Map.of("food", 40)));
        var physicalDispatches = com.ancientbuilders.civilization.SettlementCaravanPlanner.plan(
                physicalDispatchSites, java.util.List.of("food"));
        require(physicalDispatches.stream().allMatch(transfer -> transfer.amount() <= 80),
                "committed inbound balances must never be dispatched as if they were physical stock");
        var inboundOnlySite = java.util.List.of(
                new com.ancientbuilders.civilization.SettlementCaravanPlanner.StockSite(
                        "a", 10, java.util.Map.of("food", 5), java.util.Map.of("food", 95)),
                new com.ancientbuilders.civilization.SettlementCaravanPlanner.StockSite(
                        "b", 10, java.util.Map.of("food", 0)));
        var inboundOnlyPlan = com.ancientbuilders.civilization.SettlementCaravanPlanner.plan(
                inboundOnlySite, java.util.List.of("food"));
        java.util.Map<String, Integer> availablePhysical = new java.util.HashMap<>();
        inboundOnlySite.forEach(site -> availablePhysical.put(site.id(), site.stock("food")));
        for (var transfer : inboundOnlyPlan) {
            require(availablePhysical.get(transfer.sourceId()) >= transfer.amount(),
                    "a settlement may dispatch only physically available stock, never its committed inbound cargo");
            availablePhysical.put(transfer.sourceId(),
                    availablePhysical.get(transfer.sourceId()) - transfer.amount());
        }
        require(com.ancientbuilders.civilization.SettlementCaravanPlanner.plan(
                        java.util.List.of(caravanSites.getFirst()), java.util.List.of("food")).isEmpty(),
                "a lone settlement must never create a caravan route");
        require(com.ancientbuilders.civilization.SettlementCaravanPlanner.travelDays(0) == 1
                        && com.ancientbuilders.civilization.SettlementCaravanPlanner.travelDays(512) == 1
                        && com.ancientbuilders.civilization.SettlementCaravanPlanner.travelDays(513) == 2
                        && com.ancientbuilders.civilization.SettlementCaravanPlanner.travelDays(50_000) == 7,
                "caravan travel time must be deterministic and bounded from one to seven in-game days");
        require(com.ancientbuilders.civilization.SettlementCaravanPlanner.plan(
                        java.util.List.of(caravanSites.get(0)), java.util.List.of("food")).isEmpty(),
                "a lone settlement cannot create a caravan route");
        require(com.ancientbuilders.civilization.SettlementCaravanPlanner.plan(
                        caravanSites, java.util.List.of("food")).equals(
                        com.ancientbuilders.civilization.SettlementCaravanPlanner.plan(
                                caravanSites, java.util.List.of("food"))),
                "caravan route planning must be deterministic");

        require(generated.equals(BuilderPersonality.generatedFor(alpha)), "personality must be stable for a UUID");
        require(!generated.equals(BuilderPersonality.generatedFor(beta)), "different UUIDs should normally differ");
        java.util.Set<Integer> visualRoles = new java.util.HashSet<>();
        for (BuilderOccupation occupation : BuilderOccupation.values()) {
            visualRoles.add(occupation.visualIndex());
        }
        require(BuilderOccupation.values().length == 16 && visualRoles.size() == 16,
                "sixteen generated occupations must map one-to-one to the sixteen resident silhouettes");
        for (int seed = 0; seed < 500; seed++) {
            UUID id = new UUID(seed * 17L + 1L, seed * 31L + 7L);
            BuilderOccupation occupation = BuilderOccupation.generatedFor(id, BuilderPersonality.generatedFor(id));
            require(occupation.visualIndex() >= 0 && occupation.visualIndex() < 16,
                    "generated resident profession must resolve to a valid visual layer");
        }
        require(generated.sociability() >= 0 && generated.sociability() <= 100, "personality trait bounds");
        BuilderPersonality bounded = new BuilderPersonality(-1, 101, 50, 50, 50);
        require(bounded.sociability() == 0 && bounded.curiosity() == 100, "personality trait clamps");

        BuilderPersonality social = new BuilderPersonality(90, 20, 60, 20, 50);
        BuilderPersonality cautious = new BuilderPersonality(20, 20, 60, 90, 50);
        require(BuilderRoutine.determine(alpha, social, 7_000, false, false, 1.0F)
                == BuilderActivity.SOCIALIZE, "social time should use sociability trait");
        require(BuilderRoutine.determine(alpha, social, 18_000, false, false, 1.0F)
                == BuilderActivity.REST, "night routine should rest");
        require(BuilderRoutine.determine(alpha, cautious, 7_000, true, false, 1.0F)
                == BuilderActivity.SEEK_SHELTER, "cautious Builders should seek shelter in rain");
        require(BuilderRoutine.determine(alpha, social, 7_000, false, true, 1.0F)
                == BuilderActivity.SEEK_SHELTER, "thunder should trigger shelter behaviour");
        require(BuilderRoutine.determine(alpha, social, 7_000, false, true, 0.2F)
                == BuilderActivity.REST, "injury recovery should take precedence");
        BuilderPersonality worker = new BuilderPersonality(20, 10, 80, 20, 50);
        require(BuilderRoutine.determine(alpha, worker, 2_000, false, false, 1.0F)
                == BuilderActivity.WORK, "low-curiosity morning activity should be work");
        require(BuilderRoutine.determine(alpha, worker, 10_000, false, false, 1.0F)
                == BuilderActivity.TRAVEL, "low-curiosity late-day activity should be travel");

        BuilderPersonality explorer = new BuilderPersonality(40, 100, 60, 20, 50);
        boolean explorationOccurs = false;
        for (long day = 0; day < 12; day++) {
            if (BuilderRoutine.determine(alpha, explorer, day * 24_000L + 2_000,
                    false, false, 1.0F) == BuilderActivity.EXPLORE) {
                explorationOccurs = true;
                break;
            }
        }
        require(explorationOccurs, "high-curiosity individuals should periodically explore");
        require(BuilderRoutine.determine(alpha, social, 2_000, false, false, 1.0F)
                == BuilderRoutine.determine(alpha, social, 2_000, false, false, 1.0F),
                "routine decisions should be deterministic");

        BuilderNeeds initialNeeds = BuilderNeeds.rested();
        require(initialNeeds.nourishment() == 100 && initialNeeds.energy() == 100,
                "new residents should start nourished and rested");
        BuilderNeeds homeRest = new BuilderNeeds(50, 20, 40).after(BuilderActivity.REST, true);
        require(homeRest.nourishment() == 52 && homeRest.energy() == 25,
                "sheltered rest should replenish nourishment and energy");
        BuilderNeeds work = new BuilderNeeds(50, 50, 50).after(BuilderActivity.WORK, false);
        require(work.nourishment() == 49 && work.energy() == 48,
                "work should consume nourishment and energy");
        require(new BuilderNeeds(0, 0, 150).morale() == 100,
                "needs values should be clamped");
        require(new BuilderNeeds(80, 10, 80).influence(BuilderActivity.WORK) == BuilderActivity.REST,
                "low energy should override the scheduled activity");

        require(BuilderIdentity.generatedName(alpha).equals(BuilderIdentity.generatedName(alpha)),
                "generated names should be stable for a UUID");
        require(!BuilderIdentity.generatedName(alpha).equals(BuilderIdentity.generatedName(beta)),
                "test UUIDs should normally get different names");
        require(RuneSequence.expectedRune(0, 0) == 0
                        && RuneSequence.expectedRune(0, 1) == 1
                        && RuneSequence.expectedRune(0, 2) == 2,
                "first rune phase should move west to east");
        require(RuneSequence.expectedRune(1, 0) == 2
                        && RuneSequence.expectedRune(1, 1) == 1
                        && RuneSequence.expectedRune(1, 2) == 0,
                "second rune phase should reverse east to west");

        require(BossCombatProfile.count() == 6, "six boss combat profiles should be available");
        java.util.Set<Double> healthProfiles = new java.util.HashSet<>();
        java.util.Set<Double> speedProfiles = new java.util.HashSet<>();
        for (int i = 0; i < BossCombatProfile.count(); i++) {
            BossCombatProfile profile = BossCombatProfile.forVariant(i);
            healthProfiles.add(profile.maxHealth());
            speedProfiles.add(profile.movementSpeed());
            require(profile.maxHealth() >= 80 && profile.maxHealth() <= 400, "boss health bounds");
            require(profile.specialCooldownTicks() >= 60, "boss cooldown bounds");
        }
        require(healthProfiles.size() >= 4 && speedProfiles.size() >= 4,
                "boss encounters need mechanically distinct profiles");
        require(QuestCatalog.all().size() >= 72, "starter quest catalog should include extended objectives");
        require(QuestCatalog.find("camp_steward").isPresent(), "camp stewardship quest should exist");
        require(QuestCatalog.find("quiet_witness").isPresent(), "observation quest should exist");
        require(QuestCatalog.find("private_language").orElseThrow().objectives().size() == 3,
                "private-language quest should have a multi-stage learning chain");
        require(QuestCatalog.find("message_bearer").isPresent(), "message delivery quest should exist");
        require(QuestCatalog.find("peaceful_resolution").orElseThrow().objectives().get(0).type()
                        == com.ancientbuilders.quest.QuestEventType.BOSS_RESOLVED,
                "peaceful boss outcome must have a distinct progression event");
        require(QuestCatalog.find("the_civic_engineer").orElseThrow().objectives().get(1).type()
                        == com.ancientbuilders.quest.QuestEventType.SETTLEMENT_SURVEYED,
                "physical settlement surveys should unlock a meaningful civic engineering quest step");
        require(QuestCatalog.find("the_three_realm_storehouses").orElseThrow().objectives().size() == 4,
                "the physical infrastructure quest should span all three realms");
        require(QuestCatalog.find("the_shared_storehouse").orElseThrow().objectives().get(1)
                        .accepts(com.ancientbuilders.quest.QuestEventType.STOCKPILE_USED, "deposit")
                        && QuestCatalog.find("the_shared_storehouse").orElseThrow().objectives().get(2)
                        .accepts(com.ancientbuilders.quest.QuestEventType.STOCKPILE_USED, "withdraw"),
                "physical storehouse quests must require a real deposit followed by a real withdrawal");
        var growersHarvest = QuestCatalog.find("the_growers_harvest").orElseThrow();
        require(growersHarvest.objectives().size() == 4
                        && growersHarvest.objectives().get(0).type() == com.ancientbuilders.quest.QuestEventType.SETTLEMENT_SURVEYED
                        && growersHarvest.objectives().subList(1, 4).stream().allMatch(objective ->
                        objective.type() == com.ancientbuilders.quest.QuestEventType.CROP_HARVESTED
                                && objective.target().equals("wheat")),
                "the Growers' Harvest quest must require a survey followed by three witnessed wheat harvests");
        require(growersHarvest.objectives().get(1).accepts(
                        com.ancientbuilders.quest.QuestEventType.CROP_HARVESTED, "wheat"),
                "real wheat harvest events must advance the Growers' Harvest quest");
        require(QuestCatalog.find("the_civic_engineer").orElseThrow().objectives().get(1)
                        .accepts(com.ancientbuilders.quest.QuestEventType.SETTLEMENT_SURVEYED, "minecraft:overworld"),
                "a nearby physical survey event should advance the civic engineering chain");
        require(QuestCatalog.find("realm_archivist").orElseThrow().objectives().size() == 4,
                "three-realm exploration should be a staged quest chain");
        require(QuestCatalog.find("the_resident_workshop").orElseThrow().objectives().get(0)
                        .accepts(QuestEventType.ITEM_PRODUCED, "bread")
                        && QuestCatalog.find("the_registered_storehouse").orElseThrow().objectives().get(0)
                        .accepts(QuestEventType.STOCKPILE_REGISTERED, "barrel"),
                "physical production and explicit stockpile registration must feed authored quests");
        require(QuestCatalog.find("builders_chronicler").isPresent(), "social quest should exist");
        require(QuestCatalog.find("guardian_breaker").orElseThrow().objectives().size() == 3,
                "boss preparation quest should use a multi-stage chain");
        require(QuestCatalog.find("living_restorer").isPresent(),
                "claimed-site restoration quest should exist");
        require(QuestCatalog.find("world_chronicle").orElseThrow().objectives().get(0).type()
                        == com.ancientbuilders.quest.QuestEventType.WORLD_EVENT,
                "rare world events should advance an explicit quest milestone");
        require(QuestCatalog.find("civilization_scholar").orElseThrow().objectives().size() == 4,
                "civilization research should span both other realms and a rare event");

        require(com.ancientbuilders.society.SocietyRules.shouldFormCamp(3),
                "three or more Builders should be able to form a camp");
        require(!com.ancientbuilders.society.SocietyRules.shouldFormCamp(2),
                "two Builders should not auto-form a settlement");
        require(com.ancientbuilders.society.SocietyRules.trailUnlocked(55)
                        && com.ancientbuilders.society.SocietyRules.trailUnlocked(-55),
                "both strong positive and negative relationships should reveal trails");
        require(!com.ancientbuilders.society.SocietyRules.trailUnlocked(54),
                "ordinary relationships should keep trails hidden");
        require(com.ancientbuilders.society.SocietyRules.canDecodePrivateLanguage(5)
                        && !com.ancientbuilders.society.SocietyRules.canDecodePrivateLanguage(4),
                "private language should require the configured learning threshold");
        require(com.ancientbuilders.society.SocietyRules.rescueChance(45, 10) > 0.0D
                        && com.ancientbuilders.society.SocietyRules.rescueChance(44, 100) == 0.0D,
                "near-death rescue should require trust and positive affinity");
        require(com.ancientbuilders.society.SocietyRules.relationshipCanResolveBoss(55, 35)
                        && !com.ancientbuilders.society.SocietyRules.relationshipCanResolveBoss(54, 100),
                "boss negotiation should require a meaningful Builder relationship");
        require(com.ancientbuilders.society.SocietyRules.mentorPairEligible(60, 15)
                        && !com.ancientbuilders.society.SocietyRules.mentorPairEligible(50, 25),
                "mentorship should require a meaningful age gap");
        require(com.ancientbuilders.society.SocietyRules.campAbandoned(120_002, 1),
                "inactive camps should eventually be abandoned");
        require(com.ancientbuilders.society.SocietyRules.isQuestionableIdea(
                        "Why not take it apart and see what falls out?"),
                "neutral Entity 303 suggestions should be detectable");
        require(!com.ancientbuilders.society.SocietyRules.isQuestionableIdea(
                        "Check the evidence before trusting a rumor."),
                "ordinary cautious advice should not create an idea prompt");

        require(WorkOrderLegacyPolicy.forOccupation("scholar").knowledge() == 1
                        && WorkOrderLegacyPolicy.forOccupation("envoy").harmony() == 1
                        && WorkOrderLegacyPolicy.forOccupation("caretaker").care() == 1
                        && WorkOrderLegacyPolicy.forOccupation("sentinel").resolve() == 1
                        && WorkOrderLegacyPolicy.forOccupation("scout").exploration() == 1,
                "witnessed profession work must contribute to the corresponding campaign legacy path");
        require(WorkOrderLegacyPolicy.forOccupation("unknown").isEmpty(),
                "unknown work-order roles must not create campaign legacy scores");
        var caravanWitness = QuestCatalog.find("the_caravan_witness").orElseThrow();
        require(caravanWitness.objectives().size() == 1
                        && caravanWitness.objectives().get(0).accepts(QuestEventType.CARAVAN_WITNESSED, "food"),
                "visible same-dimension caravan observation must advance its dedicated quest");
        var workHands = QuestCatalog.find("the_working_hands").orElseThrow();
        require(workHands.objectives().size() == 5
                        && workHands.objectives().get(1).accepts(QuestEventType.WORK_ORDER_COMPLETED, "craftsperson")
                        && workHands.objectives().get(4).accepts(QuestEventType.WORK_ORDER_COMPLETED, "weaver"),
                "the Work of Many Hands quest must require distinct witnessed physical occupation work orders");
        require(QuestCatalog.find("indra_the_first_audience").orElseThrow().objectives().get(0)
                        .accepts(QuestEventType.BUILDER_CONTACT, "indra")
                        && QuestCatalog.find("indra_the_first_audience").orElseThrow().objectives().get(1)
                        .accepts(QuestEventType.OBSERVATION, "airavata")
                        && QuestCatalog.find("indra_the_three_realm_trial").isPresent()
                        && QuestCatalog.find("indra_the_final_measure").isPresent(),
                "Indra's multi-stage questline must begin with an actual meeting and Airavata observation");

        System.out.println("PASS: core records, Builder AI/simulation, quests/bosses, living society, rescue, trails and mentorship");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
