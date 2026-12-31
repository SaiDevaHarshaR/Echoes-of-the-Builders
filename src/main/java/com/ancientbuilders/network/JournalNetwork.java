package com.ancientbuilders.network;

import com.ancientbuilders.AncientBuilders;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Bounded request/response channel for the read-only RPG journal UI. */
@EventBusSubscriber(modid = AncientBuilders.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class JournalNetwork {
    private static final Map<UUID, Long> LAST_REQUEST_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_DECISION_TICK = new ConcurrentHashMap<>();
    private static final long REQUEST_COOLDOWN_TICKS = 5L;
    private static final long DECISION_COOLDOWN_TICKS = 5L;

    private JournalNetwork() {}

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(JournalPageRequestPayload.TYPE, JournalPageRequestPayload.STREAM_CODEC,
                JournalNetwork::handleRequest);
        registrar.playToServer(JournalDecisionRequestPayload.TYPE, JournalDecisionRequestPayload.STREAM_CODEC,
                JournalNetwork::handleDecision);
        // The actual client handler is registered in the physical-client-only mod-bus subscriber.
        registrar.playToClient(JournalPageResponsePayload.TYPE, JournalPageResponsePayload.STREAM_CODEC,
                (payload, context) -> { });
        registrar.playToClient(DialogueReplyPayload.TYPE, DialogueReplyPayload.STREAM_CODEC,
                (payload, context) -> { });
    }

    private static void handleRequest(JournalPageRequestPayload request,
                                      net.neoforged.neoforge.network.handling.IPayloadContext context) {
        // SavedData and player state are touched only on the logical server thread.
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || player.getServer() == null) return;
            long now = player.getServer().getTickCount();
            Long previous = LAST_REQUEST_TICK.get(player.getUUID());
            if (previous != null && now - previous < REQUEST_COOLDOWN_TICKS) {
                PacketDistributor.sendToPlayer(player, new JournalPageResponsePayload(request.page(),
                        "Journal request limited", "Please wait a moment, then press Refresh to load this page."));
                return;
            }
            LAST_REQUEST_TICK.put(player.getUUID(), now);
            if (LAST_REQUEST_TICK.size() > 2_048) {
                LAST_REQUEST_TICK.entrySet().removeIf(entry -> now - entry.getValue() > 12_000L);
                LAST_DECISION_TICK.entrySet().removeIf(entry -> now - entry.getValue() > 12_000L);
            }
            PacketDistributor.sendToPlayer(player, JournalSnapshotService.create(player, request.page()));
        });
    }

    private static void handleDecision(JournalDecisionRequestPayload request,
                                       net.neoforged.neoforge.network.handling.IPayloadContext context) {
        // Choice services validate unlock state and exact option IDs on the server.
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || player.getServer() == null) return;
            long now = player.getServer().getTickCount();
            Long previous = LAST_DECISION_TICK.get(player.getUUID());
            if (previous != null && now - previous < DECISION_COOLDOWN_TICKS) {
                PacketDistributor.sendToPlayer(player, JournalSnapshotService.create(player, request.page()));
                return;
            }
            LAST_DECISION_TICK.put(player.getUUID(), now);
            if (LAST_DECISION_TICK.size() > 2_048) {
                LAST_DECISION_TICK.entrySet().removeIf(entry -> now - entry.getValue() > 12_000L);
            }
            switch (request.kind()) {
                case "campaign" -> {
                    try {
                        int chapter = Integer.parseInt(request.id());
                        com.ancientbuilders.story.CampaignNarrativeService.choose(player, chapter, request.option());
                    } catch (NumberFormatException ignored) {
                        player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Invalid campaign decision."));
                    }
                }
                case "side_story" -> com.ancientbuilders.story.SideStoryService.choose(player, request.id(), request.option());
                case "quest_start" -> {
                    if ("start".equals(request.option()) && "quests".equals(request.page())) {
                        com.ancientbuilders.quest.QuestService.start(player, request.id());
                    } else {
                        player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Invalid quest journal action."));
                    }
                }
                case "supply_donate" -> {
                    if ("supply".equals(request.page())
                            && java.util.Set.of("food", "timber", "stone", "metal", "arcane").contains(request.id())
                            && "8".equals(request.option())) {
                        com.ancientbuilders.civilization.CivilizationSupplyChainService.donate(player, request.id(), 8);
                    } else {
                        player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Invalid supply donation action."));
                    }
                }
                case "market_trade" -> {
                    if ("market".equals(request.page()) && "buy".equals(request.option())) {
                        com.ancientbuilders.civilization.CivilizationTradeService.buy(player, request.id(), 1);
                    } else if ("market".equals(request.page()) && "sell".equals(request.option())) {
                        com.ancientbuilders.civilization.CivilizationTradeService.sell(player, request.id(), 1);
                    } else {
                        player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Invalid market action."));
                    }
                }
                default -> player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Unknown journal decision type."));
            }
            PacketDistributor.sendToPlayer(player, JournalSnapshotService.create(player, request.page()));
        });
    }

    public static void requestPage(String page) {
        PacketDistributor.sendToServer(new JournalPageRequestPayload(page));
    }

    public static void submitDecision(String kind, String id, String option, String page) {
        PacketDistributor.sendToServer(new JournalDecisionRequestPayload(kind, id, option, page));
    }

    public static void sendDialogueReply(ServerPlayer player, String builder, String reply) {
        PacketDistributor.sendToPlayer(player, new DialogueReplyPayload(builder, reply));
    }
}
