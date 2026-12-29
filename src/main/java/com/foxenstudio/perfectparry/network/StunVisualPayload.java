package com.foxenstudio.perfectparry.network;

import com.foxenstudio.perfectparry.PerfectParryMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Server to client: tells clients to render a visual stun (head shake) for a player. */
public record StunVisualPayload(String playerUuid, int ticks) implements CustomPayload {
    public static final CustomPayload.Id<StunVisualPayload> ID =
            new CustomPayload.Id<>(PerfectParryMod.id("stun_visual"));

    public static final PacketCodec<RegistryByteBuf, StunVisualPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.STRING, StunVisualPayload::playerUuid,
                    PacketCodecs.VAR_INT, StunVisualPayload::ticks,
                    StunVisualPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}