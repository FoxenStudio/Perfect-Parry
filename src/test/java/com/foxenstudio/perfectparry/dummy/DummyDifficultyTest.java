package com.foxenstudio.perfectparry.dummy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DummyDifficultyTest {
    @Test
    void difficultyScalesTheStandardWindow() {
        assertEquals(16, DummyDifficulty.EASY.adjustWindow(8));
        assertEquals(8, DummyDifficulty.NORMAL.adjustWindow(8));
        assertEquals(4, DummyDifficulty.HARD.adjustWindow(8));

        assertEquals(2.0, DummyDifficulty.EASY.getWindowMultiplier());
        assertEquals(1.0, DummyDifficulty.NORMAL.getWindowMultiplier());
        assertEquals(0.5, DummyDifficulty.HARD.getWindowMultiplier());
    }

    @Test
    void adjustedWindowIsAlwaysAtLeastOneTick() {
        assertEquals(1, DummyDifficulty.HARD.adjustWindow(1));
        assertEquals(1, DummyDifficulty.HARD.adjustWindow(0));
        assertEquals(2, DummyDifficulty.EASY.adjustWindow(0));
        assertEquals(1, DummyDifficulty.NORMAL.adjustWindow(-4));
    }

    @Test
    void idsParseLeniently() {
        assertEquals(DummyDifficulty.EASY, DummyDifficulty.fromId("easy"));
        assertEquals(DummyDifficulty.EASY, DummyDifficulty.fromId(" EASY "));
        assertEquals(DummyDifficulty.NORMAL, DummyDifficulty.fromId("normal"));
        assertEquals(DummyDifficulty.HARD, DummyDifficulty.fromId("hard"));
        assertEquals(DummyDifficulty.NORMAL, DummyDifficulty.fromId("impossible"));
        assertEquals(DummyDifficulty.NORMAL, DummyDifficulty.fromId(null));
    }
}
