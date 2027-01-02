package com.foxenstudio.perfectparry.config;

import com.foxenstudio.perfectparry.dummy.DummyDifficulty;
import com.foxenstudio.perfectparry.dummy.DummyMode;
import com.foxenstudio.perfectparry.parry.ParryRules;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

/**
 * Gameplay configuration of Perfect Parry. This configuration is owned and validated by the server.
 *
 * <p>All fields are validated by {@link #validate()}. Out-of-range numbers are clamped into their
 * valid range, non-finite numbers and {@code null} values are replaced with defaults.</p>
 */
public final class ParryConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    // Bounds (also used by the configuration screen).
    public static final int PARRY_WINDOW_MIN = 1;
    public static final int PARRY_WINDOW_MAX = 100;
    public static final double PROJECTILE_SPEED_MIN = 0.1;
    public static final double PROJECTILE_SPEED_MAX = 5.0;
    public static final double ARROW_BONUS_MIN = 0.0;
    public static final double ARROW_BONUS_MAX = 50.0;
    public static final double MAX_ARROW_BONUS_MIN = 0.0;
    public static final double MAX_ARROW_BONUS_MAX = 100.0;
    public static final int SPAM_THRESHOLD_MIN = 2;
    public static final int SPAM_THRESHOLD_MAX = 50;
    public static final double PENALTY_MULTIPLIER_MIN = 0.0;
    public static final double PENALTY_MULTIPLIER_MAX = 5.0;
    public static final int SPAM_WINDOW_MIN = 5;
    public static final int SPAM_WINDOW_MAX = 200;
    public static final int SPAM_MIN_HOLD_MIN = 0;
    public static final int SPAM_MIN_HOLD_MAX = 100;
    public static final double STUN_MULTIPLIER_MIN = 0.0;
    public static final double STUN_MULTIPLIER_MAX = 100.0;
    public static final int MIN_STUN_MIN = 0;
    public static final int MIN_STUN_MAX = 200;
    public static final int MAX_STUN_MIN = 0;
    public static final int MAX_STUN_MAX = 400;
    public static final double MACE_KNOCKBACK_MIN = 0.0;
    public static final double MACE_KNOCKBACK_MAX = 5.0;
    public static final int MACE_INTERRUPTION_MIN = 0;
    public static final int MACE_INTERRUPTION_MAX = 400;
    public static final int PING_TOLERANCE_MIN = 0;
    public static final int PING_TOLERANCE_MAX = 40;
    public static final double SHIELD_DISABLE_MULTIPLIER_MIN = 0.0;
    public static final double SHIELD_DISABLE_MULTIPLIER_MAX = 100.0;
    public static final int SHIELD_DISABLE_MIN_MIN = 0;
    public static final int SHIELD_DISABLE_MIN_MAX = 400;
    public static final int SHIELD_DISABLE_MAX_MIN = 0;
    public static final int SHIELD_DISABLE_MAX_MAX = 400;
    public static final int MACE_SHIELD_BREAK_MIN_TICKS = 0;
    public static final int MACE_SHIELD_BREAK_MAX_TICKS = 400;
    public static final double MACE_FALL_HALF_MIN = 0.5;
    public static final double MACE_FALL_HALF_MAX = 100.0;
    public static final double MACE_DURABILITY_WEIGHT_MIN = 0.0;
    public static final double MACE_DURABILITY_WEIGHT_MAX = 1.0;
    public static final double DUMMY_ATTACK_DAMAGE_MIN = 0.0;
    public static final double DUMMY_ATTACK_DAMAGE_MAX = 100.0;
    public static final int DUMMY_ATTACK_COOLDOWN_MIN = 5;
    public static final int DUMMY_ATTACK_COOLDOWN_MAX = 200;
    public static final double DUMMY_AGGRO_RANGE_MIN = 3.0;
    public static final double DUMMY_AGGRO_RANGE_MAX = 64.0;
    public static final double SOUND_VOLUME_MIN = 0.0;
    public static final double SOUND_VOLUME_MAX = 2.0;

    // Required gameplay settings.
    public boolean parryEnabled = true;
    public int parryWindowTicks = 8;
    public boolean projectileReflectionEnabled = true;
    public double projectileSpeedMultiplier = 1.0;
    public double arrowDamageBonus = 2.0;
    public double maxArrowBonus = 4.0;
    public double normalBlockDamageReduction = 1.0;
    public int shieldSpamThreshold = 5;
    public double shieldPenaltyMultiplier = 0.5;
    public double stunMultiplier = 4.0;
    public int minStunTicks = 24;
    public int maxStunTicks = 24;
    public double shieldDisableMultiplier = 8.0;
    public int minShieldDisableTicks = 20;
    public int maxShieldDisableTicks = 160;
    public boolean maceInteractionEnabled = true;
    public double maceKnockbackStrength = 2.0;
    public int maceInterruptionTicks = 40;
    public boolean maceShieldBreakEnabled = true;
    public int maceShieldBreakMinTicks = 40;
    public int maceShieldBreakMaxTicks = 160;
    public double maceShieldBreakFallHalfDistance = 5.0;
    public double maceShieldBreakDurabilityWeight = 0.3;

    // Additional gameplay settings.
    public int pingToleranceTicks = 4;
    public int shieldSpamWindowTicks = 40;
    public int shieldSpamMinHoldTicks = 8;
    public boolean feedbackMessagesEnabled = true;
    public DummyDifficulty dummyDefaultDifficulty = DummyDifficulty.NORMAL;
    public boolean stunEffectEnabled = true;

    // Dummy AI settings.
    public boolean dummyAiEnabled = true;
    public DummyMode dummyDefaultMode = DummyMode.BALANCED;
    public double dummyAttackDamage = 4.0;
    public int dummyAttackCooldownTicks = 20;
    public double dummyAggroRange = 16.0;

    // Combat sound settings.
    public boolean combatSoundsEnabled = true;
    public double soundVolume = 1.0;
    public boolean parrySoundEnabled = true;
    public boolean stunSoundEnabled = true;
    public boolean shieldSpamSoundEnabled = true;
    public boolean maceShieldBreakSoundEnabled = true;

    public static ParryConfig defaults() {
        return new ParryConfig();
    }

    /**
     * Validates and normalizes every value.
     *
     * @return {@code true} when at least one value was changed
     */
    public boolean validate() {
        boolean changed = false;

        int intValue;
        double doubleValue;

        intValue = ParryRules.clamp(this.parryWindowTicks, PARRY_WINDOW_MIN, PARRY_WINDOW_MAX);
        changed |= intValue != this.parryWindowTicks;
        this.parryWindowTicks = intValue;

        doubleValue = fixDouble(this.projectileSpeedMultiplier, PROJECTILE_SPEED_MIN, PROJECTILE_SPEED_MAX, 1.0);
        changed |= doubleValue != this.projectileSpeedMultiplier;
        this.projectileSpeedMultiplier = doubleValue;

        doubleValue = fixDouble(this.arrowDamageBonus, ARROW_BONUS_MIN, ARROW_BONUS_MAX, 2.0);
        changed |= doubleValue != this.arrowDamageBonus;
        this.arrowDamageBonus = doubleValue;

        doubleValue = fixDouble(this.maxArrowBonus, MAX_ARROW_BONUS_MIN, MAX_ARROW_BONUS_MAX, 4.0);
        changed |= doubleValue != this.maxArrowBonus;
        this.maxArrowBonus = doubleValue;

        doubleValue = fixDouble(this.normalBlockDamageReduction, 0.0, 1.0, 1.0);
        changed |= doubleValue != this.normalBlockDamageReduction;
        this.normalBlockDamageReduction = doubleValue;

        intValue = ParryRules.clamp(this.shieldSpamThreshold, SPAM_THRESHOLD_MIN, SPAM_THRESHOLD_MAX);
        changed |= intValue != this.shieldSpamThreshold;
        this.shieldSpamThreshold = intValue;

        doubleValue = fixDouble(this.shieldPenaltyMultiplier, PENALTY_MULTIPLIER_MIN, PENALTY_MULTIPLIER_MAX, 0.5);
        changed |= doubleValue != this.shieldPenaltyMultiplier;
        this.shieldPenaltyMultiplier = doubleValue;

        intValue = ParryRules.clamp(this.shieldSpamWindowTicks, SPAM_WINDOW_MIN, SPAM_WINDOW_MAX);
        changed |= intValue != this.shieldSpamWindowTicks;
        this.shieldSpamWindowTicks = intValue;

        intValue = ParryRules.clamp(this.shieldSpamMinHoldTicks, SPAM_MIN_HOLD_MIN, SPAM_MIN_HOLD_MAX);
        changed |= intValue != this.shieldSpamMinHoldTicks;
        this.shieldSpamMinHoldTicks = intValue;

        doubleValue = fixDouble(this.stunMultiplier, STUN_MULTIPLIER_MIN, STUN_MULTIPLIER_MAX, 4.0);
        changed |= doubleValue != this.stunMultiplier;
        this.stunMultiplier = doubleValue;

        intValue = ParryRules.clamp(this.minStunTicks, MIN_STUN_MIN, MIN_STUN_MAX);
        changed |= intValue != this.minStunTicks;
        this.minStunTicks = intValue;

        intValue = ParryRules.clamp(this.maxStunTicks, MAX_STUN_MIN, MAX_STUN_MAX);
        changed |= intValue != this.maxStunTicks;
        this.maxStunTicks = intValue;
        if (this.maxStunTicks < this.minStunTicks) {
            this.maxStunTicks = this.minStunTicks;
            changed = true;
        }

        doubleValue = fixDouble(this.shieldDisableMultiplier, SHIELD_DISABLE_MULTIPLIER_MIN,
                SHIELD_DISABLE_MULTIPLIER_MAX, 8.0);
        changed |= doubleValue != this.shieldDisableMultiplier;
        this.shieldDisableMultiplier = doubleValue;

        intValue = ParryRules.clamp(this.minShieldDisableTicks, SHIELD_DISABLE_MIN_MIN, SHIELD_DISABLE_MIN_MAX);
        changed |= intValue != this.minShieldDisableTicks;
        this.minShieldDisableTicks = intValue;

        intValue = ParryRules.clamp(this.maxShieldDisableTicks, SHIELD_DISABLE_MAX_MIN, SHIELD_DISABLE_MAX_MAX);
        changed |= intValue != this.maxShieldDisableTicks;
        this.maxShieldDisableTicks = intValue;
        if (this.maxShieldDisableTicks < this.minShieldDisableTicks) {
            this.maxShieldDisableTicks = this.minShieldDisableTicks;
            changed = true;
        }

        doubleValue = fixDouble(this.maceKnockbackStrength, MACE_KNOCKBACK_MIN, MACE_KNOCKBACK_MAX, 2.0);
        changed |= doubleValue != this.maceKnockbackStrength;
        this.maceKnockbackStrength = doubleValue;

        intValue = ParryRules.clamp(this.maceInterruptionTicks, MACE_INTERRUPTION_MIN, MACE_INTERRUPTION_MAX);
        changed |= intValue != this.maceInterruptionTicks;
        this.maceInterruptionTicks = intValue;

        intValue = ParryRules.clamp(this.maceShieldBreakMinTicks, MACE_SHIELD_BREAK_MIN_TICKS, MACE_SHIELD_BREAK_MAX_TICKS);
        changed |= intValue != this.maceShieldBreakMinTicks;
        this.maceShieldBreakMinTicks = intValue;

        intValue = ParryRules.clamp(this.maceShieldBreakMaxTicks, MACE_SHIELD_BREAK_MIN_TICKS, MACE_SHIELD_BREAK_MAX_TICKS);
        changed |= intValue != this.maceShieldBreakMaxTicks;
        this.maceShieldBreakMaxTicks = intValue;
        if (this.maceShieldBreakMaxTicks < this.maceShieldBreakMinTicks) {
            this.maceShieldBreakMaxTicks = this.maceShieldBreakMinTicks;
            changed = true;
        }

        doubleValue = fixDouble(this.maceShieldBreakFallHalfDistance, MACE_FALL_HALF_MIN, MACE_FALL_HALF_MAX, 5.0);
        changed |= doubleValue != this.maceShieldBreakFallHalfDistance;
        this.maceShieldBreakFallHalfDistance = doubleValue;

        doubleValue = fixDouble(this.maceShieldBreakDurabilityWeight, MACE_DURABILITY_WEIGHT_MIN,
                MACE_DURABILITY_WEIGHT_MAX, 0.3);
        changed |= doubleValue != this.maceShieldBreakDurabilityWeight;
        this.maceShieldBreakDurabilityWeight = doubleValue;

        doubleValue = fixDouble(this.dummyAttackDamage, DUMMY_ATTACK_DAMAGE_MIN, DUMMY_ATTACK_DAMAGE_MAX, 4.0);
        changed |= doubleValue != this.dummyAttackDamage;
        this.dummyAttackDamage = doubleValue;

        intValue = ParryRules.clamp(this.dummyAttackCooldownTicks, DUMMY_ATTACK_COOLDOWN_MIN, DUMMY_ATTACK_COOLDOWN_MAX);
        changed |= intValue != this.dummyAttackCooldownTicks;
        this.dummyAttackCooldownTicks = intValue;

        doubleValue = fixDouble(this.dummyAggroRange, DUMMY_AGGRO_RANGE_MIN, DUMMY_AGGRO_RANGE_MAX, 16.0);
        changed |= doubleValue != this.dummyAggroRange;
        this.dummyAggroRange = doubleValue;

        doubleValue = fixDouble(this.soundVolume, SOUND_VOLUME_MIN, SOUND_VOLUME_MAX, 1.0);
        changed |= doubleValue != this.soundVolume;
        this.soundVolume = doubleValue;

        intValue = ParryRules.clamp(this.pingToleranceTicks, PING_TOLERANCE_MIN, PING_TOLERANCE_MAX);
        changed |= intValue != this.pingToleranceTicks;
        this.pingToleranceTicks = intValue;

        if (this.dummyDefaultDifficulty == null) {
            this.dummyDefaultDifficulty = DummyDifficulty.NORMAL;
            changed = true;
        }

        if (this.dummyDefaultMode == null) {
            this.dummyDefaultMode = DummyMode.BALANCED;
            changed = true;
        }

        return changed;
    }

    public ParryConfig copy() {
        ParryConfig copy = new ParryConfig();
        copy.parryEnabled = this.parryEnabled;
        copy.parryWindowTicks = this.parryWindowTicks;
        copy.projectileReflectionEnabled = this.projectileReflectionEnabled;
        copy.projectileSpeedMultiplier = this.projectileSpeedMultiplier;
        copy.arrowDamageBonus = this.arrowDamageBonus;
        copy.maxArrowBonus = this.maxArrowBonus;
        copy.normalBlockDamageReduction = this.normalBlockDamageReduction;
        copy.shieldSpamThreshold = this.shieldSpamThreshold;
        copy.shieldPenaltyMultiplier = this.shieldPenaltyMultiplier;
        copy.stunMultiplier = this.stunMultiplier;
        copy.minStunTicks = this.minStunTicks;
        copy.maxStunTicks = this.maxStunTicks;
        copy.shieldDisableMultiplier = this.shieldDisableMultiplier;
        copy.minShieldDisableTicks = this.minShieldDisableTicks;
        copy.maxShieldDisableTicks = this.maxShieldDisableTicks;
        copy.maceInteractionEnabled = this.maceInteractionEnabled;
        copy.maceKnockbackStrength = this.maceKnockbackStrength;
        copy.maceInterruptionTicks = this.maceInterruptionTicks;
        copy.maceShieldBreakEnabled = this.maceShieldBreakEnabled;
        copy.maceShieldBreakMinTicks = this.maceShieldBreakMinTicks;
        copy.maceShieldBreakMaxTicks = this.maceShieldBreakMaxTicks;
        copy.maceShieldBreakFallHalfDistance = this.maceShieldBreakFallHalfDistance;
        copy.maceShieldBreakDurabilityWeight = this.maceShieldBreakDurabilityWeight;
        copy.pingToleranceTicks = this.pingToleranceTicks;
        copy.shieldSpamWindowTicks = this.shieldSpamWindowTicks;
        copy.shieldSpamMinHoldTicks = this.shieldSpamMinHoldTicks;
        copy.feedbackMessagesEnabled = this.feedbackMessagesEnabled;
        copy.dummyDefaultDifficulty = this.dummyDefaultDifficulty;
        copy.stunEffectEnabled = this.stunEffectEnabled;
        copy.dummyAiEnabled = this.dummyAiEnabled;
        copy.dummyDefaultMode = this.dummyDefaultMode;
        copy.dummyAttackDamage = this.dummyAttackDamage;
        copy.dummyAttackCooldownTicks = this.dummyAttackCooldownTicks;
        copy.dummyAggroRange = this.dummyAggroRange;
        copy.combatSoundsEnabled = this.combatSoundsEnabled;
        copy.soundVolume = this.soundVolume;
        copy.parrySoundEnabled = this.parrySoundEnabled;
        copy.stunSoundEnabled = this.stunSoundEnabled;
        copy.shieldSpamSoundEnabled = this.shieldSpamSoundEnabled;
        copy.maceShieldBreakSoundEnabled = this.maceShieldBreakSoundEnabled;
        return copy;
    }

    public String toJson() {
        return GSON.toJson(this);
    }

    /**
     * Parses, validates and returns a config. Returns {@code null} when the JSON is not valid so
     * callers can fall back to defaults.
     */
    public static ParryConfig fromJson(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            ParryConfig parsed = GSON.fromJson(json, ParryConfig.class);
            if (parsed == null) {
                return null;
            }
            parsed.validate();
            return parsed;
        } catch (JsonParseException | NumberFormatException e) {
            return null;
        }
    }

    /** Non-finite values fall back to the default; finite values are clamped into [min, max]. */
    private static double fixDouble(double value, double min, double max, double fallback) {
        if (!Double.isFinite(value)) {
            return fallback;
        }
        return ParryRules.clamp(value, min, max);
    }
}
