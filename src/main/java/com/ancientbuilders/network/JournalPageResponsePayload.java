package com.ancientbuilders.network;

import com.ancientbuilders.AncientBuilders;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Bounded text snapshot for the in-game journal; no executable commands are returned. */
public record JournalPageResponsePayload(String page, String title, String body) implements CustomPacketPayload {
    public static final Type<JournalPageResponsePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(AncientBuilders.MOD_ID, "journal_page_response"));
    public static final StreamCodec<RegistryFriendlyByteBuf, JournalPageResponsePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, JournalPageResponsePayload::page,
                    ByteBufCodecs.STRING_UTF8, JournalPageResponsePayload::title,
                    ByteBufCodecs.STRING_UTF8, JournalPageResponsePayload::body,
                    JournalPageResponsePayload::new);

    public JournalPageResponsePayload {
        page = JournalSnapshotService.normalizePage(page);
        title = clean(title, 80);
        body = clean(body, 12_000);
    }

    private static String clean(String value, int maxLength) {
        if (value == null || value.isBlank()) return "";
        String cleaned = value.replace('\u00a7', ' ').replace('\r', ' ')
                .replaceAll("[\\p{Cntrl}&&[^\\n\\t]]", " ");
        return cleaned.substring(0, Math.min(maxLength, cleaned.length()));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
