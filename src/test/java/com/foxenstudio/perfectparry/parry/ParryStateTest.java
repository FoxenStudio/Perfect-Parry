package com.foxenstudio.perfectparry.parry;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParryStateTest {
    private static final int THRESHOLD = 5;
    private static final int WINDOW = 40;
    private static final int MIN_HOLD = 8;
    private static final int PENALTY = 50;

    @Test
    void parryIsOnlyPossibleInsideWindowAfterRaise() {
        ParryState state = new ParryState();
        assertFalse(state.canParry(100, 8));

        state.updateShieldUse(true, 100, THRESHOLD, WINDOW, MIN_HOLD, PENALTY);
        assertTrue(state.isUsingShield());
        assertEquals(100, state.getRaiseTick());

        assertTrue(state.canParry(100, 8));
        assertTrue(state.canParry(108, 8));
        assertFalse(state.canParry(109, 8));
        assertFalse(state.canParry(200, 8));
    }

    @Test
    void consumedParryBlocksFurtherParriesUntilShieldIsRaisedAgain() {
        ParryState state = new ParryState();
        state.updateShieldUse(true, 100, THRESHOLD, WINDOW, MIN_HOLD, PENALTY);
        assertTrue(state.canParry(102, 8));
        state.consumeParry();
        // Same tick and later ticks inside the window are ordinary blocks now.
        assertFalse(state.canParry(102, 8));
        assertFalse(state.canParry(103, 8));

        // Lower and raise again -> fresh window.
        state.updateShieldUse(false, 104, THRESHOLD, WINDOW, MIN_HOLD, PENALTY);
        state.updateShieldUse(true, 120, THRESHOLD, WINDOW, MIN_HOLD, PENALTY);
        assertTrue(state.canParry(121, 8));
        assertTrue(state.canParry(128, 8));
        assertFalse(state.canParry(129, 8));
    }

    @Test
    void spamPenaltyTriggersOnceAndDoesNotRetriggerWhileActive() {
        ParryState state = new ParryState();
        int triggered = 0;
        for (int i = 0; i < 5; i++) {
            long raise = i * 4L;
            state.updateShieldUse(true, raise, THRESHOLD, WINDOW, MIN_HOLD, PENALTY);
            triggered = state.updateShieldUse(false, raise + 2, THRESHOLD, WINDOW, MIN_HOLD, PENALTY);
        }
        // The fifth quick toggle is released at tick 18, so the penalty lasts until tick 68.
        assertEquals(PENALTY, triggered);
        assertTrue(state.isPenalized(22));
        assertTrue(state.isPenalized(67));
        assertFalse(state.isPenalized(68));

        // While penalized, extra quick toggles never return another penalty.
        for (int i = 0; i < 10; i++) {
            long raise = 30 + i * 3L;
            assertEquals(0, state.updateShieldUse(true, raise, THRESHOLD, WINDOW, MIN_HOLD, PENALTY));
            assertEquals(0, state.updateShieldUse(false, raise + 1, THRESHOLD, WINDOW, MIN_HOLD, PENALTY));
        }
    }

    @Test
    void penaltyDurationIsHalfVanillaByDefault() {
        ParryState state = new ParryState();
        int penalty = ParryRules.shieldPenaltyTicks(0.5);
        assertEquals(50, penalty);
        int triggered = 0;
        for (int i = 0; i < 5; i++) {
            long raise = i * 4L;
            state.updateShieldUse(true, raise, THRESHOLD, WINDOW, MIN_HOLD, penalty);
            triggered = state.updateShieldUse(false, raise + 2, THRESHOLD, WINDOW, MIN_HOLD, penalty);
        }
        assertEquals(50, triggered);
        assertEquals(18 + 50, state.getPenaltyUntil());
    }

    @Test
    void effectiveBlockResetsQuickToggleStreak() {
        ParryState state = new ParryState();
        for (int i = 0; i < 4; i++) {
            long raise = i * 4L;
            state.updateShieldUse(true, raise, THRESHOLD, WINDOW, MIN_HOLD, PENALTY);
            state.updateShieldUse(false, raise + 2, THRESHOLD, WINDOW, MIN_HOLD, PENALTY);
        }
        state.noteEffectiveBlock();
        state.updateShieldUse(true, 30, THRESHOLD, WINDOW, MIN_HOLD, PENALTY);
        assertEquals(0, state.updateShieldUse(false, 32, THRESHOLD, WINDOW, MIN_HOLD, PENALTY));
        assertFalse(state.isPenalized(32));
    }

    @Test
    void resetClearsEverything() {
        ParryState state = new ParryState();
        state.updateShieldUse(true, 10, THRESHOLD, WINDOW, MIN_HOLD, PENALTY);
        state.consumeParry();
        state.reset();
        assertFalse(state.isUsingShield());
        assertFalse(state.canParry(11, 8));
        assertFalse(state.isPenalized(11));
        assertEquals(0, state.getRecentQuickToggleCount());
    }
}
