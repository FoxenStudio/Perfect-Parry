package com.foxenstudio.perfectparry.mace;

import com.foxenstudio.perfectparry.config.ParryConfig;
import com.foxenstudio.perfectparry.network.FeedbackKind;
import com.foxenstudio.perfectparry.network.ModNetworking;
import com.foxenstudio.perfectparry.parry.ParryRules;
import com.foxenstudio.perfectparry.stun.StunManager;
import com.foxenstudio.perfectparry.util.ShieldUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.MaceItem;
import net.minecraft.util.math.Vec3d;

/**
 * Special mace interaction, kept separate from the general melee parry.
 *
 * <p>When a mace attack is perfectly parried: the attack is cancelled before damage is applied
 * (by the caller), the attacker is knocked backward away from the defender, and the attacker cannot
 * attack again for the configured interruption duration. The defender's shield is disabled for a
 * duration that scales with the incoming damage, like the general melee parry.</p>
 */
public final class MaceParryHandler {
    private MaceParryHandler() {
    }

    /** {@code true} when the attacker's main hand weapon is a mace. */
    public static boolean isMaceAttack(LivingEntity attacker) {
        return attacker.getMainHandStack().getItem() instanceof MaceItem;
    }

    /**
     * Applies the mace parry result. Must only be called after the incoming damage was cancelled.
     *
     * @param incomingDamage the damage amount of the parried mace attack
     * @return the attack interruption duration in ticks
     */
    public static int onParried(LivingEntity defender, LivingEntity attacker, float incomingDamage, ParryConfig config) {
        int interruptionTicks = ParryRules.clamp(config.maceInterruptionTicks,
                ParryConfig.MACE_INTERRUPTION_MIN, ParryConfig.MACE_INTERRUPTION_MAX);
        double strength = ParryRules.clamp(config.maceKnockbackStrength,
                ParryConfig.MACE_KNOCKBACK_MIN, ParryConfig.MACE_KNOCKBACK_MAX);

        // Push the attacker directly away from the defender (horizontal only).
        Vec3d away = attacker.getPos().subtract(defender.getPos());
        double dirX = away.x;
        double dirZ = away.z;
        double length = Math.sqrt(dirX * dirX + dirZ * dirZ);
        if (length < 1.0E-4) {
            // Same position: fall back to the direction the defender is facing.
            Vec3d look = defender.getRotationVector();
            dirX = look.x;
            dirZ = look.z;
            length = Math.sqrt(dirX * dirX + dirZ * dirZ);
        }
        if (length < 1.0E-6) {
            dirX = 0.0;
            dirZ = 1.0;
            length = 1.0;
        }
        dirX /= length;
        dirZ /= length;

        if (strength > 0.0) {
            // LivingEntity#takeKnockback pushes the target in the direction (-x, -z).
            attacker.takeKnockback(strength, -dirX, -dirZ);
            attacker.velocityDirty = true;
        }

        if (attacker instanceof PlayerEntity player) {
            if (config.stunEffectEnabled && interruptionTicks > 0) {
                StunManager.stun(player, interruptionTicks);
            }
            ModNetworking.sendFeedback(player, FeedbackKind.MACE_BOUNCED, interruptionTicks);
        }

        int shieldDisableTicks = ParryRules.shieldDisableTicks(incomingDamage, config.shieldDisableMultiplier,
                config.minShieldDisableTicks, config.maxShieldDisableTicks);
        if (shieldDisableTicks > 0) {
            ShieldUtils.disableShield(defender, shieldDisableTicks);
        }

        ModNetworking.sendFeedback(defender, FeedbackKind.PERFECT_PARRY_MACE, interruptionTicks);
        return interruptionTicks;
    }
}
