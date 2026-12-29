package com.foxenstudio.perfectparry.melee;

import com.foxenstudio.perfectparry.config.ParryConfig;
import com.foxenstudio.perfectparry.network.FeedbackKind;
import com.foxenstudio.perfectparry.network.ModNetworking;
import com.foxenstudio.perfectparry.parry.ParryRules;
import com.foxenstudio.perfectparry.stun.StunManager;
import com.foxenstudio.perfectparry.util.ShieldUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

/**
 * General melee Perfect Parry: interrupts the attack (the damage call was already cancelled before
 * any damage was applied), stuns the attacker for the configured duration, and disables the
 * defender's shield for a duration that scales with the incoming damage.
 */
public final class MeleeParryHandler {
    private MeleeParryHandler() {
    }

    /**
     * Applies the melee parry result. Must only be called after the incoming damage was cancelled.
     *
     * @param incomingDamage the damage amount of the parried attack
     * @return the stun duration in ticks that was calculated
     */
    public static int onParried(LivingEntity defender, LivingEntity attacker, float incomingDamage, ParryConfig config) {
        int stunTicks = ParryRules.stunTicks(incomingDamage, config.stunMultiplier, config.minStunTicks, config.maxStunTicks);

        if (config.stunEffectEnabled && stunTicks > 0 && attacker instanceof PlayerEntity player) {
            StunManager.stun(player, stunTicks);
            ModNetworking.sendFeedback(player, FeedbackKind.ATTACK_STUNNED, stunTicks);
        }

        int shieldDisableTicks = ParryRules.shieldDisableTicks(incomingDamage, config.shieldDisableMultiplier,
                config.minShieldDisableTicks, config.maxShieldDisableTicks);
        if (shieldDisableTicks > 0) {
            ShieldUtils.disableShield(defender, shieldDisableTicks);
        }

        ModNetworking.sendFeedback(defender, FeedbackKind.PERFECT_PARRY, stunTicks);
        return stunTicks;
    }
}
