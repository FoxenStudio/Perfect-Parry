package com.foxenstudio.perfectparry.mace;

import com.foxenstudio.perfectparry.config.ParryConfig;
import com.foxenstudio.perfectparry.parry.ParryRules;
import com.foxenstudio.perfectparry.util.ShieldUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

/**
 * Mace shield-break mechanic (similar to the vanilla axe shield disable).
 *
 * <p>When a mace attack is blocked by a raised shield (an ordinary block, not a Perfect Parry)
 * the defender's shield is disabled. The duration is computed by
 * {@link ParryRules#maceShieldBreakTicks} from the attacker's fall distance and the remaining
 * durability of the shield, clamped to the configured 2-8 second range.</p>
 */
public final class MaceShieldBreakHandler {
    private MaceShieldBreakHandler() {
    }

    /**
     * Computes the shield disable duration for a mace hit on a raised shield.
     *
     * @return the disable duration in ticks, or 0 when the mechanic is disabled or the defender is
     *         not holding a valid shield
     */
    public static int computeShieldBreakTicks(LivingEntity defender, LivingEntity attacker, ParryConfig config) {
        if (!config.maceShieldBreakEnabled) {
            return 0;
        }
        ItemStack shield = ShieldUtils.getActiveShield(defender);
        if (shield.isEmpty()) {
            return 0;
        }
        int maxDurability = shield.getMaxDamage();
        int remaining = Math.max(0, maxDurability - shield.getDamage());
        return ParryRules.maceShieldBreakTicks(attacker.fallDistance, remaining, maxDurability,
                config.maceShieldBreakMinTicks, config.maceShieldBreakMaxTicks,
                config.maceShieldBreakFallHalfDistance, config.maceShieldBreakDurabilityWeight);
    }
}
