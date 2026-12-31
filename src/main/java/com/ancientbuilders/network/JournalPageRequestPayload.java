package com.ancientbuilders.network;

import com.ancientbuilders.AncientBuilders;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client request for one of the finite, server-generated journal pages. */
public record JournalPageRequestPayload(String page) implements CustomPacketPayload {
    public static final Type<JournalPageRequestPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(AncientBuilders.MOD_ID, "journal_page_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, JournalPageRequestPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, JournalPageRequestPayload::page,
                    JournalPageRequestPayload::new);

    public JournalPageRequestPayload {
        page = JournalSnapshotService.normalizePage(page);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
