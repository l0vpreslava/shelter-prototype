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
        Battle battle = new Battle(new Barricade(100), 270, 210, 304, null, TestFixtures.noCrit());
        battle.setWeapons(inventory.getBackpack());
        Enemy target = new MeleeEnemy(270, 400, 1000, 0);
        Enemy near = new MeleeEnemy(300, 450, 1000, 0);
        Enemy far = new MeleeEnemy(400, 500, 1000, 0);
        battle.addEnemy(target);
        battle.addEnemy(near);
        battle.addEnemy(far);
        battle.update(0.1f);
        assertEquals(850, target.getHp());
        assertEquals(850, near.getHp());
        assertEquals(1000, far.getHp());
        assertEquals(70, battle.getShotRadius(), 0);
        battle.update(1);
        assertEquals(850, target.getHp());
        battle.update(3);
        assertEquals(700, target.getHp());
    }

    @Test
    public void rangeQualityAndBothCooldownsWorkTogether() {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance grenade = new ItemInstance(Weapons.grenade(), 2);
        assertTrue(inventory.addFind(grenade));
        assertTrue(inventory.toBackpack(grenade, 4, 3));
        Battle battle = new Battle(new Barricade(100), 270, 210, 304, null, TestFixtures.noCrit());
        battle.setWeapons(inventory.getBackpack());
        Enemy far = new MeleeEnemy(270, 630, 1000, 0);
        battle.addEnemy(far);
        battle.update(0.1f);
        assertEquals(840, far.getHp());
        Enemy close = new MeleeEnemy(270, 400, 1000, 0);
        battle.addEnemy(close);
        battle.update(0.1f);
        assertEquals(825, close.getHp());
        battle.update(1);
        assertEquals(825, close.getHp());
        battle.update(3);
        assertEquals(490, close.getHp());
        battle.update(0.1f);
        assertEquals(490, close.getHp());
    }
}
