package com.foxenstudio.perfectparry.melee;

import com.foxenstudio.perfectparry.config.ParryConfig;
import com.foxenstudio.perfectparry.network.FeedbackKind;
import com.foxenstudio.perfectparry.network.ModNetworking;
import com.foxenstudio.perfectparry.parry.ParryRules;
import com.foxenstudio.perfectparry.stun.StunManager;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;

/**
 * General melee Perfect Parry: interrupts the attack (the damage call was already cancelled before
 * any damage was applied) and stuns the attacker. Stun duration scales with the incoming damage.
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

        if (stunTicks > 0 && attacker instanceof PlayerEntity player) {
            StunManager.stun(player, player.getWorld().getTime(), stunTicks);
            ModNetworking.sendFeedback(player, FeedbackKind.ATTACK_STUNNED, stunTicks);
            ModNetworking.sendStunVisual(player, stunTicks);
            if (player.getWorld() instanceof ServerWorld sw) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, stunTicks, 255, false, false, true));
                sw.spawnParticles(ParticleTypes.ANGRY_VILLAGER, player.getX(), player.getY() + 1.2, player.getZ(), 8, 0.4, 0.4, 0.4, 0.02f);
            }
        }

        ModNetworking.sendFeedback(defender, FeedbackKind.PERFECT_PARRY, stunTicks);
        return stunTicks;
    }
}
