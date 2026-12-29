package org.l0vpre.shelter;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class WeaponLimitTest {
    @Test
    public void limitCountsCopiesButAllowsMovementAndMerge() throws Exception {
        Inventory inventory = TestFixtures.inventory();
        Backpack backpack = inventory.getBackpack();
        Field field = Backpack.class.getDeclaredField("open");
        field.setAccessible(true);
        boolean[][] open = (boolean[][]) field.get(backpack);
        for (boolean[] row : open) {
            Arrays.fill(row, true);
        }
        backpack.remove(backpack.itemAt(3, 3));
        ItemDefinition weapon = new ItemDefinition("test", "Test",
                Collections.singletonList(new Cell(0, 0)), true);
        ItemInstance first = null;
        for (int i = 0; i < 16; i++) {
            ItemInstance item = new ItemInstance(weapon, 1);
            if (i == 0) {
                first = item;
            }
            assertTrue(inventory.addFind(item));
            assertTrue(inventory.toBackpack(item, i / 9, i % 9));
        }
        assertEquals(16, backpack.getWeaponCount());
        ItemInstance extra = new ItemInstance(weapon, 1);
        assertTrue(inventory.addFind(extra));
        assertFalse(inventory.toBackpack(extra, 2, 0));
        assertFalse(inventory.autoPlace(extra));
        assertFalse(inventory.canDrop(extra, 2, 0));
        assertTrue(inventory.toBackpack(first, 2, 0));
        ItemDefinition nonWeapon = new ItemDefinition("Other",
                Collections.singletonList(new Cell(0, 0)));
        ItemInstance other = new ItemInstance(nonWeapon, 1);
        assertTrue(inventory.addFind(other));
        assertTrue(inventory.toBackpack(other, 2, 1));
        assertEquals(16, backpack.getWeaponCount());
        assertTrue(inventory.merge(extra, first));
        assertEquals(16, backpack.getWeaponCount());
        assertEquals(2, backpack.itemAt(2, 0).getQuality());
    }

    @Test
    public void activeWeaponCooldownsAreIndependentAndReadOnly() {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance pistol = inventory.getBackpack().itemAt(3, 3);
        Battle battle = new Battle(new Barricade(100), 270, 210, 304, null, TestFixtures.noCrit());
        battle.setWeapons(inventory.getBackpack());
        battle.addEnemy(new MeleeEnemy(270, 400, 1000, 0));
        battle.update(0.1f);
        assertEquals(3.5f, battle.getCooldown(pistol), 0.001f);
        ItemInstance grenade = new ItemInstance(Weapons.grenade(), 1);
        assertTrue(inventory.addFind(grenade));
        assertTrue(inventory.toBackpack(grenade, 4, 3));
        battle.setWeapons(inventory.getBackpack());
        assertEquals(0, battle.getCooldown(grenade), 0);
        battle.update(0.1f);
        assertEquals(3.4f, battle.getCooldown(pistol), 0.001f);
        assertEquals(4, battle.getCooldown(grenade), 0.001f);
        assertThrows(UnsupportedOperationException.class, () -> battle.getActiveWeapons().clear());
    }
}
