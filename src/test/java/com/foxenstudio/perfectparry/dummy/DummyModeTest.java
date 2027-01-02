package com.foxenstudio.perfectparry.dummy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DummyModeTest {
    @Test
    void modeIdsParseLeniently() {
        assertEquals(DummyMode.DEFENSIVE, DummyMode.fromId("defensive"));
        assertEquals(DummyMode.AGGRESSIVE, DummyMode.fromId(" aggressive "));
        assertEquals(DummyMode.BALANCED, DummyMode.fromId("balanced"));
        assertEquals(DummyMode.PASSIVE, DummyMode.fromId("passive"));
        assertEquals(DummyMode.TRAINING, DummyMode.fromId("training"));
        assertEquals(DummyMode.BALANCED, DummyMode.fromId("unknown"));
        assertEquals(DummyMode.BALANCED, DummyMode.fromId(null));
    }

    @Test
    void modeIdsAreLowercase() {
        assertEquals("defensive", DummyMode.DEFENSIVE.getId());
        assertEquals("aggressive", DummyMode.AGGRESSIVE.getId());
        assertEquals("balanced", DummyMode.BALANCED.getId());
        assertEquals("passive", DummyMode.PASSIVE.getId());
        assertEquals("training", DummyMode.TRAINING.getId());
    }
}
