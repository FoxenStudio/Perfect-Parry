package com.foxenstudio.perfectparry.dummy;

/**
 * Pure decision rules for the testing dummy's combat modes. No Minecraft dependencies, so they can
 * be unit tested directly.
 */
public final class DummyCombatRules {
    /** Upper bound for a computed dummy attack damage value. */
    public static final float MAX_ATTACK_DAMAGE = 1000.0F;

    private DummyCombatRules() {
    }

    /** {@code true} when the dummy's mode allows it to raise its shield and parry. */
    public static boolean shouldUseShield(DummyMode mode, boolean trainingAggressive) {
        if (mode == null) {
            return false;
        }
        return mode == DummyMode.DEFENSIVE
                || mode == DummyMode.BALANCED
                || (mode == DummyMode.TRAINING && !trainingAggressive);
    }

    /** {@code true} when the dummy's mode lets it swing at a target. */
    public static boolean shouldAttack(DummyMode mode) {
        if (mode == null) {
            return false;
        }
        return mode == DummyMode.AGGRESSIVE || mode == DummyMode.BALANCED || mode == DummyMode.TRAINING;
    }

    /** {@code true} when the dummy's mode lets it move toward a target. */
    public static boolean shouldMove(DummyMode mode) {
        return mode != null && mode != DummyMode.PASSIVE;
    }

    /**
     * Computes the damage of one dummy attack. Training mode always returns 0. Non-training damage
     * is {@code configuredDamage × difficulty.getDamageMultiplier()}, clamped to a finite range.
     */
    public static float attackDamage(double configuredDamage, DummyDifficulty difficulty, boolean training) {
        if (training) {
            return 0.0F;
        }
        if (!Double.isFinite(configuredDamage) || configuredDamage <= 0.0) {
            return 0.0F;
        }
        double multiplier = difficulty == null ? 1.0 : difficulty.getDamageMultiplier();
        double result = configuredDamage * multiplier;
        if (!Double.isFinite(result) || result <= 0.0) {
            return 0.0F;
        }
        return (float) Math.min(result, MAX_ATTACK_DAMAGE);
    }
}
