package org.l0vpre.shelter;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.*;

public class BowInventoryTest {
    private Inventory openInventory() {
        Inventory inventory = new Inventory();
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                inventory.getBackpack().openCell(row, column);
            }
        }
        return inventory;
    }

    @Test
    public void tShapeOccupiesOnlyFiveCellsAndCentersByBounds() {
        Inventory inventory = openInventory();
        ItemInstance bow = new ItemInstance(Weapons.bow(), 1);
        assertEquals(List.of(new Cell(0, 0), new Cell(0, 1), new Cell(0, 2),
                new Cell(1, 1), new Cell(2, 1)), bow.getDefinition().getCells());
        assertEquals(new Cell(0, 0), ItemGeometry.centeredAnchor(bow, 1.5f, 1.5f));
        assertTrue(inventory.addFind(bow));
        assertTrue(inventory.toBackpack(bow, 0, 0));
        ItemDefinition filler = new ItemDefinition("Filler", Collections.singletonList(new Cell(0, 0)));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                ItemInstance item = new ItemInstance(filler, 1);
                assertTrue(inventory.addFind(item));
                boolean occupied = row == 0 || column == 1;
                assertEquals(!occupied, inventory.toBackpack(item, row, column));
                inventory.discardFinds();
            }
        }
    }

    @Test
    public void autoPlacementPreservesExistingObjectsAndMergeRequiresMatchingQuality() {
        Inventory inventory = openInventory();
        ItemInstance initial = inventory.getBackpack().itemAt(3, 3);
        ItemInstance bow = new ItemInstance(Weapons.bow(), 1);
        assertTrue(inventory.addFind(bow));
        assertTrue(inventory.autoPlace(bow));
        assertSame(initial, inventory.getBackpack().itemAt(3, 3));
        assertSame(bow, inventory.getBackpack().itemAt(0, 0));
        ItemInstance mismatched = new ItemInstance(Weapons.bow(), 2);
        assertTrue(inventory.addFind(mismatched));
        assertFalse(inventory.canMerge(mismatched, bow));
        ItemInstance matching = new ItemInstance(Weapons.bow(), 1);
        assertTrue(inventory.addFind(matching));
        assertTrue(inventory.merge(matching, bow));
        assertEquals(2, inventory.getBackpack().itemAt(0, 0).getQuality());
    }

    @Test
    public void supplySelectsEachWeaponWithSameRandomBound() {
        Random random = new Random() {
            private int weapon;
            @Override
            public int nextInt(int bound) {
                if (bound == 17) {
                    return weapon++;
                }
                return 0;
            }
        };
        Inventory inventory = new Inventory();
        new SupplyController(random).addFinds(inventory);
        assertEquals(Arrays.asList("pistol", "machinegun", "bow"), Arrays.asList(
                inventory.getFinds().get(0).getDefinition().getId(),
                inventory.getFinds().get(1).getDefinition().getId(),
                inventory.getFinds().get(2).getDefinition().getId()));
    }

    @Test
    public void capBlocksExtraBowButAllowsItsMerge() {
        Inventory inventory = openInventory();
        Backpack backpack = inventory.getBackpack();
        ItemInstance bow = new ItemInstance(Weapons.bow(), 1);
        assertTrue(inventory.addFind(bow));
        assertTrue(inventory.toBackpack(bow, 0, 0));
        ItemDefinition tiny = new ItemDefinition("tiny", "Tiny",
                Collections.singletonList(new Cell(0, 0)), true);
        while (backpack.getWeaponCount() < Inventory.MAX_WEAPONS) {
            ItemInstance item = new ItemInstance(tiny, 1);
            assertTrue(inventory.addFind(item));
            assertTrue(inventory.autoPlace(item));
        }
        ItemInstance extra = new ItemInstance(Weapons.bow(), 1);
        assertTrue(inventory.addFind(extra));
        assertFalse(inventory.autoPlace(extra));
        assertTrue(inventory.merge(extra, bow));
        assertEquals(Inventory.MAX_WEAPONS, backpack.getWeaponCount());
        assertEquals(2, backpack.itemAt(0, 0).getQuality());
    }

}
