package com.foxenstudio.perfectparry.penalty;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShieldSpamTrackerTest {
    private static final int THRESHOLD = 5;
    private static final int WINDOW = 40;
    private static final int MIN_HOLD = 8;

    private static void quickToggle(ShieldSpamTracker tracker, long raiseTick, long lowerTick) {
        tracker.onShieldRaised(raiseTick);
        tracker.onShieldLowered(lowerTick, THRESHOLD, WINDOW, MIN_HOLD);
    }

    @Test
    void fiveQuickTogglesTriggerPenalty() {
        ShieldSpamTracker tracker = new ShieldSpamTracker();
        for (int i = 0; i < 4; i++) {
            tracker.onShieldRaised(i * 5L);
            assertFalse(tracker.onShieldLowered(i * 5L + 2, THRESHOLD, WINDOW, MIN_HOLD));
        }
        tracker.onShieldRaised(20);
        assertTrue(tracker.onShieldLowered(22, THRESHOLD, WINDOW, MIN_HOLD));
        // Streak resets after the penalty.
        assertEquals(0, tracker.getRecentQuickToggleCount());
    }

    @Test
    void holdingShieldLongerThanMinHoldNeverCountsAsSpam() {
        ShieldSpamTracker tracker = new ShieldSpamTracker();
        for (int i = 0; i < 20; i++) {
            tracker.onShieldRaised(i * 20L);
            assertFalse(tracker.onShieldLowered(i * 20L + 15, THRESHOLD, WINDOW, MIN_HOLD));
        }
        assertEquals(0, tracker.getRecentQuickToggleCount());
    }

    @Test
    void holdExactlyMinHoldStillCountsAsQuick() {
        ShieldSpamTracker tracker = new ShieldSpamTracker();
        tracker.onShieldRaised(100);
        tracker.onShieldLowered(108, THRESHOLD, WINDOW, MIN_HOLD);
        assertEquals(1, tracker.getRecentQuickToggleCount());
    }

    @Test
    void oldTogglesExpireOutsideWindow() {
        ShieldSpamTracker tracker = new ShieldSpamTracker();
        // 4 quick toggles spread far apart (each 50 ticks apart) never trigger.
        for (int i = 0; i < 4; i++) {
            long raise = i * 50L;
            tracker.onShieldRaised(raise);
            assertFalse(tracker.onShieldLowered(raise + 2, THRESHOLD, WINDOW, MIN_HOLD));
        }
        // A long hold also prunes the old entries.
        tracker.onShieldRaised(200);
        tracker.onShieldLowered(260, THRESHOLD, WINDOW, MIN_HOLD);
        assertEquals(0, tracker.getRecentQuickToggleCount());
    }

    @Test
    void effectiveBlockClearsSpamStreak() {
        ShieldSpamTracker tracker = new ShieldSpamTracker();
        quickToggle(tracker, 0, 2);
        quickToggle(tracker, 5, 7);
        quickToggle(tracker, 10, 12);
        quickToggle(tracker, 15, 17);
        assertEquals(4, tracker.getRecentQuickToggleCount());
        tracker.noteEffectiveBlock();
        assertEquals(0, tracker.getRecentQuickToggleCount());
        quickToggle(tracker, 20, 22);
        assertEquals(1, tracker.getRecentQuickToggleCount());
    }

    @Test
    void loweringWithoutTrackedRaiseIsNotCountedAsSpam() {
        ShieldSpamTracker tracker = new ShieldSpamTracker();
        for (int i = 0; i < 10; i++) {
            assertFalse(tracker.onShieldLowered(i, THRESHOLD, WINDOW, MIN_HOLD));
        }
        assertEquals(0, tracker.getRecentQuickToggleCount());
    }

    @Test
    void zeroThresholdDisablesPenalty() {
        ShieldSpamTracker tracker = new ShieldSpamTracker();
        for (int i = 0; i < 10; i++) {
            tracker.onShieldRaised(i * 3L);
            assertFalse(tracker.onShieldLowered(i * 3L + 1, 0, WINDOW, MIN_HOLD));
        }
    }
}
