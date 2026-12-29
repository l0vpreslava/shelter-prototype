package org.l0vpre.shelter;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class EnemyTypesTest {
    @Test
    public void bothTypesStopAndAttackAtDifferentIntervals() {
        Barricade barricade = new Barricade(100);
        Battle battle = new Battle(barricade, 270, 210, 304);
        Enemy melee = new MeleeEnemy(900, 339);
        Enemy ranged = new RangedEnemy(900, 414);
        battle.addEnemy(melee);
        battle.addEnemy(ranged);

        battle.update(1);
        assertEquals(304, melee.getY(), 0.001f);
        assertEquals(384, ranged.getY(), 0.001f);
        assertEquals(100, barricade.getHp());
        battle.update(1);
        assertEquals(80, barricade.getHp());
        assertFalse(ranged.isShotVisible());
        battle.update(0.5f);
        assertEquals(60, barricade.getHp());
        assertTrue(ranged.isShotVisible());
    }

    @Test
    public void rangedEnemyCannotAttackWhileMovingOrDead() {
        Barricade barricade = new Barricade(100);
        Enemy enemy = new RangedEnemy(900, 500);
        Battle battle = new Battle(barricade, 270, 210, 304);
        battle.addEnemy(enemy);

        battle.update(2);
        assertEquals(100, barricade.getHp());
        enemy.takeDamage(12);
        battle.update(10);
        assertEquals(100, barricade.getHp());
        assertEquals(1, battle.getKills());
    }
}
