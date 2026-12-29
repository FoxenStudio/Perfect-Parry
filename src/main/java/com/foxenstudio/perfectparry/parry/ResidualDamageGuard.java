package com.foxenstudio.perfectparry.parry;

/**
 * Thread-local guard used when Perfect Parry has to apply the unblocked part of an ordinary
 * projectile block (only when "normal block damage reduction" is configured below 100%).
 *
 * <p>While the guard is active, the damage listener ignores the nested damage call and vanilla
 * shield blocking is bypassed for that single call, so the reduced damage can be applied through the
 * normal damage pipeline without recursion.</p>
 */
public final class ResidualDamageGuard {
    private static final ThreadLocal<Boolean> BYPASSING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private ResidualDamageGuard() {
    }

    public static boolean isBypassing() {
        return BYPASSING.get();
    }

    public static void setBypassing(boolean bypassing) {
        BYPASSING.set(bypassing);
    }
}
