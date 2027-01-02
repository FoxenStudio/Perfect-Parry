package com.foxenstudio.perfectparry.dummy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DummyCombatRulesTest {
    @Test
    void shieldRulesFollowTheModeTable() {
        assertTrue(DummyCombatRules.shouldUseShield(DummyMode.DEFENSIVE, true));
        assertTrue(DummyCombatRules.shouldUseShield(DummyMode.BALANCED, true));
        assertFalse(DummyCombatRules.shouldUseShield(DummyMode.AGGRESSIVE, false));
        assertFalse(DummyCombatRules.shouldUseShield(DummyMode.PASSIVE, false));
        // Training uses a shield only in the defensive sub-mode.
        assertFalse(DummyCombatRules.shouldUseShield(DummyMode.TRAINING, true));
        assertTrue(DummyCombatRules.shouldUseShield(DummyMode.TRAINING, false));
        assertFalse(DummyCombatRules.shouldUseShield(null, false));
    }

    @Test
    void attackRulesFollowTheModeTable() {
        assertTrue(DummyCombatRules.shouldAttack(DummyMode.AGGRESSIVE));
        assertTrue(DummyCombatRules.shouldAttack(DummyMode.BALANCED));
        assertTrue(DummyCombatRules.shouldAttack(DummyMode.TRAINING));
        assertFalse(DummyCombatRules.shouldAttack(DummyMode.DEFENSIVE));
        assertFalse(DummyCombatRules.shouldAttack(DummyMode.PASSIVE));
        assertFalse(DummyCombatRules.shouldAttack(null));
    }

    @Test
    void moveRulesFollowTheModeTable() {
        assertTrue(DummyCombatRules.shouldMove(DummyMode.DEFENSIVE));
        assertTrue(DummyCombatRules.shouldMove(DummyMode.AGGRESSIVE));
        assertTrue(DummyCombatRules.shouldMove(DummyMode.BALANCED));
        assertTrue(DummyCombatRules.shouldMove(DummyMode.TRAINING));
        assertFalse(DummyCombatRules.shouldMove(DummyMode.PASSIVE));
        assertFalse(DummyCombatRules.shouldMove(null));
    }

    @Test
    void trainingNeverDealsDamage() {
        assertEquals(0.0F, DummyCombatRules.attackDamage(4.0, DummyDifficulty.EXPERT, true));
        assertEquals(0.0F, DummyCombatRules.attackDamage(4.0, DummyDifficulty.HARD, true));
    }

    @Test
    void attackDamageScalesWithDifficulty() {
        assertEquals(3.0F, DummyCombatRules.attackDamage(4.0, DummyDifficulty.EASY, false));
        assertEquals(4.0F, DummyCombatRules.attackDamage(4.0, DummyDifficulty.NORMAL, false));
        assertEquals(5.0F, DummyCombatRules.attackDamage(4.0, DummyDifficulty.HARD, false));
        assertEquals(6.0F, DummyCombatRules.attackDamage(4.0, DummyDifficulty.EXPERT, false));
    }

    @Test
    void attackDamageHandlesInvalidValues() {
        assertEquals(0.0F, DummyCombatRules.attackDamage(0.0, DummyDifficulty.NORMAL, false));
        assertEquals(0.0F, DummyCombatRules.attackDamage(-5.0, DummyDifficulty.NORMAL, false));
        assertEquals(0.0F, DummyCombatRules.attackDamage(Double.NaN, DummyDifficulty.NORMAL, false));
        assertEquals(0.0F, DummyCombatRules.attackDamage(Double.POSITIVE_INFINITY, DummyDifficulty.NORMAL, false));
        assertEquals(4.0F, DummyCombatRules.attackDamage(4.0, null, false));
        assertEquals(DummyCombatRules.MAX_ATTACK_DAMAGE,
                DummyCombatRules.attackDamage(100000.0, DummyDifficulty.EXPERT, false));
    }
}
