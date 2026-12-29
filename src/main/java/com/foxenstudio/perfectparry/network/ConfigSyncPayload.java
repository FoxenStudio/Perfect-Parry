package com.foxenstudio.perfectparry.network;

import com.foxenstudio.perfectparry.PerfectParryMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/**
 * Server to client: the authoritative gameplay configuration as JSON. Clients store it read-only
 * and can never send gameplay configuration back.
 */
public record ConfigSyncPayload(String json) implements CustomPayload {
    public static final CustomPayload.Id<ConfigSyncPayload> ID =
            new CustomPayload.Id<>(PerfectParryMod.id("config_sync"));

    public static final PacketCodec<RegistryByteBuf, ConfigSyncPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.STRING, ConfigSyncPayload::json, ConfigSyncPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
