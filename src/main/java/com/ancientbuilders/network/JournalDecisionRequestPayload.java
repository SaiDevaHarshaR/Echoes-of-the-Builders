package com.ancientbuilders.network;

import com.ancientbuilders.AncientBuilders;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** A narrowly-scoped request to record one already-unlocked journal decision. */
public record JournalDecisionRequestPayload(String kind, String id, String option, String page)
        implements CustomPacketPayload {
    public static final Type<JournalDecisionRequestPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(AncientBuilders.MOD_ID, "journal_decision_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, JournalDecisionRequestPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, JournalDecisionRequestPayload::kind,
                    ByteBufCodecs.STRING_UTF8, JournalDecisionRequestPayload::id,
                    ByteBufCodecs.STRING_UTF8, JournalDecisionRequestPayload::option,
                    ByteBufCodecs.STRING_UTF8, JournalDecisionRequestPayload::page,
                    JournalDecisionRequestPayload::new);

    public JournalDecisionRequestPayload {
        kind = clean(kind, 24);
        id = clean(id, 96);
        option = clean(option, 48);
        page = JournalSnapshotService.normalizePage(page);
    }

    private static String clean(String value, int max) {
        if (value == null || value.isBlank()) return "";
        String clean = value.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
        return clean.substring(0, Math.min(max, clean.length()));
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
