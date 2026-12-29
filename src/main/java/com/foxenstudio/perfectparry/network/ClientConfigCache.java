package com.foxenstudio.perfectparry.network;

import com.foxenstudio.perfectparry.config.ParryConfig;

/**
 * Client-side read-only copy of the gameplay configuration that the server synchronized.
 * In singleplayer this is the integrated server's configuration.
 */
public final class ClientConfigCache {
    private static volatile ParryConfig synced = ParryConfig.defaults();

    private ClientConfigCache() {
    }

    public static ParryConfig get() {
        return synced;
    }

    public static void set(ParryConfig config) {
        synced = config;
    }
}
