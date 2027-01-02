package com.foxenstudio.perfectparry.parry;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParryRulesTest {
    @Test
    void windowIncludesBothBoundaries() {
        assertTrue(ParryRules.isWithinWindow(0, 8));
        assertTrue(ParryRules.isWithinWindow(8, 8));
        assertFalse(ParryRules.isWithinWindow(9, 8));
        assertFalse(ParryRules.isWithinWindow(-1, 8));
        assertFalse(ParryRules.isWithinWindow(1, 0));
    }

    @Test
    void pingToleranceIsBounded() {
        assertEquals(0, ParryRules.pingToleranceBonus(0, 4));
        assertEquals(0, ParryRules.pingToleranceBonus(-20, 4));
        assertEquals(0, ParryRules.pingToleranceBonus(49, 4));
        assertEquals(1, ParryRules.pingToleranceBonus(50, 4));
        assertEquals(4, ParryRules.pingToleranceBonus(200, 4));
        assertEquals(4, ParryRules.pingToleranceBonus(1500, 4));
        assertEquals(0, ParryRules.pingToleranceBonus(200, 0));
        assertEquals(12, ParryRules.playerAllowedWindow(8, 200, 4));
        assertEquals(8, ParryRules.playerAllowedWindow(8, 200, 0));
    }

    @Test
    void stunScalesWithDamageAndIsClamped() {
        // 7 damage * 4 ticks = 28 ticks
        assertEquals(28, ParryRules.stunTicks(7.0F, 4.0, 10, 60));
        // below minimum -> minimum
        assertEquals(10, ParryRules.stunTicks(1.0F, 4.0, 10, 60));
        // above maximum -> maximum
        assertEquals(60, ParryRules.stunTicks(100.0F, 4.0, 10, 60));
        // multiplier 0 disables stun
        assertEquals(0, ParryRules.stunTicks(7.0F, 0.0, 10, 60));
        assertEquals(0, ParryRules.stunTicks(0.0F, 4.0, 10, 60));
        assertEquals(0, ParryRules.stunTicks(7.0F, Double.NaN, 10, 60));
        // rounding
        assertEquals(11, ParryRules.stunTicks(2.75F, 4.0, 0, 60));
        assertEquals(10, ParryRules.stunTicks(2.6F, 4.0, 0, 60));
    }

    @Test
    void shieldDisableScalesWithDamageAndIsClamped() {
        // Default: 8 ticks per damage, 20 ticks minimum, 160 ticks (8 s) maximum.
        assertEquals(48, ParryRules.shieldDisableTicks(6.0F, 8.0, 20, 160));
        assertEquals(80, ParryRules.shieldDisableTicks(10.0F, 8.0, 20, 160));
        assertEquals(160, ParryRules.shieldDisableTicks(100.0F, 8.0, 20, 160));
        assertEquals(20, ParryRules.shieldDisableTicks(1.0F, 8.0, 20, 160));
        // Multiplier 0 disables the shield disable.
        assertEquals(0, ParryRules.shieldDisableTicks(6.0F, 0.0, 20, 160));
        assertEquals(0, ParryRules.shieldDisableTicks(0.0F, 8.0, 20, 160));
    }

    @Test
    void maceShieldBreakStaysInRangeAndScalesWithFallDistance() {
        // Defaults: 40..160 ticks (2..8 s), half-distance 5 blocks, durability weight 0.3.
        // No fall, fresh shield -> minimum 2 s.
        assertEquals(40, ParryRules.maceShieldBreakTicks(0.0F, 336, 336, 40, 160, 5.0, 0.3));
        // Higher falls never decrease the duration and stay within the bounds.
        int previous = 0;
        for (int fall = 0; fall <= 50; fall++) {
            int ticks = ParryRules.maceShieldBreakTicks(fall, 336, 336, 40, 160, 5.0, 0.3);
            assertTrue(ticks >= 40 && ticks <= 160);
            assertTrue(ticks >= previous, "fall " + fall + " produced a shorter duration");
            previous = ticks;
        }
        // 10-block fall (saturated fall factor 1) on a fresh shield: weighted 0.7 -> 124 ticks.
        int tenBlocks = ParryRules.maceShieldBreakTicks(10.0F, 336, 336, 40, 160, 5.0, 0.3);
        assertEquals(124, tenBlocks);
        // Same fall on a half-durability shield is stronger (durability factor 0.5 -> 0.15 extra).
        int halfDurability = ParryRules.maceShieldBreakTicks(10.0F, 168, 336, 40, 160, 5.0, 0.3);
        assertEquals(142, halfDurability);
        assertTrue(halfDurability > tenBlocks);
        // A 5-block fall is exactly half of the saturated fall factor.
        assertEquals(82, ParryRules.maceShieldBreakTicks(5.0F, 336, 336, 40, 160, 5.0, 0.3));
        // Broken shield with a huge fall reaches the 8 s cap.
        assertEquals(160, ParryRules.maceShieldBreakTicks(500.0F, 0, 336, 40, 160, 5.0, 0.3));
    }

    @Test
    void maceShieldBreakHandlesEdgeCases() {
        // Negative, NaN or infinite fall is treated as no fall.
        assertEquals(40, ParryRules.maceShieldBreakTicks(-5.0F, 336, 336, 40, 160, 5.0, 0.3));
        assertEquals(40, ParryRules.maceShieldBreakTicks(Float.NaN, 336, 336, 40, 160, 5.0, 0.3));
        assertEquals(40, ParryRules.maceShieldBreakTicks(Float.POSITIVE_INFINITY, 336, 336, 40, 160, 5.0, 0.3));
        // Unknown durability (max <= 0) only uses the fall factor.
        assertEquals(40, ParryRules.maceShieldBreakTicks(0.0F, 0, 0, 40, 160, 5.0, 0.3));
        // Remaining durability is clamped into [0, max].
        assertEquals(ParryRules.maceShieldBreakTicks(10.0F, 0, 336, 40, 160, 5.0, 0.3),
                ParryRules.maceShieldBreakTicks(10.0F, -50, 336, 40, 160, 5.0, 0.3));
        assertEquals(ParryRules.maceShieldBreakTicks(10.0F, 336, 336, 40, 160, 5.0, 0.3),
                ParryRules.maceShieldBreakTicks(10.0F, 9999, 336, 40, 160, 5.0, 0.3));
        // Invalid half-distance or weight falls back to a safe value; weight is clamped to [0, 1].
        assertEquals(40, ParryRules.maceShieldBreakTicks(0.0F, 168, 336, 40, 160, 0.0, 0.0));
        assertEquals(160, ParryRules.maceShieldBreakTicks(10.0F, 0, 336, 40, 160, 5.0, 5.0));
        // A zero range disables the scaling and returns the minimum.
        assertEquals(0, ParryRules.maceShieldBreakTicks(5.0F, 0, 336, 0, 0, 5.0, 0.3));
        // Reversed bounds are normalized so the result never exceeds the larger value.
        assertEquals(160, ParryRules.maceShieldBreakTicks(1.0F, 336, 336, 160, 40, 5.0, 0.3));
    }

    @Test
    void shieldPenaltyDefaultsToHalfVanillaAxeDisable() {
        assertEquals(100, ParryRules.VANILLA_AXE_DISABLE_TICKS);
        assertEquals(50, ParryRules.shieldPenaltyTicks(0.5));
        assertEquals(100, ParryRules.shieldPenaltyTicks(1.0));
        assertEquals(0, ParryRules.shieldPenaltyTicks(0.0));
        assertEquals(0, ParryRules.shieldPenaltyTicks(-1.0));
    }

    @Test
    void arrowBonusAccumulatesTwoThenFourAndNeverExceedsMaximum() {
        double bonus = 0.0;
        bonus = ParryRules.accumulateArrowBonus(bonus, 2.0, 4.0);
        assertEquals(2.0, bonus);
        bonus = ParryRules.accumulateArrowBonus(bonus, 2.0, 4.0);
        assertEquals(4.0, bonus);
        // repeated reflections never exceed the maximum
        bonus = ParryRules.accumulateArrowBonus(bonus, 2.0, 4.0);
        assertEquals(4.0, bonus);
        bonus = ParryRules.accumulateArrowBonus(bonus, 2.0, 4.0);
        assertEquals(4.0, bonus);
    }

    @Test
    void reflectedArrowSpeedPreservesOriginalSpeedByDefault() {
        // Default multiplier 1.0: the arrow keeps its original speed, within reflection bounds.
        assertEquals(2.5, ParryRules.reflectedArrowSpeed(2.5, 1.0));
        assertEquals(0.5, ParryRules.reflectedArrowSpeed(0.5, 1.0));
        assertEquals(3.0, ParryRules.reflectedArrowSpeed(3.0, 1.0));
        // The explicit speed multiplier is the only thing that scales speed.
        assertEquals(5.0, ParryRules.reflectedArrowSpeed(2.5, 2.0));
        assertEquals(ParryRules.REFLECTED_SPEED_MIN, ParryRules.reflectedArrowSpeed(2.5, 0.0));
        assertEquals(ParryRules.REFLECTED_SPEED_MAX, ParryRules.reflectedArrowSpeed(6.0, 5.0));
        assertEquals(2.5, ParryRules.reflectedArrowSpeed(2.5, Double.NaN));
        // A near-zero incoming speed uses the fallback speed of 0.5.
        assertEquals(0.5, ParryRules.reflectedArrowSpeed(0.0, 1.0));
    }

    @Test
    void arrowBonusIsFlatDamageNotSpeed() {
        // The bonus is added to the damage of the hit, on top of the base damage.
        assertEquals(5.0F, ParryRules.applyArrowDamageBonus(5.0F, 0.0));
        assertEquals(7.0F, ParryRules.applyArrowDamageBonus(5.0F, 2.0));
        assertEquals(9.0F, ParryRules.applyArrowDamageBonus(5.0F, 4.0));
        // Negative or non-finite stored bonuses never reduce damage or break the hit.
        assertEquals(5.0F, ParryRules.applyArrowDamageBonus(5.0F, -2.0));
        assertEquals(5.0F, ParryRules.applyArrowDamageBonus(5.0F, Double.NaN));
        assertEquals(5.0F, ParryRules.applyArrowDamageBonus(5.0F, Double.POSITIVE_INFINITY));
    }

    @Test
    void arrowBonusAccumulatesOnDamageWhileSpeedStaysOriginal() {
        double bonus = 0.0;
        // First parry: +2 damage, original speed untouched.
        bonus = ParryRules.accumulateArrowBonus(bonus, 2.0, 4.0);
        assertEquals(7.0F, ParryRules.applyArrowDamageBonus(5.0F, bonus));
        assertEquals(2.5, ParryRules.reflectedArrowSpeed(2.5, 1.0));
        // Second parry: +4 damage in total, original speed untouched.
        bonus = ParryRules.accumulateArrowBonus(bonus, 2.0, 4.0);
        assertEquals(9.0F, ParryRules.applyArrowDamageBonus(5.0F, bonus));
        assertEquals(2.5, ParryRules.reflectedArrowSpeed(2.5, 1.0));
        // Third parry: capped at +4 damage, original speed untouched.
        bonus = ParryRules.accumulateArrowBonus(bonus, 2.0, 4.0);
        assertEquals(4.0, bonus);
        assertEquals(9.0F, ParryRules.applyArrowDamageBonus(5.0F, bonus));
        assertEquals(2.5, ParryRules.reflectedArrowSpeed(2.5, 1.0));
    }

    @Test
    void arrowBonusHandlesEdgeCases() {
        // A per-parry bonus larger than the maximum is capped at the maximum.
        assertEquals(4.0, ParryRules.accumulateArrowBonus(0.0, 10.0, 4.0));
        // Negative input is treated as zero.
        assertEquals(2.0, ParryRules.accumulateArrowBonus(-5.0, 2.0, 4.0));
        // A negative per-parry bonus adds nothing but keeps the existing bonus.
        assertEquals(2.0, ParryRules.accumulateArrowBonus(2.0, -2.0, 4.0));
        // A lower cap clamps an existing bonus.
        assertEquals(3.0, ParryRules.accumulateArrowBonus(5.0, 2.0, 3.0));
        // Zero cap disables bonuses.
        assertEquals(0.0, ParryRules.accumulateArrowBonus(0.0, 2.0, 0.0));
    }
}
