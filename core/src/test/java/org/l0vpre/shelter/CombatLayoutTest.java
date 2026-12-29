package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class CombatLayoutTest {
    @Test
    public void pistolStartsAfterApproachAcrossArenaHeightsAndSpawnWidth() {
        for (float height : new float[] {960, 1200, 1400}) {
            for (float x : new float[] {120, 270, 420}) {
                GameSession session = new GameSession();
                session.start();
                Battle battle = session.getBattle();
                battle.setWeapons(session.getBackpack());
                float spawnY = CombatLayout.spawnY(height);
                session.update(0, spawnY);
                Enemy enemy = new MeleeEnemy(x, spawnY, 100, 35);
                battle.addEnemy(enemy);
                while (enemy.getHp() == 100 && enemy.getY() > CombatLayout.STOP_Y) {
                    battle.update(1f / 60);
                }
                float fraction = (spawnY - enemy.getY()) / (spawnY - CombatLayout.STOP_Y);
                assertTrue("too early: " + height + ", " + x + ": " + fraction, fraction >= 0.10f);
                assertTrue("too late: " + height + ", " + x + ": " + fraction, fraction <= 0.25f);
            }
        }
    }

    @Test
    public void grenadeKeepsItsOwnRangeAndGeometryAgrees() {
        assertEquals(CombatLayout.BARRICADE_Y + CombatLayout.BARRICADE_HEIGHT
                + CombatLayout.ENEMY_SIZE / 2, CombatLayout.STOP_Y, 0);
        GameSession session = new GameSession();
        session.start();
        Battle battle = session.getBattle();
        ItemInstance pistol = session.getBackpack().itemAt(3, 3);
        ItemInstance grenade = new ItemInstance(Weapons.grenade(), 1);
        session.update(0, CombatLayout.spawnY(1400));
        assertTrue(battle.getRange(pistol) > battle.getRange(grenade));
        assertEquals(412.5f, battle.getRange(grenade), 0);
        assertTrue(session.getInventory().addFind(grenade));
        assertTrue(session.getInventory().toBackpack(grenade, 4, 3));
        battle.setWeapons(session.getBackpack());
        Enemy enemy = new MeleeEnemy(270, CombatLayout.HERO_Y + 500, 1000, 0);
        battle.addEnemy(enemy);
        battle.update(0.1f);
        assertEquals(840, enemy.getHp());
        assertTrue(battle.getCooldown(pistol) > 0);
        assertEquals(0, battle.getCooldown(grenade), 0);
    }

    @Test
    public void viewportChangePreservesRunAndEnemyState() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        Battle battle = session.getBattle();
        ItemInstance pistol = session.getBackpack().itemAt(3, 3);
        Enemy enemy = new MeleeEnemy(120, 800, 100, 0);
        battle.addEnemy(enemy);
        session.getBarricade().takeDamage(10);
        session.getProgress().rewardKill();
        double xp = session.getProgress().getXp();
        session.update(0, CombatLayout.spawnY(960));
        float previousRange = battle.getRange(pistol);
        session.update(0, CombatLayout.spawnY(1400));
        assertSame(battle, session.getBattle());
        assertSame(pistol, battle.getActiveWeapons().get(0));
        assertSame(enemy, battle.getEnemies().get(0));
        assertEquals(800, enemy.getY(), 0);
        assertEquals(100, enemy.getHp());
        assertEquals(990, session.getBarricade().getHp());
        assertEquals(xp, session.getProgress().getXp(), 0);
        assertTrue(battle.getRange(pistol) > previousRange);
    }
}
