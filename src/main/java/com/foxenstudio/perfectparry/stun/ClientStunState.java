package com.foxenstudio.perfectparry.stun;

import net.minecraft.client.MinecraftClient;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Client-side, presentation-only tracking of which players are visually stunned. */
public final class ClientStunState {
    private static final Map<UUID, Long> STUN_UNTIL = new ConcurrentHashMap<>();

    private ClientStunState() {
    }

    public static void setStunned(UUID uuid, int ticks) {
        if (uuid == null || ticks <= 0) {
            return;
        }
        long now = worldTicks();
        long until = now + ticks;
        STUN_UNTIL.merge(uuid, until, Math::max);
    }

    public static boolean isStunned(UUID uuid) {
        if (uuid == null) {
            return false;
        }
        Long until = STUN_UNTIL.get(uuid);
        if (until == null) {
            return false;
        }
        long now = worldTicks();
        if (now >= until) {
            STUN_UNTIL.remove(uuid);
            return false;
        }
        return true;
    }

    public static long worldTicks() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.world != null) {
            return client.world.getTime();
        }
        return 0L;
    }

    public static void clear(UUID uuid) {
        if (uuid != null) {
            STUN_UNTIL.remove(uuid);
        }
    }

    public static void clearAll() {
        STUN_UNTIL.clear();
    }
}