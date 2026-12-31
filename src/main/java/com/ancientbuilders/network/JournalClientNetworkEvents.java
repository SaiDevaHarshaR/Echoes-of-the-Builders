package com.ancientbuilders.network;

import com.ancientbuilders.AncientBuilders;
import com.ancientbuilders.client.BuilderJournalScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/** Clientbound handlers are isolated from dedicated-server class loading. */
@EventBusSubscriber(modid = AncientBuilders.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class JournalClientNetworkEvents {
    private JournalClientNetworkEvents() {}

    @SubscribeEvent
    public static void registerClientHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(JournalPageResponsePayload.TYPE, (payload, context) -> context.enqueueWork(() ->
                BuilderJournalScreen.receive(payload.page(), payload.title(), payload.body())));
        event.register(DialogueReplyPayload.TYPE, (payload, context) -> context.enqueueWork(() ->
                com.ancientbuilders.client.BuilderDialogueScreen.receiveReply(payload.builder(), payload.reply())));
    }
}
