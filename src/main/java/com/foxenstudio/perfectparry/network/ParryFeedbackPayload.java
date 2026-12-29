package com.foxenstudio.perfectparry.network;

import com.foxenstudio.perfectparry.PerfectParryMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/**
 * Server to client: a confirmed gameplay result (see {@link FeedbackKind}). The client only uses
 * it for presentation; the outcome itself was already decided and applied on the server.
 */
public record ParryFeedbackPayload(int kind, int value) implements CustomPayload {
    public static final CustomPayload.Id<ParryFeedbackPayload> ID =
            new CustomPayload.Id<>(PerfectParryMod.id("feedback"));

    public static final PacketCodec<RegistryByteBuf, ParryFeedbackPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, ParryFeedbackPayload::kind,
                    PacketCodecs.VAR_INT, ParryFeedbackPayload::value,
                    ParryFeedbackPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
