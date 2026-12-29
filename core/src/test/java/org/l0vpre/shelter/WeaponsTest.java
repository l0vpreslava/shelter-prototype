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
        Battle battle = new Battle(new Barricade(100), 270, 210, 304, null, TestFixtures.noCrit());
        battle.setWeapons(inventory.getBackpack());
        Enemy enemy = new MeleeEnemy(270, 400, 1000, 0);
        battle.addEnemy(enemy);
        battle.update(0.1f);
        assertEquals(680, enemy.getHp());
        assertTrue(inventory.leaveHere(second));
        battle.setWeapons(inventory.getBackpack());
        battle.update(3.5f);
        assertEquals(520, enemy.getHp());
    }

    @Test
    public void cooldownBelongsToEachItemAndKillsCountOnce() {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance first = inventory.getBackpack().itemAt(3, 3);
        ItemInstance second = new ItemInstance(first.getDefinition(), 1);
        Battle battle = new Battle(new Barricade(100), 270, 210, 304, null, TestFixtures.noCrit());
        battle.setWeapons(inventory.getBackpack());
        Enemy enemy = new MeleeEnemy(270, 400, 320, 0);
        battle.addEnemy(enemy);
        battle.update(0.1f);
        assertEquals(160, enemy.getHp());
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
