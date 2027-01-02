package com.foxenstudio.perfectparry.dummy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DummyDifficultyTest {
    @Test
    void difficultyScalesTheStandardWindow() {
        assertEquals(16, DummyDifficulty.EASY.adjustWindow(8));
        assertEquals(8, DummyDifficulty.NORMAL.adjustWindow(8));
        assertEquals(4, DummyDifficulty.HARD.adjustWindow(8));
        assertEquals(3, DummyDifficulty.EXPERT.adjustWindow(8));

        assertEquals(2.0, DummyDifficulty.EASY.getWindowMultiplier());
        assertEquals(1.0, DummyDifficulty.NORMAL.getWindowMultiplier());
        assertEquals(0.5, DummyDifficulty.HARD.getWindowMultiplier());
        assertEquals(0.4, DummyDifficulty.EXPERT.getWindowMultiplier());
    }

    @Test
    void adjustedWindowIsAlwaysAtLeastOneTick() {
        assertEquals(1, DummyDifficulty.HARD.adjustWindow(1));
        assertEquals(1, DummyDifficulty.HARD.adjustWindow(0));
        assertEquals(2, DummyDifficulty.EASY.adjustWindow(0));
        assertEquals(1, DummyDifficulty.NORMAL.adjustWindow(-4));
        assertEquals(1, DummyDifficulty.EXPERT.adjustWindow(1));
    }

    @Test
    void difficultyScalesAttackDamage() {
        assertEquals(0.75, DummyDifficulty.EASY.getDamageMultiplier());
        assertEquals(1.0, DummyDifficulty.NORMAL.getDamageMultiplier());
        assertEquals(1.25, DummyDifficulty.HARD.getDamageMultiplier());
        assertEquals(1.5, DummyDifficulty.EXPERT.getDamageMultiplier());
        assertTrue(DummyDifficulty.EASY.getDamageMultiplier() < DummyDifficulty.EXPERT.getDamageMultiplier());
    }

    @Test
    void idsParseLeniently() {
        assertEquals(DummyDifficulty.EASY, DummyDifficulty.fromId("easy"));
        assertEquals(DummyDifficulty.EASY, DummyDifficulty.fromId(" EASY "));
        assertEquals(DummyDifficulty.NORMAL, DummyDifficulty.fromId("normal"));
        assertEquals(DummyDifficulty.HARD, DummyDifficulty.fromId("hard"));
        assertEquals(DummyDifficulty.EXPERT, DummyDifficulty.fromId("expert"));
        assertEquals(DummyDifficulty.NORMAL, DummyDifficulty.fromId("impossible"));
        assertEquals(DummyDifficulty.NORMAL, DummyDifficulty.fromId(null));
    }
}
