package com.foxenstudio.perfectparry.stun;

import net.minecraft.entity.player.PlayerEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks temporary attack interruptions ("stun") for players. A stunned player cannot land melee
 * attacks until the stun expires. Movement is not restricted.
 */
public final class StunManager {
    private static final Map<UUID, Long> STUN_UNTIL = new HashMap<>();

    private StunManager() {
    }

    /** Stuns a player until {@code now + ticks}. Existing longer stuns are kept. */
    public static void stun(PlayerEntity player, long now, int ticks) {
        if (player == null || ticks <= 0) {
            return;
        }
        long until = now + ticks;
        STUN_UNTIL.merge(player.getUuid(), until, Math::max);
    }

    /** {@code true} while the player cannot attack. Expired entries are removed lazily. */
    public static boolean isStunned(PlayerEntity player, long now) {
        Long until = STUN_UNTIL.get(player.getUuid());
        if (until == null) {
            return false;
        }
        if (now >= until) {
            STUN_UNTIL.remove(player.getUuid());
            return false;
        }
        return true;
    }

    public static int remainingTicks(PlayerEntity player, long now) {
        Long until = STUN_UNTIL.get(player.getUuid());
        if (until == null) {
            return 0;
        }
        long remaining = until - now;
        return remaining > 0 ? (int) Math.min(Integer.MAX_VALUE, remaining) : 0;
    }

    /** Removes the stun of one player (death, respawn, disconnect). */
    public static void clear(UUID uuid) {
        STUN_UNTIL.remove(uuid);
    }

    /** Drops expired entries. Called once per server tick. */
    public static void prune(long now) {
        STUN_UNTIL.values().removeIf(until -> now >= until);
    }

    public static void clearAll() {
        STUN_UNTIL.clear();
    }
}
