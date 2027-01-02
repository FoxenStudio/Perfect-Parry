package com.foxenstudio.perfectparry.parry;

/**
 * Pure gameplay calculations for Perfect Parry.
 *
 * <p>This class has no Minecraft dependencies so every rule can be unit tested directly.</p>
 */
public final class ParryRules {
    /** Vanilla axe-induced shield disable duration in ticks (5 seconds). */
    public static final int VANILLA_AXE_DISABLE_TICKS = 100;
    /** Every 50 ms of ping grants one extra tick of timing tolerance (up to the configured maximum). */
    public static final int PING_STEP_MS = 50;
    /** Lower bound for the speed of a reflected arrow. */
    public static final double REFLECTED_SPEED_MIN = 0.1;
    /** Upper bound for the speed of a reflected arrow. */
    public static final double REFLECTED_SPEED_MAX = 10.0;

    private ParryRules() {
    }

    /** {@code true} when {@code elapsedTicks} since the shield was raised is inside the parry window. */
    public static boolean isWithinWindow(int elapsedTicks, int windowTicks) {
        return elapsedTicks >= 0 && elapsedTicks <= Math.max(0, windowTicks);
    }

    /** Extra ticks granted for network latency: {@code min(maxToleranceTicks, pingMs / 50)}. */
    public static int pingToleranceBonus(int pingMs, int maxToleranceTicks) {
        if (maxToleranceTicks <= 0 || pingMs <= 0) {
            return 0;
        }
        return Math.min(maxToleranceTicks, pingMs / PING_STEP_MS);
    }

    /** Allowed parry window for a player: base window plus a bounded latency tolerance. */
    public static int playerAllowedWindow(int windowTicks, int pingMs, int pingToleranceTicks) {
        return Math.max(0, windowTicks) + pingToleranceBonus(pingMs, pingToleranceTicks);
    }

    /**
     * Stun duration in ticks: {@code clamp(round(incomingDamage * stunMultiplier), minTicks, maxTicks)}.
     *
     * @return 0 when the multiplier is 0 (stun disabled) or the incoming damage is not positive
     */
    public static int stunTicks(float incomingDamage, double stunMultiplier, int minTicks, int maxTicks) {
        if (incomingDamage <= 0.0F || stunMultiplier <= 0.0 || !Double.isFinite(stunMultiplier)) {
            return 0;
        }
        int min = Math.max(0, minTicks);
        int max = Math.max(min, maxTicks);
        if (max == 0) {
            return 0;
        }
        long raw = Math.round((double) incomingDamage * stunMultiplier);
        return (int) Math.max(min, Math.min(max, raw));
    }

    /**
     * Shield disable duration after a parried melee hit: scales with the incoming damage and is
     * clamped to the configured minimum and maximum ticks. {@code 0} disables the shield disable.
     */
    public static int shieldDisableTicks(float incomingDamage, double multiplier, int minTicks, int maxTicks) {
        return stunTicks(incomingDamage, multiplier, minTicks, maxTicks);
    }

