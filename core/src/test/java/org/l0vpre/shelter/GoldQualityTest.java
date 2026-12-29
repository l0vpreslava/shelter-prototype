package org.l0vpre.shelter;

import org.junit.Test;

import static org.junit.Assert.*;

public class GoldQualityTest {
    @Test
    public void purpleMergesIntoGoldAndGoldIsFinal() {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance first = new ItemInstance(Weapons.pistol(), 3);
        ItemInstance second = new ItemInstance(Weapons.pistol(), 3);
        assertTrue(inventory.addFind(first));
        assertTrue(inventory.addFind(second));
        assertTrue(inventory.merge(first, second));

        ItemInstance gold = inventory.getFinds().get(0);
        assertEquals(4, gold.getQuality());
        assertEquals(1, inventory.getFinds().size());
        ItemInstance anotherGold = new ItemInstance(Weapons.pistol(), 4);
        assertTrue(inventory.addFind(anotherGold));
        assertFalse(inventory.merge(anotherGold, gold));
        assertSame(gold, inventory.getFinds().get(0));
        assertSame(anotherGold, inventory.getFinds().get(1));
    }

    @Test
    public void goldAndPurpleUseTheirDistinctCatalogDamage() {
        assertEquals(740, remainingHpAfterShot(3));
        assertEquals(690, remainingHpAfterShot(4));
    }

    private int remainingHpAfterShot(int quality) {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance initial = inventory.getBackpack().itemAt(3, 3);
        inventory.leaveHere(initial);
        ItemInstance weapon = new ItemInstance(Weapons.pistol(), quality);
        inventory.addFind(weapon);
        inventory.toBackpack(weapon, 3, 3);
        Battle battle = new Battle(new Barricade(100), 270, 210, 304, null, TestFixtures.noCrit());
        battle.setWeapons(inventory.getBackpack());
        Enemy target = new MeleeEnemy(270, 400, 1000, 0);
        battle.addEnemy(target);
        battle.update(0.1f);
        return target.getHp();
    }
}
