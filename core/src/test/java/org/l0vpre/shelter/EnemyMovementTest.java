package org.l0vpre.shelter;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class EnemyMovementTest {
    private static final float STOP_Y = 280 + 48 / 2f;

    @Test
    public void equalTimeGivesEqualDistance() {
        Enemy smallSteps = new MeleeEnemy(270, 620, 15, 35);
        Enemy largeSteps = new MeleeEnemy(270, 620, 15, 35);

        for (int i = 0; i < 100; i++) {
            smallSteps.update(0.01f, STOP_Y);
        }
        for (int i = 0; i < 10; i++) {
            largeSteps.update(0.1f, STOP_Y);
        }

        assertEquals(585, smallSteps.getY(), 0.01f);
        assertEquals(largeSteps.getY(), smallSteps.getY(), 0.01f);
    }

    @Test
    public void stopsAtBarricadeAndStaysThere() {
        Enemy enemy = new MeleeEnemy(270, 620, 15, 35);

        enemy.update(100, STOP_Y);
        assertEquals(304, enemy.getY(), 0.001f);
        enemy.update(1, STOP_Y);
        assertEquals(304, enemy.getY(), 0.001f);
    }

    @Test
    public void deadEnemyDoesNotMove() {
        Enemy enemy = new MeleeEnemy(270, 620, 15, 35);
        enemy.takeDamage(15);

        enemy.update(1, STOP_Y);

        assertEquals(620, enemy.getY(), 0.001f);
    }
}
