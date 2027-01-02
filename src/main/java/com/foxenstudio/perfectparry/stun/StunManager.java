package com.foxenstudio.perfectparry.stun;

import com.foxenstudio.perfectparry.effect.ModStatusEffects;
import com.foxenstudio.perfectparry.sound.CombatSounds;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;

/**
 * Applies and checks the Stunned status effect. The effect itself is the single source of truth for
 * the stun on both server and client, so the client always knows when the stun ends. While stunned,
 * a player cannot act (see {@link com.foxenstudio.perfectparry.parry.ParryService} and the player
 * mixin).
 */
public final class StunManager {
    private StunManager() {
    }

    /** Applies the Stunned effect for {@code ticks}. A longer running stun is kept by vanilla. */
    public static void stun(LivingEntity entity, int ticks) {
        if (entity == null || ticks <= 0) {
            return;
        }
        entity.addStatusEffect(new StatusEffectInstance(ModStatusEffects.STUNNED, ticks, 0, false, true, true));
        CombatSounds.playStun(entity);
    }

    public static boolean isStunned(LivingEntity entity) {
        return entity != null && entity.hasStatusEffect(ModStatusEffects.STUNNED);
    }

    public static int remainingTicks(LivingEntity entity) {
        if (entity == null) {
            return 0;
        }
        StatusEffectInstance instance = entity.getStatusEffect(ModStatusEffects.STUNNED);
        return instance == null ? 0 : Math.max(0, instance.getDuration());
    }

    /** Removes the Stunned effect (death, respawn, disconnect). */
    public static void clear(LivingEntity entity) {
        if (entity != null) {
            entity.removeStatusEffect(ModStatusEffects.STUNNED);
        }
    }
}
