package com.foxenstudio.perfectparry.network;

import com.foxenstudio.perfectparry.config.ParryConfig;
import com.foxenstudio.perfectparry.config.ParryConfigManager;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

/** Registers payloads and synchronizes server-authoritative state to clients. */
public final class ModNetworking {
    private static volatile MinecraftServer currentServer;

    private ModNetworking() {
    }

    /** Common initialization; must run on both client and server. */
    public static void registerCommon() {
        PayloadTypeRegistry.playS2C().register(ConfigSyncPayload.ID, ConfigSyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ParryFeedbackPayload.ID, ParryFeedbackPayload.CODEC);
        ParryConfigManager.addChangeListener(ModNetworking::syncConfigToAll);
    }

    /** Client-side payload receivers. Called from the client entrypoint only. */
    public static void registerClient() {
        ClientPlayNetworking.registerGlobalReceiver(ConfigSyncPayload.ID, (payload, context) -> {
            ParryConfig parsed = ParryConfig.fromJson(payload.json());
            context.client().execute(() -> {
                if (parsed != null) {
                    ClientConfigCache.set(parsed);
                }
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(ParryFeedbackPayload.ID, (payload, context) ->
                context.client().execute(() -> ClientFeedbackHandler.handle(payload)));
    }

    public static void onServerStarting(MinecraftServer server) {
        currentServer = server;
    }

    public static void onServerStopped(MinecraftServer server) {
        currentServer = null;
    }

    /** Sends the authoritative configuration to one player. */
    public static void sendConfig(ServerPlayerEntity player) {
        ServerPlayNetworking.send(player, new ConfigSyncPayload(ParryConfigManager.get().toJson()));
    }

    /** Re-sends the authoritative configuration to every connected player. */
    public static void syncConfigToAll() {
        MinecraftServer server = currentServer;
        if (server == null) {
            return;
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            sendConfig(player);
        }
    }

    /**
     * Sends a gameplay result to the affected player (if it is a player). Does nothing when
     * feedback messages are disabled in the server configuration.
     */
    public static void sendFeedback(LivingEntity target, FeedbackKind kind, int value) {
        if (!ParryConfigManager.get().feedbackMessagesEnabled) {
            return;
        }
        if (target instanceof ServerPlayerEntity player) {
            ServerPlayNetworking.send(player, new ParryFeedbackPayload(kind.getId(), Math.max(0, value)));
        }
    }
}
