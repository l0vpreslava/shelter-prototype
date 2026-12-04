package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class AreaAttackTest {
    @Test
    public void grenadeHitsTargetAndNearbyOnceButNotDistant() {
        Inventory inventory = TestFixtures.inventory();
        assertTrue(inventory.leaveHere(inventory.getBackpack().itemAt(3, 3)));
        ItemInstance grenade = new ItemInstance(Weapons.grenade(), 1);
        assertTrue(inventory.addFind(grenade));
        assertTrue(inventory.toBackpack(grenade, 3, 3));
        Battle battle = new Battle(new Barricade(100), 270, 210, 304);
        battle.setWeapons(inventory.getBackpack());
        Enemy target = new MeleeEnemy(270, 400, 30, 0);
        Enemy near = new MeleeEnemy(300, 450, 30, 0);
        Enemy far = new MeleeEnemy(400, 500, 30, 0);
        battle.addEnemy(target);
        battle.addEnemy(near);
        battle.addEnemy(far);
        battle.update(0.1f);
        assertEquals(21, target.getHp());
        assertEquals(21, near.getHp());
        assertEquals(30, far.getHp());
        assertEquals(70, battle.getShotRadius(), 0);
        battle.update(1);
        assertEquals(21, target.getHp());
        battle.update(2);
        assertEquals(12, target.getHp());
    }

    @Test
    public void rangeQualityAndBothCooldownsWorkTogether() {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance grenade = new ItemInstance(Weapons.grenade(), 2);
        assertTrue(inventory.addFind(grenade));
        assertTrue(inventory.toBackpack(grenade, 4, 3));
        Battle battle = new Battle(new Barricade(100), 270, 210, 304);
        battle.setWeapons(inventory.getBackpack());
        Enemy far = new MeleeEnemy(270, 630, 30, 0);
        battle.addEnemy(far);
        battle.update(0.1f);
        assertEquals(24, far.getHp());
        Enemy close = new MeleeEnemy(270, 400, 30, 0);
        battle.addEnemy(close);
        battle.update(0.1f);
        assertEquals(17, close.getHp());
        battle.update(1);
        assertEquals(11, close.getHp());
        battle.update(2);
        assertEquals(1, battle.getKills());
        battle.update(0.1f);
        assertEquals(1, battle.getKills());
    }
}
