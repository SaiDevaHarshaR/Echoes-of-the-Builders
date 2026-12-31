$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$outDir = Join-Path $env:TEMP ("ancientbuilders-model-test-" + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $outDir | Out-Null
try {
    $sources = @(
        'client\animation\AnimationKeyframeSampler.java',
        'data\model\RelationshipRecord.java',
        'data\model\BuilderMemoryRecord.java',
        'data\model\AdventureJournalEntry.java',
        'data\model\DiscoveryRecord.java',
        'simulation\BuilderActivity.java',
        'simulation\BuilderPersonality.java',
        'simulation\BuilderOccupation.java',
        'simulation\WorkOrderLegacyPolicy.java',
        'simulation\ResidentProductionPlanner.java',
        'simulation\BuilderRoutine.java',
        'simulation\BuilderNeeds.java',
        'simulation\BuilderSimulationBudget.java',
        'simulation\BuilderIdentity.java',
        'simulation\OffscreenDecisionPlanner.java',
        'civilization\SettlementCaravanPlanner.java',
        'civilization\CaravanRouteEventPlanner.java',
        'civilization\CaravanRouteGeometry.java',
        'civilization\CaravanTerrainRoutePlanner.java',
        'civilization\CaravanRoutePlanPolicy.java',
        'civilization\CaravanTerrainSafetyPolicy.java',
        'civilization\CaravanTerrainTraversalPolicy.java',
        'civilization\StockpileTransactionJournalPolicy.java',
        'civilization\PhysicalCargoManifestPlanner.java',
        'civilization\PhysicalCargoShipmentPolicy.java',
        'civilization\PhysicalCargoDestinationPolicy.java',
        'civilization\InventoryMutationJournalPolicy.java',
        'society\BoundedRecordCapacityPolicy.java',
        'civilization\StockpileSnapshotPlanner.java',
        'civilization\StockpileAuditClockPolicy.java',
        'civilization\SettlementCrisisPlanner.java',
        'civilization\SettlementInfrastructureMetrics.java',
        'civilization\SettlementInfrastructureLayout.java',
        'simulation\BuilderAlignment.java',
        'simulation\SpecialBuilderCharacter.java',
        'simulation\SpecialBuilderAlignmentResolver.java',
        'simulation\SpecialBuilderProfileCatalog.java',
        'story\FinalWarPolicy.java',
        'story\WarFactionCatalog.java',
        'ai\OfflineDialogue.java',
        'ai\ProviderCircuitBreaker.java',
        'ai\CustomEndpointPolicy.java',
        'dialogue\MemoryImportance.java',
        'dialogue\DialogueMemorySelector.java',
        'dialogue\MemoryRetentionPolicy.java',
        'dialogue\DialogueRequestGate.java',
        'family\HouseholdLifeEventPlanner.java',
        'entity\WorksiteReservationRegistry.java',
        'society\SocietyTuning.java',
        'society\BuilderRescuePolicy.java',
        'society\SocietyRules.java',
        'puzzle\RuneSequence.java',
        'boss\BossCombatProfile.java',
        'quest\QuestEventType.java',
        'quest\QuestObjective.java',
        'quest\QuestDefinition.java',
        'quest\QuestCatalog.java'
    ) | ForEach-Object { Join-Path $root (Join-Path 'src\main\java\com\ancientbuilders' $_) }
    $sources += Join-Path $PSScriptRoot 'ModelRecordSmokeTest.java'
    & javac -d $outDir $sources
    if ($LASTEXITCODE -ne 0) { throw 'javac failed.' }
    & java -cp $outDir ModelRecordSmokeTest
    if ($LASTEXITCODE -ne 0) { throw 'Model record smoke test failed.' }
}
finally {
    Remove-Item -LiteralPath $outDir -Recurse -Force -ErrorAction SilentlyContinue
}
