package com.ancientbuilders.command;

import com.ancientbuilders.AncientBuilders;
import com.ancientbuilders.archive.AdventureArchiveService;
import com.ancientbuilders.ai.AiDialogueService;
import com.ancientbuilders.ai.AiProviderType;
import com.ancientbuilders.config.AncientBuildersConfig;
import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.dialogue.BuilderDialogueService;
import com.ancientbuilders.entity.BuilderEntity;
import com.ancientbuilders.entity.SpecialBuilderEncounterService;
import com.ancientbuilders.simulation.SpecialBuilderCharacter;
import com.ancientbuilders.simulation.BuilderAlignment;
import com.ancientbuilders.data.SpecialBuilderWorldData;
import com.ancientbuilders.boss.AncientSentinelEntity;
import com.ancientbuilders.boss.ModBossEntities;
import com.ancientbuilders.entity.ModEntityTypes;
import com.ancientbuilders.data.model.AdventureJournalEntry;
import com.ancientbuilders.data.model.DiscoveryRecord;
import com.ancientbuilders.quest.QuestService;
import com.ancientbuilders.quest.QuestEventType;
import com.ancientbuilders.quest.DiscoveryService;
import com.ancientbuilders.progression.AbilityService;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = AncientBuilders.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class BuilderCommands {
    private BuilderCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ancientbuilders")
                .then(Commands.literal("status").executes(context -> {
                    MinecraftServer server = context.getSource().getServer();
                    BuilderWorldData data = BuilderWorldData.get(server);
                    String provider = AiProviderType.fromConfig(AncientBuildersConfig.AI_PROVIDER.get()).name();
                    context.getSource().sendSuccess(() -> Component.literal(
                            "Ancient Builders development build v0.36.0 | AI: "
                                    + (AncientBuildersConfig.AI_ENABLED.get() ? "enabled" : "offline mode")
                                    + " | provider: " + provider
                                    + " | Builders: " + data.livingBuilderCount() + "/" + data.builderCount()
                                    + " | relationships: " + data.relationshipCount()
                                    + " | discoveries: " + data.discoveryCount()
                                    + " | journal entries: " + data.journalEntryCount()
                                    + " | pending death snapshots: " + data.pendingDeathSnapshots()
                    ), false);
                    return 1;
                }))
                .then(Commands.literal("legacy").executes(context ->
                        com.ancientbuilders.civilization.CivilizationExpansionService.showLegacy(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("relationships").executes(context ->
                        com.ancientbuilders.civilization.CivilizationExpansionService.showRelationships(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("family").executes(context ->
                        com.ancientbuilders.family.BuilderFamilyService.showNearbyFamily(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("campaign").executes(context ->
                        com.ancientbuilders.story.MainCampaignService.show(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("story").executes(context ->
                        com.ancientbuilders.story.CampaignNarrativeService.show(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("war")
                        .executes(context -> com.ancientbuilders.story.FinalWarService.showStatus(
                                context.getSource().getPlayerOrException()))
                        .then(Commands.literal("choose")
                                .then(Commands.argument("side", StringArgumentType.word())
                                        .executes(context -> com.ancientbuilders.story.FinalWarService.choose(
                                                context.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(context, "side")))))
                        .then(Commands.literal("influence")
                                .then(Commands.argument("faction", StringArgumentType.word())
                                        .executes(context -> com.ancientbuilders.story.FinalWarService.influence(
                                                context.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(context, "faction")))))
                        .then(Commands.literal("inspect")
                                .then(Commands.argument("faction", StringArgumentType.word())
                                        .executes(context -> com.ancientbuilders.story.FinalWarService.inspectFaction(
                                                context.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(context, "faction"))))))
                .then(Commands.literal("choice")
                        .then(Commands.argument("chapter", IntegerArgumentType.integer(1, 72))
                                .then(Commands.argument("option", StringArgumentType.word())
                                        .executes(context -> com.ancientbuilders.story.CampaignNarrativeService.choose(
                                                context.getSource().getPlayerOrException(),
                                                IntegerArgumentType.getInteger(context, "chapter") - 1,
                                                StringArgumentType.getString(context, "option"))))))
                .then(Commands.literal("sidequests").executes(context ->
                        com.ancientbuilders.story.SideStoryService.list(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("sidechoice")
                        .then(Commands.argument("story", StringArgumentType.word())
                                .then(Commands.argument("option", StringArgumentType.word())
                                        .executes(context -> com.ancientbuilders.story.SideStoryService.choose(
                                                context.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(context, "story"),
                                                StringArgumentType.getString(context, "option"))))))
                .then(Commands.literal("history").executes(context ->
                        com.ancientbuilders.dialogue.DialogueHistoryService.show(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("research").executes(context ->
                        com.ancientbuilders.civilization.CivilizationExpansionService.showResearch(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("civilizations").executes(context ->
                        com.ancientbuilders.civilization.CivilizationExpansionService.showCivilizations(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("settlements").executes(context ->
                        com.ancientbuilders.civilization.CivilizationSettlementService.show(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("autonomy").executes(context ->
                        com.ancientbuilders.civilization.OffscreenAutonomyService.showStatus(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("caravans").executes(context ->
                        com.ancientbuilders.civilization.CivilizationSettlementLogisticsService.showStatus(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("claim").executes(context ->
                        com.ancientbuilders.civilization.CivilizationExpansionService.claimNearestSite(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("restore").executes(context ->
                        com.ancientbuilders.civilization.CivilizationExpansionService.restoreNearestClaim(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("worldevents").executes(context ->
                        com.ancientbuilders.civilization.CivilizationWorldEventService.showCurrentEvent(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("supply")
                        .executes(context -> com.ancientbuilders.civilization.CivilizationSupplyChainService.showStatus(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("infrastructure")
                        .executes(context -> com.ancientbuilders.civilization.CivilizationInfrastructureService.showStatus(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("stockpile")
                        .then(Commands.literal("status").executes(context ->
                                com.ancientbuilders.civilization.SettlementStockpileAuditService.showStatus(
                                        context.getSource().getPlayerOrException())))
                        .then(Commands.literal("journal").executes(context ->
                                com.ancientbuilders.civilization.SettlementStockpileService.showJournalStatus(
                                        context.getSource().getPlayerOrException())))
                        .then(Commands.literal("destinations").executes(context ->
                                com.ancientbuilders.civilization.PhysicalCargoCaravanService.showDestinations(
                                        context.getSource().getPlayerOrException())))
                        .then(Commands.literal("cargo").executes(context ->
                                com.ancientbuilders.civilization.PhysicalCargoCaravanService.showStatus(
                                        context.getSource().getPlayerOrException())))
                        .then(Commands.literal("dispatch")
                                .then(Commands.argument("destination_index", IntegerArgumentType.integer(1, 256))
                                        .then(Commands.argument("item_id", StringArgumentType.string())
                                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64))
                                                        .executes(context -> com.ancientbuilders.civilization.PhysicalCargoCaravanService.dispatch(
                                                                context.getSource().getPlayerOrException(),
                                                                IntegerArgumentType.getInteger(context, "destination_index"),
                                                                StringArgumentType.getString(context, "item_id"),
                                                                IntegerArgumentType.getInteger(context, "amount")))))))
                        .then(Commands.literal("acknowledge")
                                .then(Commands.argument("journal_id", StringArgumentType.word())
                                        .executes(context -> com.ancientbuilders.civilization.SettlementStockpileService.acknowledgeJournal(
                                                context.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(context, "journal_id")))))
                        .then(Commands.literal("register")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(context -> com.ancientbuilders.civilization.SettlementStockpileRegistry.register(
                                                context.getSource().getPlayerOrException(),
                                                BlockPosArgument.getLoadedBlockPos(context, "pos")))))
                        .then(Commands.literal("unregister")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(context -> com.ancientbuilders.civilization.SettlementStockpileRegistry.unregister(
                                                context.getSource().getPlayerOrException(),
                                                BlockPosArgument.getLoadedBlockPos(context, "pos")))))
                        .then(Commands.literal("deposit")
                                .then(Commands.argument("resource", StringArgumentType.word())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64))
                                                .executes(context -> com.ancientbuilders.civilization.SettlementStockpileService.deposit(
                                                        context.getSource().getPlayerOrException(),
                                                        StringArgumentType.getString(context, "resource"),
                                                        IntegerArgumentType.getInteger(context, "amount"))))))
                        .then(Commands.literal("withdraw")
                                .then(Commands.argument("resource", StringArgumentType.word())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64))
                                                .executes(context -> com.ancientbuilders.civilization.SettlementStockpileService.withdraw(
                                                        context.getSource().getPlayerOrException(),
                                                        StringArgumentType.getString(context, "resource"),
                                                        IntegerArgumentType.getInteger(context, "amount")))))))
                .then(Commands.literal("donate")
                        .then(Commands.argument("resource", StringArgumentType.word())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64))
                                        .executes(context -> com.ancientbuilders.civilization.CivilizationSupplyChainService.donate(
                                                context.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(context, "resource"),
                                                IntegerArgumentType.getInteger(context, "amount"))))))
                .then(Commands.literal("migration")
                        .executes(context -> com.ancientbuilders.family.OffscreenMigrationService.showStatus(
                                context.getSource().getPlayerOrException())))
                .then(Commands.literal("trade")
                        .executes(context -> com.ancientbuilders.civilization.CivilizationTradeService.showMarket(
                                context.getSource().getPlayerOrException()))
                        .then(Commands.literal("buy")
                                .then(Commands.argument("item", StringArgumentType.word())
                                        .executes(context -> com.ancientbuilders.civilization.CivilizationTradeService.buy(
                                                context.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(context, "item"), 1))
                                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 16))
                                                .executes(context -> com.ancientbuilders.civilization.CivilizationTradeService.buy(
                                                        context.getSource().getPlayerOrException(),
                                                        StringArgumentType.getString(context, "item"),
                                                        IntegerArgumentType.getInteger(context, "count"))))))
                        .then(Commands.literal("sell")
                                .then(Commands.argument("item", StringArgumentType.word())
                                        .executes(context -> com.ancientbuilders.civilization.CivilizationTradeService.sell(
                                                context.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(context, "item"), 1))
                                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 16))
                                                .executes(context -> com.ancientbuilders.civilization.CivilizationTradeService.sell(
                                                        context.getSource().getPlayerOrException(),
                                                        StringArgumentType.getString(context, "item"),
                                                        IntegerArgumentType.getInteger(context, "count")))))))
                .then(Commands.literal("quest")
                        .then(Commands.literal("list").executes(context ->
                                QuestService.list(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("start")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .executes(context -> QuestService.start(
                                                context.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(context, "id"))))))
                .then(Commands.literal("discover")
                        .then(Commands.argument("key", StringArgumentType.word())
                                .executes(context -> recordDiscovery(
                                        context.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(context, "key")))))
                .then(Commands.literal("ability")
                        .then(Commands.literal("list").executes(context ->
                                AbilityService.list(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("unlock")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .executes(context -> AbilityService.unlock(
                                                context.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(context, "id")))))
                        .then(Commands.literal("cast")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .executes(context -> AbilityService.cast(
                                                context.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(context, "id"))))))
                .then(Commands.literal("talk")
                        .then(Commands.argument("message", StringArgumentType.greedyString())
                                .executes(context -> BuilderDialogueService.talkToNearest(
                                        context.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(context, "message")))))
                .then(Commands.literal("voice")
                        .then(Commands.literal("test").executes(context -> testVoice(
                                context.getSource().getPlayerOrException()))))
                .then(Commands.literal("archive")
                        .then(Commands.literal("export").executes(context -> AdventureArchiveService.export(
                                context.getSource().getPlayerOrException())))
                        .then(Commands.literal("import")
                                .then(Commands.argument("filename", StringArgumentType.word())
                                        .executes(context -> AdventureArchiveService.importArchive(
                                                context.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(context, "filename")))))
                        .then(Commands.literal("list").executes(context -> AdventureArchiveService.list(
                                context.getSource().getPlayerOrException()))))
                .then(Commands.literal("spawn_test_builder")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> spawnTestBuilder(context.getSource().getPlayerOrException())))
                .then(Commands.literal("spawn_boss")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("variant", IntegerArgumentType.integer(1, 6))
                                .executes(context -> spawnBoss(context.getSource().getPlayerOrException(),
                                        IntegerArgumentType.getInteger(context, "variant")))))
                .then(Commands.literal("spawn_special")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("character", StringArgumentType.word())
                                .executes(context -> spawnSpecial(context.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(context, "character")))))
                .then(Commands.literal("special_status")
                        .executes(context -> specialStatus(context.getSource().getPlayerOrException())))
                .then(Commands.literal("observe")
                        .executes(context -> {
                            com.ancientbuilders.society.LivingSocietyService.startObservation(
                                    context.getSource().getPlayerOrException());
                            return 1;
                        }))
                .then(Commands.literal("journal")
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            BuilderEntity builder = com.ancientbuilders.society.LivingSocietyService.nearestBuilder(player, 24.0D);
                            if (builder == null) {
                                player.sendSystemMessage(Component.literal("No Builder is close enough to read from."));
                                return 0;
                            }
                            com.ancientbuilders.society.LivingSocietyService.readJournal(player, builder);
                            return 1;
                        }))
                .then(Commands.literal("camps")
                        .executes(context -> {
                            com.ancientbuilders.society.LivingSocietyService.listCamps(
                                    context.getSource().getPlayerOrException());
                            return 1;
                        }))
                .then(Commands.literal("missing")
                        .executes(context -> {
                            com.ancientbuilders.society.LivingSocietyService.listMissing(
                                    context.getSource().getPlayerOrException());
                            return 1;
                        }))
                .then(Commands.literal("errands")
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            player.sendSystemMessage(Component.literal(
                                    com.ancientbuilders.society.LivingSocietyService.errandStatus(player)));
                            return 1;
                        }))
                .then(Commands.literal("language")
                        .executes(context -> {
                            com.ancientbuilders.society.LivingSocietyService.showLanguageProgress(
                                    context.getSource().getPlayerOrException());
                            return 1;
                        }))
                .then(Commands.literal("decode")
                        .executes(context -> {
                            com.ancientbuilders.society.LivingSocietyService.decodeNearbyMessage(
                                    context.getSource().getPlayerOrException());
                            return 1;
                        }))
                .then(Commands.literal("identify")
                        .executes(context -> {
                            com.ancientbuilders.society.LivingSocietyService.identifyNearest(
                                    context.getSource().getPlayerOrException());
                            return 1;
                        }))
                .then(Commands.literal("idea")
                        .then(Commands.literal("accept").executes(context ->
                                com.ancientbuilders.society.LivingSocietyService.chooseNeutralIdea(
                                        context.getSource().getPlayerOrException(), true)))
                        .then(Commands.literal("ignore").executes(context ->
                                com.ancientbuilders.society.LivingSocietyService.chooseNeutralIdea(
                                        context.getSource().getPlayerOrException(), false))))
                .then(Commands.literal("meeting")
                        .then(Commands.literal("join").executes(context -> {
                            com.ancientbuilders.society.LivingSocietyService.recordMeetingChoice(
                                    context.getSource().getPlayerOrException(), true);
                            return 1;
                        }))
                        .then(Commands.literal("spy").executes(context -> {
                            com.ancientbuilders.society.LivingSocietyService.recordMeetingChoice(
                                    context.getSource().getPlayerOrException(), false);
                            return 1;
                        })))
                .then(Commands.literal("ai-test")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("message", StringArgumentType.greedyString())
                                .executes(context -> runAiTest(context.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(context, "message"))))));
    }


    private static int testVoice(ServerPlayer player) {
        if (!AncientBuildersConfig.TTS_ENABLED.get()) {
            player.sendSystemMessage(Component.literal("Text-to-speech is disabled. Enable it under the mod's voice settings."));
            return 0;
        }
        com.ancientbuilders.ai.TtsPlaybackService.speak("Ancient Builder voice test.");
        player.sendSystemMessage(Component.literal("Voice test queued using your operating-system speech engine."));
        return 1;
    }

    private static int recordDiscovery(ServerPlayer player, String key) {
        return DiscoveryService.record(player, key, player.blockPosition()) ? 1 : 0;
    }

    private static int spawnTestBuilder(ServerPlayer player) {
        EntityType<BuilderEntity> entityType = ModEntityTypes.ANCIENT_BUILDER.get();
        BuilderEntity builder = entityType.create(player.serverLevel());
        if (builder == null) {
            player.sendSystemMessage(Component.literal("Could not create the test Builder entity."));
            return 0;
        }

        builder.moveTo(player.getX() + 1.5D, player.getY(), player.getZ() + 1.5D,
                player.getYRot(), 0.0F);
        builder.setProfileLabel("Ancient Builder");
        builder.setCustomNameVisible(true);
        builder.setPersistenceRequired();
        if (!player.serverLevel().addFreshEntity(builder)) {
            player.sendSystemMessage(Component.literal("The test Builder could not be added to this world."));
            return 0;
        }
        player.sendSystemMessage(Component.literal(
                "Test Builder spawned. Its profile is saved with this world."));
        return 1;
    }

    private static int spawnSpecial(ServerPlayer player, String rawCharacter) {
        SpecialBuilderCharacter character = SpecialBuilderCharacter.fromKey(rawCharacter)
                .orElseGet(() -> SpecialBuilderCharacter.fromDisplayName(rawCharacter).orElse(null));
        if (character == null) {
            player.sendSystemMessage(Component.literal("Use a registered key such as indra, dreadlord, jesse, gabriel, or herobrine."));
            return 0;
        }
        SpecialBuilderWorldData data = SpecialBuilderWorldData.get(player.getServer());
        BuilderAlignment alignment = data.alignmentFor(player.getUUID(), character);
        if (!SpecialBuilderEncounterService.spawnNearPlayer(player, character, alignment)) {
            player.sendSystemMessage(Component.literal("Could not find a safe place for that figure nearby."));
            return 0;
        }
        data.markEncountered(player.getUUID(), character);
        player.sendSystemMessage(Component.literal(character.displayName() + " spawned with disposition " + alignment + "."));
        return 1;
    }

    private static int specialStatus(ServerPlayer player) {
        SpecialBuilderWorldData data = SpecialBuilderWorldData.get(player.getServer());
        player.sendSystemMessage(Component.literal("--- Named Builder Encounters ---"));
        player.sendSystemMessage(Component.literal("Your world-choice record: " + data.conductScore(player.getUUID())));
        for (SpecialBuilderCharacter character : SpecialBuilderCharacter.values()) {
            String state = data.hasEncountered(player.getUUID(), character) ? "encountered"
                    : character == SpecialBuilderCharacter.PRE_HEROBRINE && !data.preHerobrineEligible(player.getUUID())
                    ? "not yet eligible" : "not encountered";
            player.sendSystemMessage(Component.literal(character.displayName() + ": " + state));
        }
        return 1;
    }

    private static int spawnBoss(ServerPlayer player, int variant) {
        AncientSentinelEntity boss = ModBossEntities.ALL.get(variant - 1).get().create(player.serverLevel());
        if (boss == null) {
            player.sendSystemMessage(Component.literal("Could not create the encounter prototype."));
            return 0;
        }
        boss.setVariant(variant - 1);
        boss.moveTo(player.getX() + 4.0D, player.getY(), player.getZ() + 4.0D,
                player.getYRot(), 0.0F);
        boss.setPersistenceRequired();
        if (!player.serverLevel().addFreshEntity(boss)) return 0;
        player.sendSystemMessage(Component.literal("Encounter prototype spawned (mechanic set " + variant + ")."));
        return 1;
    }

    private static int runAiTest(ServerPlayer player, String message) {
        MinecraftServer server = player.getServer();
        player.sendSystemMessage(Component.literal("[Ancient Builders / AI test] Thinking..."));
        AiDialogueService.reply(message).whenComplete((reply, error) -> server.execute(() -> {
            if (player.isRemoved()) return;
            if (error != null) {
                player.sendSystemMessage(Component.literal("[AI test unavailable] "
                        + safeErrorMessage(error)));
            } else {
                player.sendSystemMessage(Component.literal("[AI test] " + reply));
            }
        }));
        return 1;
    }

    private static String safeErrorMessage(Throwable error) {
        Throwable current = error;
        while (current.getCause() != null) current = current.getCause();
        String message = current.getMessage();
        if (message == null || message.isBlank()) return "No response was received.";
        // Do not echo request URLs, which may contain a provider API key.
        return message.replaceAll("https?://\\S+", "[provider URL hidden]");
    }
}
