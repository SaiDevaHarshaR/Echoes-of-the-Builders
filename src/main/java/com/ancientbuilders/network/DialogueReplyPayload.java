package com.ancientbuilders.network;

import com.ancientbuilders.AncientBuilders;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server-authored reply displayed inside the in-game dialogue panel. */
public record DialogueReplyPayload(String builder, String reply) implements CustomPacketPayload {
    public static final Type<DialogueReplyPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(AncientBuilders.MOD_ID, "dialogue_reply"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DialogueReplyPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, DialogueReplyPayload::builder,
                    ByteBufCodecs.STRING_UTF8, DialogueReplyPayload::reply, DialogueReplyPayload::new);

    public DialogueReplyPayload {
        builder = clean(builder, 64);
        reply = clean(reply, 1_200);
    }

    private static String clean(String value, int limit) {
        if (value == null || value.isBlank()) return "";
        String text = value.replace('\u00a7', ' ').replace('\r', ' ')
                .replaceAll("[\\p{Cntrl}&&[^\\n\\t]]", " ");
        return text.substring(0, Math.min(limit, text.length()));
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
