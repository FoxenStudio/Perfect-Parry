package com.foxenstudio.perfectparry.config;

import com.foxenstudio.perfectparry.dummy.DummyDifficulty;
import com.foxenstudio.perfectparry.dummy.DummyMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParryConfigTest {
    @Test
    void defaultsAreValidAndUnchanged() {
        ParryConfig config = ParryConfig.defaults();
        assertFalse(config.validate());

        assertTrue(config.parryEnabled);
        assertEquals(8, config.parryWindowTicks);
        assertTrue(config.projectileReflectionEnabled);
        assertEquals(1.0, config.projectileSpeedMultiplier);
        assertEquals(2.0, config.arrowDamageBonus);
        assertEquals(4.0, config.maxArrowBonus);
        assertEquals(1.0, config.normalBlockDamageReduction);
        assertEquals(5, config.shieldSpamThreshold);
        assertEquals(0.5, config.shieldPenaltyMultiplier);
        assertEquals(4.0, config.stunMultiplier);
        assertEquals(24, config.minStunTicks);
        assertEquals(24, config.maxStunTicks);
        assertEquals(8.0, config.shieldDisableMultiplier);
        assertEquals(20, config.minShieldDisableTicks);
        assertEquals(160, config.maxShieldDisableTicks);
        assertTrue(config.maceInteractionEnabled);
        assertEquals(2.0, config.maceKnockbackStrength);
        assertEquals(40, config.maceInterruptionTicks);
        assertEquals(DummyDifficulty.NORMAL, config.dummyDefaultDifficulty);
        assertTrue(config.stunEffectEnabled);
        assertTrue(config.maceShieldBreakEnabled);
        assertEquals(40, config.maceShieldBreakMinTicks);
        assertEquals(160, config.maceShieldBreakMaxTicks);
        assertEquals(5.0, config.maceShieldBreakFallHalfDistance);
        assertEquals(0.3, config.maceShieldBreakDurabilityWeight);
        assertTrue(config.dummyAiEnabled);
        assertEquals(DummyMode.BALANCED, config.dummyDefaultMode);
        assertEquals(4.0, config.dummyAttackDamage);
        assertEquals(20, config.dummyAttackCooldownTicks);
        assertEquals(16.0, config.dummyAggroRange);
        assertTrue(config.combatSoundsEnabled);
        assertEquals(1.0, config.soundVolume);
        assertTrue(config.parrySoundEnabled);
        assertTrue(config.stunSoundEnabled);
        assertTrue(config.shieldSpamSoundEnabled);
        assertTrue(config.maceShieldBreakSoundEnabled);
    }

    @Test
    void outOfRangeIntegersAreClamped() {
        ParryConfig config = ParryConfig.defaults();
        config.parryWindowTicks = 0;
        config.shieldSpamThreshold = 1;
        config.minStunTicks = -5;
        config.maxStunTicks = 9999;
        config.minShieldDisableTicks = -5;
        config.maxShieldDisableTicks = 9999;
        config.maceInterruptionTicks = -1;
        config.pingToleranceTicks = 500;
        config.shieldSpamWindowTicks = 1;
        config.shieldSpamMinHoldTicks = 999;
        config.maceShieldBreakMinTicks = -10;
        config.maceShieldBreakMaxTicks = 9999;
        config.dummyAttackCooldownTicks = 1;
        assertTrue(config.validate());

        assertEquals(ParryConfig.PARRY_WINDOW_MIN, config.parryWindowTicks);
        assertEquals(ParryConfig.SPAM_THRESHOLD_MIN, config.shieldSpamThreshold);
        assertEquals(0, config.minStunTicks);
        assertEquals(ParryConfig.MAX_STUN_MAX, config.maxStunTicks);
        assertEquals(0, config.minShieldDisableTicks);
        assertEquals(ParryConfig.SHIELD_DISABLE_MAX_MAX, config.maxShieldDisableTicks);
        assertEquals(0, config.maceInterruptionTicks);
        assertEquals(ParryConfig.PING_TOLERANCE_MAX, config.pingToleranceTicks);
        assertEquals(ParryConfig.SPAM_WINDOW_MIN, config.shieldSpamWindowTicks);
        assertEquals(ParryConfig.SPAM_MIN_HOLD_MAX, config.shieldSpamMinHoldTicks);
        assertEquals(ParryConfig.MACE_SHIELD_BREAK_MIN_TICKS, config.maceShieldBreakMinTicks);
        assertEquals(ParryConfig.MACE_SHIELD_BREAK_MAX_TICKS, config.maceShieldBreakMaxTicks);
        assertEquals(ParryConfig.DUMMY_ATTACK_COOLDOWN_MIN, config.dummyAttackCooldownTicks);

        // Already valid after clamping.
        assertFalse(config.validate());
    }

    @Test
    void outOfRangeDoublesAndNaNUseBoundsOrDefaults() {
        ParryConfig config = ParryConfig.defaults();
        config.projectileSpeedMultiplier = 100.0;
        config.arrowDamageBonus = -3.0;
        config.maxArrowBonus = 1000.0;
        config.normalBlockDamageReduction = 5.0;
        config.shieldPenaltyMultiplier = -1.0;
        config.stunMultiplier = Double.NaN;
        config.shieldDisableMultiplier = Double.NaN;
        config.maceKnockbackStrength = Double.POSITIVE_INFINITY;
        config.maceShieldBreakFallHalfDistance = 0.0;
        config.maceShieldBreakDurabilityWeight = 5.0;
        config.dummyAttackDamage = Double.NaN;
        config.dummyAggroRange = 9999.0;
        config.soundVolume = Double.NaN;
        assertTrue(config.validate());

        assertEquals(ParryConfig.PROJECTILE_SPEED_MAX, config.projectileSpeedMultiplier);
        assertEquals(0.0, config.arrowDamageBonus);
        assertEquals(ParryConfig.MAX_ARROW_BONUS_MAX, config.maxArrowBonus);
        assertEquals(1.0, config.normalBlockDamageReduction);
        assertEquals(0.0, config.shieldPenaltyMultiplier);
        assertEquals(4.0, config.stunMultiplier); // NaN -> default
        assertEquals(8.0, config.shieldDisableMultiplier); // NaN -> default
        assertEquals(2.0, config.maceKnockbackStrength); // Infinity -> default
        assertEquals(ParryConfig.MACE_FALL_HALF_MIN, config.maceShieldBreakFallHalfDistance);
        assertEquals(ParryConfig.MACE_DURABILITY_WEIGHT_MAX, config.maceShieldBreakDurabilityWeight);
        assertEquals(4.0, config.dummyAttackDamage); // NaN -> default
        assertEquals(ParryConfig.DUMMY_AGGRO_RANGE_MAX, config.dummyAggroRange);
        assertEquals(1.0, config.soundVolume); // NaN -> default
    }

    @Test
    void maxMaceShieldBreakIsRaisedToMinimum() {
        ParryConfig config = ParryConfig.defaults();
        config.maceShieldBreakMinTicks = 120;
        config.maceShieldBreakMaxTicks = 20;
        assertTrue(config.validate());
        assertEquals(120, config.maceShieldBreakMinTicks);
        assertEquals(120, config.maceShieldBreakMaxTicks);
    }

    @Test
    void nullModeFallsBackToBalanced() {
        ParryConfig config = ParryConfig.defaults();
        config.dummyDefaultMode = null;
        assertTrue(config.validate());
        assertEquals(DummyMode.BALANCED, config.dummyDefaultMode);
    }

    @Test
    void maxStunIsRaisedToMinimumStun() {
        ParryConfig config = ParryConfig.defaults();
        config.minStunTicks = 40;
        config.maxStunTicks = 10;
        assertTrue(config.validate());
        assertEquals(40, config.minStunTicks);
        assertEquals(40, config.maxStunTicks);
    }

    @Test
    void maxShieldDisableIsRaisedToMinimumShieldDisable() {
        ParryConfig config = ParryConfig.defaults();
        config.minShieldDisableTicks = 60;
        config.maxShieldDisableTicks = 10;
        assertTrue(config.validate());
        assertEquals(60, config.minShieldDisableTicks);
        assertEquals(60, config.maxShieldDisableTicks);
    }

    @Test
    void nullDifficultyFallsBackToNormal() {
        ParryConfig config = ParryConfig.defaults();
        config.dummyDefaultDifficulty = null;
        assertTrue(config.validate());
        assertEquals(DummyDifficulty.NORMAL, config.dummyDefaultDifficulty);
    }

    @Test
    void jsonRoundTripKeepsValues() {
        ParryConfig config = ParryConfig.defaults();
        config.parryWindowTicks = 12;
        config.arrowDamageBonus = 3.5;
        config.maceInteractionEnabled = false;
        config.dummyDefaultDifficulty = DummyDifficulty.HARD;
        config.dummyDefaultMode = DummyMode.TRAINING;
        config.maceShieldBreakEnabled = false;
        config.soundVolume = 0.5;

        String json = config.toJson();
        ParryConfig parsed = ParryConfig.fromJson(json);
        assertNotNull(parsed);
        assertEquals(12, parsed.parryWindowTicks);
        assertEquals(3.5, parsed.arrowDamageBonus);
        assertFalse(parsed.maceInteractionEnabled);
        assertEquals(DummyDifficulty.HARD, parsed.dummyDefaultDifficulty);
        assertEquals(DummyMode.TRAINING, parsed.dummyDefaultMode);
        assertFalse(parsed.maceShieldBreakEnabled);
        assertEquals(0.5, parsed.soundVolume);
        assertEquals(5, parsed.shieldSpamThreshold);
        assertEquals(1.0, parsed.projectileSpeedMultiplier);
    }

    @Test
    void partialAndInvalidJsonIsHandled() {
        assertNull(ParryConfig.fromJson(null));
        assertNull(ParryConfig.fromJson(""));
        assertNull(ParryConfig.fromJson("{ this is not json"));
        assertNull(ParryConfig.fromJson("null"));

        ParryConfig partial = ParryConfig.fromJson("{\"parryWindowTicks\": 4}");
        assertNotNull(partial);
        assertEquals(4, partial.parryWindowTicks);
        assertTrue(partial.parryEnabled); // default kept
        assertEquals(5, partial.shieldSpamThreshold);

        ParryConfig clamped = ParryConfig.fromJson("{\"parryWindowTicks\": 5000, \"dummyDefaultDifficulty\": \"unknown\"}");
        assertNotNull(clamped);
        assertEquals(ParryConfig.PARRY_WINDOW_MAX, clamped.parryWindowTicks);
        assertEquals(DummyDifficulty.NORMAL, clamped.dummyDefaultDifficulty);
    }

    @Test
    void copyIsIndependent() {
        ParryConfig original = ParryConfig.defaults();
        ParryConfig copy = original.copy();
        copy.parryWindowTicks = 30;
        copy.parryEnabled = false;
        copy.dummyDefaultDifficulty = DummyDifficulty.EASY;
        copy.dummyDefaultMode = DummyMode.PASSIVE;
        copy.soundVolume = 0.0;
        assertEquals(8, original.parryWindowTicks);
        assertTrue(original.parryEnabled);
        assertEquals(DummyDifficulty.NORMAL, original.dummyDefaultDifficulty);
        assertEquals(DummyMode.BALANCED, original.dummyDefaultMode);
        assertEquals(1.0, original.soundVolume);
    }
}
