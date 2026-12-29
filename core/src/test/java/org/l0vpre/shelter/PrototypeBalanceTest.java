package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class PrototypeBalanceTest {
    @Test
    public void evidenceAnchorsAndQualityValidation() {
        assertEquals(160f, PrototypeBalance.weaponDamage("bow", 3), 0.001f);
        assertEquals(170f, PrototypeBalance.weaponDamage("bow", 4), 0.001f);
        assertEquals(275f, PrototypeBalance.weaponDamage("sniper", 1), 0.001f);
        assertEquals(425f, PrototypeBalance.weaponDamage("sniper", 4), 0.001f);
        assertEquals(280f, PrototypeBalance.weaponDamage("grenade-launcher", 3), 0.001f);
        assertThrows(IllegalArgumentException.class, () -> PrototypeBalance.weaponDamage("bow", 0));
        assertThrows(IllegalArgumentException.class, () -> PrototypeBalance.weaponDamage("unknown", 1));
    }

    @Test
    public void experienceAndRefreshCostsGrowWithoutOverflow() {
        for (int level = 1; level < 29; level++) {
            assertTrue(PrototypeBalance.requiredXp(level + 1) > PrototypeBalance.requiredXp(level));
        }
        assertEquals(0, PrototypeBalance.requiredXp(30), 0);
        assertEquals(1000, PrototypeBalance.refreshCost(0));
        assertEquals(1500, PrototypeBalance.refreshCost(1));
        assertEquals(Integer.MAX_VALUE, PrototypeBalance.refreshCost(1000));
        assertThrows(IllegalArgumentException.class, () -> PrototypeBalance.refreshCost(-1));
    }

    @Test
    public void bossesAreScheduledAtTensAndFinalWave() {
        assertFalse(PrototypeWaves.isBossWave(9));
        assertTrue(PrototypeWaves.isBossWave(10));
        assertTrue(PrototypeWaves.isBossWave(99));
        assertEquals(3 * PrototypeWaves.forWave(10).meleeHp(), PrototypeWaves.bossHp(10));
    }
}
