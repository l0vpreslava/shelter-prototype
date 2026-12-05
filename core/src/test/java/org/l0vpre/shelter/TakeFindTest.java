package org.l0vpre.shelter;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class TakeFindTest {
    @Test
    public void mergesOnePairAtATimeThroughGold() {
        Inventory inventory = TestFixtures.inventory();
        for (int quality = 1; quality <= 3; quality++) {
            ItemInstance find = new ItemInstance(Weapons.pistol(), quality);
            assertTrue(inventory.addFind(find));
            assertTrue(inventory.takeFind(find));
            assertEquals(quality + 1, inventory.getBackpack().itemAt(3, 3).getQuality());
        }
        ItemInstance gold = new ItemInstance(Weapons.pistol(), 4);
        assertTrue(inventory.addFind(gold));
        assertTrue(inventory.takeFind(gold));
        assertSame(gold, inventory.getBackpack().itemAt(3, 5));
        assertEquals(4, inventory.getBackpack().itemAt(3, 3).getQuality());
    }

    @Test
    public void choosesFirstPairAndDoesNotChain() {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance second = new ItemInstance(Weapons.pistol(), 1);
        ItemInstance blue = new ItemInstance(Weapons.pistol(), 2);
        assertTrue(inventory.addFind(second));
        assertTrue(inventory.toBackpack(second, 4, 3));
        assertTrue(inventory.addFind(blue));
        assertTrue(inventory.toBackpack(blue, 5, 3));
        ItemInstance incoming = new ItemInstance(Weapons.pistol(), 1);
        assertTrue(inventory.addFind(incoming));
        assertTrue(inventory.takeFind(incoming));
        assertEquals(2, inventory.getBackpack().itemAt(3, 3).getQuality());
        assertSame(second, inventory.getBackpack().itemAt(4, 3));
        assertSame(blue, inventory.getBackpack().itemAt(5, 3));
    }

    @Test
    public void differentFindsDoNotMergeWithEachOther() {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance first = new ItemInstance(Weapons.grenade(), 1);
        ItemInstance second = new ItemInstance(Weapons.grenade(), 1);
        assertTrue(inventory.addFind(first));
        assertTrue(inventory.addFind(second));
        assertTrue(inventory.takeFind(first));
        assertSame(first, inventory.getBackpack().itemAt(3, 5));
        assertSame(second, inventory.getFinds().get(0));
    }

    @Test
    public void mergesWhenAllOpenCellsAreOccupied() {
        Inventory inventory = TestFixtures.inventory();
        ItemDefinition filler = new ItemDefinition("Filler",
                Collections.singletonList(new Cell(0, 0)));
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                if (inventory.getBackpack().isOpen(row, column)
                        && inventory.getBackpack().itemAt(row, column) == null) {
                    ItemInstance item = new ItemInstance(filler, 1);
                    assertTrue(inventory.addFind(item));
                    assertTrue(inventory.toBackpack(item, row, column));
                }
            }
        }
        ItemInstance pistol = new ItemInstance(Weapons.pistol(), 1);
        assertTrue(inventory.addFind(pistol));
        assertFalse(inventory.autoPlace(pistol));
        assertTrue(inventory.takeFind(pistol));
        assertEquals(2, inventory.getBackpack().itemAt(3, 3).getQuality());
    }

    @Test
    public void mergesEvenWhenWeaponLimitReached() throws Exception {
        Inventory inventory = TestFixtures.inventory();
        Backpack backpack = inventory.getBackpack();
        Field field = Backpack.class.getDeclaredField("open");
        field.setAccessible(true);
        for (boolean[] row : (boolean[][]) field.get(backpack)) {
            Arrays.fill(row, true);
        }
        backpack.remove(backpack.itemAt(3, 3));
        ItemDefinition weapon = new ItemDefinition("tiny", "Tiny",
                Collections.singletonList(new Cell(0, 0)), true);
        for (int i = 0; i < 16; i++) {
            ItemInstance item = new ItemInstance(weapon, 1);
            assertTrue(inventory.addFind(item));
            assertTrue(inventory.toBackpack(item, i / 9, i % 9));
        }
        ItemInstance find = new ItemInstance(weapon, 1);
        assertTrue(inventory.addFind(find));
        assertTrue(inventory.takeFind(find));
        assertEquals(16, backpack.getWeaponCount());
        assertEquals(2, backpack.itemAt(0, 0).getQuality());
    }
}
