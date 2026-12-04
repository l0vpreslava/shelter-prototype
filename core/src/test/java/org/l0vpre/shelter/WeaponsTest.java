package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class WeaponsTest {
    @Test
    public void twoWeaponsFireAndFindsDoNot() {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance first = inventory.getBackpack().itemAt(3, 3);
        ItemInstance second = new ItemInstance(first.getDefinition(), 1);
        assertTrue(inventory.addFind(second));
        assertTrue(inventory.toBackpack(second, 4, 3));
        Battle battle = new Battle(new Barricade(100), 270, 210, 304);
        battle.setWeapons(inventory.getBackpack());
        Enemy enemy = new MeleeEnemy(270, 400, 30, 0);
        battle.addEnemy(enemy);
        battle.update(0.1f);
        assertEquals(18, enemy.getHp());
        assertTrue(inventory.leaveHere(second));
        battle.setWeapons(inventory.getBackpack());
        battle.update(1);
        assertEquals(12, enemy.getHp());
    }

    @Test
    public void cooldownBelongsToEachItemAndKillsCountOnce() {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance first = inventory.getBackpack().itemAt(3, 3);
        ItemInstance second = new ItemInstance(first.getDefinition(), 1);
        Battle battle = new Battle(new Barricade(100), 270, 210, 304);
        battle.setWeapons(inventory.getBackpack());
        Enemy enemy = new MeleeEnemy(270, 400, 12, 0);
        battle.addEnemy(enemy);
        battle.update(0.1f);
        assertEquals(6, enemy.getHp());
        assertTrue(inventory.addFind(second));
        assertTrue(inventory.toBackpack(second, 4, 3));
        battle.setWeapons(inventory.getBackpack());
        battle.update(0.1f);
        assertEquals(1, battle.getKills());
        battle.update(2);
        assertEquals(1, battle.getKills());
    }

    @Test
    public void noWeaponBlocksResume() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        ItemInstance pistol = session.getBackpack().itemAt(3, 3);
        assertTrue(session.getInventory().leaveHere(pistol));
        assertFalse(session.startWave());
        assertEquals(GameSession.State.PREPARING, session.getState());
        assertTrue(session.getInventory().toBackpack(pistol, 3, 3));
        assertTrue(session.startWave());
    }
}
