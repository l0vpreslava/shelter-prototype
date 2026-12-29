package org.l0vpre.shelter;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BattleTest {
    @Test
    public void attacksStartAfterArrivalAndRepeatEachSecond() {
        Barricade barricade = new Barricade(100);
        Enemy enemy = new MeleeEnemy(900, 339, 15, 35);
        Battle battle = new Battle(barricade, 270, 210, 304);
        battle.addEnemy(enemy);

        battle.update(1.5f);
        assertEquals(100, barricade.getHp());
        battle.update(0.5f);
        assertEquals(80, barricade.getHp());
        battle.update(2);
        assertEquals(40, barricade.getHp());
    }

    @Test
    public void pistolSelectsClosestLivingTargetInRange() {
        Battle battle = new Battle(new Barricade(100), 270, 210, 304, null, TestFixtures.noCrit());
        Enemy outside = new MeleeEnemy(900, 304, 15, 0);
        Enemy farther = new MeleeEnemy(270, 500, 1000, 0);
        Enemy closer = new MeleeEnemy(270, 400, 1000, 0);
        battle.setWeapons(new Backpack());
        battle.addEnemy(outside);
        battle.addEnemy(farther);
        battle.addEnemy(closer);

        battle.update(0.1f);
        assertEquals(15, outside.getHp());
        assertEquals(1000, farther.getHp());
        assertEquals(840, closer.getHp());
        battle.update(0.5f);
        assertEquals(840, closer.getHp());
    }

    @Test
    public void switchesTargetAndCountsEachDeathOnce() {
        Battle battle = new Battle(new Barricade(100), 270, 210, 304, null, TestFixtures.noCrit());
        Enemy first = new MeleeEnemy(270, 400, 6, 0);
        Enemy second = new MeleeEnemy(270, 500, 6, 0);
        battle.setWeapons(new Backpack());
        battle.addEnemy(first);
        battle.addEnemy(second);

        battle.update(0.1f);
        assertEquals(1, battle.getKills());
        assertEquals(1, battle.getEnemies().size());
        battle.update(3.5f);
        assertEquals(2, battle.getKills());
        battle.update(2);
        assertEquals(2, battle.getKills());
        assertTrue(battle.getEnemies().isEmpty());
    }

    @Test
    public void defeatStopsCombatAndDeadEnemiesDoNotAttack() {
        Barricade barricade = new Barricade(2);
        Battle battle = new Battle(barricade, 270, 210, 304);
        Enemy dead = new MeleeEnemy(900, 304, 0, 0);
        Enemy attacker = new MeleeEnemy(900, 304, 15, 0);
        Enemy moving = new MeleeEnemy(900, 500, 15, 35);
        battle.addEnemy(dead);
        battle.addEnemy(attacker);
        battle.addEnemy(moving);

        battle.update(0.5f);
        assertEquals(2, barricade.getHp());
        assertFalse(battle.isGameOver());
        battle.update(0.5f);
        assertTrue(battle.isGameOver());
        float position = moving.getY();
        battle.update(10);
        assertEquals(position, moving.getY(), 0);
        assertEquals(0, barricade.getHp());
    }
}
