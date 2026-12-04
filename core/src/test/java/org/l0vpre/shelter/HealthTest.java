package org.l0vpre.shelter;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class HealthTest {
    @Test
    public void damageChangesOnlyTheTarget() {
        Enemy first = new MeleeEnemy(10, 20, 15, 35);
        Enemy second = new MeleeEnemy(30, 40, 15, 35);
        Barricade barricade = new Barricade(100);

        first.takeDamage(5);
        barricade.takeDamage(20);

        assertEquals(10, first.getHp());
        assertEquals(15, second.getHp());
        assertEquals(80, barricade.getHp());
    }

    @Test
    public void damageCannotReduceHealthBelowZero() {
        Enemy enemy = new MeleeEnemy(10, 20, 15, 35);
        Barricade barricade = new Barricade(100);

        enemy.takeDamage(100);
        barricade.takeDamage(200);

        assertEquals(0, enemy.getHp());
        assertEquals(0, barricade.getHp());
        assertThrows(IllegalArgumentException.class, () -> enemy.takeDamage(-1));
        assertThrows(IllegalArgumentException.class, () -> barricade.takeDamage(-1));
    }
}
