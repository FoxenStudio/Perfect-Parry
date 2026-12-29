package com.foxenstudio.perfectparry.penalty;

import java.util.ArrayList;
import java.util.List;

/**
 * Detects excessive shield activation spam.
 *
 * <p>A shield release counts as a "quick toggle" only when the shield was held for at most
 * {@code minHoldTicks} ticks and the release happens within {@code windowTicks} of the previous
 * counted quick toggles. Holding the shield for a normal duration never counts, and a shield that
 * actually blocked an attack clears the streak (see {@link #noteEffectiveBlock()}).</p>
 */
public final class ShieldSpamTracker {
    private final List<Long> recentQuickToggles = new ArrayList<>();
    private long lastRaiseTick = Long.MIN_VALUE;
    private boolean raiseTracked = false;

    public void onShieldRaised(long now) {
        this.lastRaiseTick = now;
        this.raiseTracked = true;
    }

    /**
     * Records that the shield was lowered.
     *
     * @return {@code true} when the spam threshold is reached and a penalty should start
     */
    public boolean onShieldLowered(long now, int threshold, int windowTicks, int minHoldTicks) {
        long heldTicks = this.raiseTracked ? now - this.lastRaiseTick : Long.MAX_VALUE;
        this.raiseTracked = false;
        if (heldTicks < 0) {
            heldTicks = 0;
        }

        prune(now, Math.max(1, windowTicks));

        if (heldTicks > Math.max(0, minHoldTicks)) {
            // Deliberate shield use: not spam.
            return false;
        }

        this.recentQuickToggles.add(now);
        if (threshold > 0 && this.recentQuickToggles.size() >= threshold) {
            this.recentQuickToggles.clear();
            return true;
        }
        return false;
    }

    /** A shield that actually blocked an attack is normal defensive gameplay, not spam. */
    public void noteEffectiveBlock() {
        this.recentQuickToggles.clear();
    }

    public int getRecentQuickToggleCount() {
        return this.recentQuickToggles.size();
    }

    public void reset() {
        this.recentQuickToggles.clear();
        this.raiseTracked = false;
        this.lastRaiseTick = Long.MIN_VALUE;
    }

    private void prune(long now, int windowTicks) {
        this.recentQuickToggles.removeIf(tick -> now - tick > windowTicks);
    }
}
