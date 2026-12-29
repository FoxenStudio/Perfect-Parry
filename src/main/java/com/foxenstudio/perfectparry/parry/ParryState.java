package com.foxenstudio.perfectparry.parry;

import com.foxenstudio.perfectparry.penalty.ShieldSpamTracker;

/**
 * Server-side shield tracking state for one parry participant (a player or the testing dummy).
 *
 * <p>The same state machine is used for players and the dummy, so both follow exactly the same
 * Perfect Parry rules.</p>
 */
public final class ParryState {
    private boolean usingShield;
    private long raiseTick;
    private boolean parryConsumed = true;
    private long penaltyUntil = Long.MIN_VALUE;
    private final ShieldSpamTracker spamTracker = new ShieldSpamTracker();

    public boolean isUsingShield() {
        return this.usingShield;
    }

    public long getRaiseTick() {
        return this.raiseTick;
    }

    public boolean isPenalized(long now) {
        return now < this.penaltyUntil;
    }

    public long getPenaltyUntil() {
        return this.penaltyUntil;
    }

    /**
     * A parry is possible while the shield is raised, the raise has not been consumed by an earlier
     * Perfect Parry, and the elapsed time is inside the allowed window.
     */
    public boolean canParry(long now, int allowedWindowTicks) {
        if (!this.usingShield || this.parryConsumed) {
            return false;
        }
        long elapsed = now - this.raiseTick;
        if (elapsed < 0 || elapsed > Integer.MAX_VALUE) {
            return false;
        }
        return ParryRules.isWithinWindow((int) elapsed, allowedWindowTicks);
    }

    /**
     * Marks that the current shield raise already produced its Perfect Parry. Every later hit until
     * the shield is lowered and raised again is an ordinary block. This guarantees that one parry
     * window can never produce multiple Perfect Parry outcomes.
     */
    public void consumeParry() {
        this.parryConsumed = true;
    }

    /**
     * Updates the shield use state for this tick.
     *
     * @return the penalty duration in ticks when a shield spam penalty was triggered by this
     *         update, otherwise 0
     */
    public int updateShieldUse(boolean usingNow, long now, int spamThreshold, int spamWindowTicks,
                               int spamMinHoldTicks, int penaltyTicks) {
        if (usingNow == this.usingShield) {
            return 0;
        }

        if (usingNow) {
            this.usingShield = true;
            this.raiseTick = now;
            this.parryConsumed = false;
            this.spamTracker.onShieldRaised(now);
            return 0;
        }

        this.usingShield = false;
        this.parryConsumed = true;

        // Never re-trigger (or extend) a penalty that is already active.
        if (isPenalized(now)) {
            return 0;
        }

        boolean triggered = this.spamTracker.onShieldLowered(now, spamThreshold, spamWindowTicks, spamMinHoldTicks);
        if (triggered && penaltyTicks > 0) {
            this.penaltyUntil = now + penaltyTicks;
            return penaltyTicks;
        }
        return 0;
    }

    /** Informs the spam tracker that the shield actually blocked a hit. */
    public void noteEffectiveBlock() {
        this.spamTracker.noteEffectiveBlock();
    }

    public int getRecentQuickToggleCount() {
        return this.spamTracker.getRecentQuickToggleCount();
    }

    /** Clears all temporary state (player death, respawn, disconnect). */
    public void reset() {
        this.usingShield = false;
        this.raiseTick = 0;
        this.parryConsumed = true;
        this.penaltyUntil = Long.MIN_VALUE;
        this.spamTracker.reset();
    }
}