    /**
     * Mace shield-break duration in ticks, computed from the attacker's fall distance and the
     * defender's remaining shield durability.
     *
     * <p><b>Model.</b> Two normalized factors in [0, 1] are combined:</p>
     * <ul>
     *     <li><i>Fall factor</i> {@code F = min(1, d / (2h))}: a linear ramp with saturation, where
     *     {@code h} is the half-distance (config {@code maceShieldBreakFallHalfDistance}, default
     *     5 blocks). It is 0 with no fall, 0.5 after falling {@code h} blocks, and reaches its
     *     maximum 1 at {@code 2h} (10 blocks by default), so very high falls cannot produce
     *     unbounded durations. The saturation point is tied to {@code h} (no extra constant): the
     *     full fall influence is reached at twice the half-distance, a fall that already causes
     *     serious fall damage.</li>
     *     <li><i>Durability factor</i> {@code D = 1 - remaining / max}: a fully repaired shield gives 0,
     *     a nearly broken shield gives close to 1. A weaker shield is disabled longer.</li>
     * </ul>
     * <p>The weighted sum {@code E = (1 - w) * F + w * D}, where {@code w} is the configured
     * durability weight (default 0.3), is mapped linearly onto the duration range:
     * {@code ticks = round(min + (max - min) * E)} and clamped to {@code [min, max]}.
     * With the defaults (min 40 = 2 s, max 160 = 8 s, h = 5, w = 0.3) a fall of 0 on a fresh shield
     * gives exactly 2 s, a 10-block fall on a fresh shield gives 6.2 s (124 ticks), the same fall on
     * a half-durability shield gives 7.1 s (142 ticks), and a saturated fall on a broken shield
     * reaches exactly 8 s (160 ticks).</p>
     *
     * @param fallDistance     attacker fall distance in blocks (negative/non-finite = 0)
     * @param remainingDurability remaining shield durability (clamped to [0, maxDurability])
     * @param maxDurability    shield maximum durability (non-positive = unknown, durability factor 0)
     * @param minTicks         minimum duration in ticks (config default 40 = 2 s)
     * @param maxTicks         maximum duration in ticks (config default 160 = 8 s)
     * @param fallHalfDistance fall distance at which the fall factor reaches 0.5
     * @param durabilityWeight weight of the durability factor in [0, 1] (default 0.3)
     */
    public static int maceShieldBreakTicks(float fallDistance, float remainingDurability, float maxDurability,
                                           int minTicks, int maxTicks, double fallHalfDistance,
                                           double durabilityWeight) {
        int min = Math.max(0, minTicks);
        int max = Math.max(min, maxTicks);
        if (max == min) {
            return min;
        }

        double fall = (Float.isFinite(fallDistance) && fallDistance > 0.0F) ? fallDistance : 0.0;
        double half = (Double.isFinite(fallHalfDistance) && fallHalfDistance > 0.0) ? fallHalfDistance : 5.0;
        double fallFactor = clamp(fall / (2.0 * half), 0.0, 1.0);

        double durabilityFactor = 0.0;
        if (Float.isFinite(remainingDurability) && Float.isFinite(maxDurability) && maxDurability > 0.0F) {
            double remaining = clamp(remainingDurability, 0.0, maxDurability);
            durabilityFactor = 1.0 - remaining / maxDurability;
        }

        double weight = Double.isFinite(durabilityWeight) ? clamp(durabilityWeight, 0.0, 1.0) : 0.3;
        double combined = clamp((1.0 - weight) * fallFactor + weight * durabilityFactor, 0.0, 1.0);
        long ticks = Math.round(min + (double) (max - min) * combined);
        return (int) clamp(ticks, min, max);
    }

    /** Shield penalty duration in ticks: vanilla axe disable duration times the configured multiplier. */
    public static int shieldPenaltyTicks(double penaltyMultiplier) {
        if (penaltyMultiplier <= 0.0 || !Double.isFinite(penaltyMultiplier)) {
            return 0;
        }
        return (int) Math.round(VANILLA_AXE_DISABLE_TICKS * penaltyMultiplier);
    }

    /**
     * Returns the accumulated arrow bonus after one more successful Perfect Parry.
     *
     * <p>Each parry adds {@code bonusPerParry}, but the accumulated bonus never exceeds {@code maxBonus}.</p>
     */
    public static double accumulateArrowBonus(double currentBonus, double bonusPerParry, double maxBonus) {
        double cap = Math.max(0.0, maxBonus);
        double current = clamp(currentBonus, 0.0, cap);
        double add = Math.min(Math.max(0.0, bonusPerParry), cap - current);
        return Math.min(cap, current + add);
    }

    /**
     * Speed of a reflected arrow: the original speed times the configured speed multiplier, clamped.
     *
     * <p>The default multiplier is {@code 1.0}, so the arrow keeps its original speed. The Perfect
     * Parry damage bonus is never applied here; it is added to damage by
     * {@link #applyArrowDamageBonus(float, double)}.</p>
     */
    public static double reflectedArrowSpeed(double originalSpeed, double speedMultiplier) {
        double baseSpeed = originalSpeed > 0.05 ? originalSpeed : 0.5;
        double multiplier = Double.isFinite(speedMultiplier) ? Math.max(0.0, speedMultiplier) : 1.0;
        return clamp(baseSpeed * multiplier, REFLECTED_SPEED_MIN, REFLECTED_SPEED_MAX);
    }

    /**
     * Final damage of an arrow hit: the flat accumulated Perfect Parry bonus is added to the base
     * damage for the arrow's current speed. The bonus never changes the arrow speed.
     */
    public static float applyArrowDamageBonus(float baseDamage, double accumulatedBonus) {
        if (accumulatedBonus <= 0.0 || !Double.isFinite(accumulatedBonus)) {
            return baseDamage;
        }
        return baseDamage + (float) accumulatedBonus;
    }

    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
