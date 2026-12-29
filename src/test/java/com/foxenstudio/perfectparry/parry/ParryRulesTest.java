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
