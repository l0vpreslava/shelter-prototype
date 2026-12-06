package org.l0vpre.shelter;

import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class InventoryTest {
    @Test
    public void transferAndInvalidDestinationPreserveIdentity() {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance pistol = inventory.getBackpack().itemAt(3, 3);
        assertTrue(inventory.leaveHere(pistol));
        assertNull(inventory.getBackpack().itemAt(3, 3));
        assertSame(pistol, inventory.getFinds().get(0));
        assertFalse(inventory.leaveHere(pistol));
        assertFalse(inventory.toBackpack(pistol, 2, 3));
        assertSame(pistol, inventory.getFinds().get(0));
        assertTrue(inventory.toBackpack(pistol, 4, 3));
        assertTrue(inventory.getFinds().isEmpty());
        assertSame(pistol, inventory.getBackpack().itemAt(4, 3));
    }

    @Test
    public void findsHaveNoSixItemLimitAndDiscardIsSeparate() {
        Inventory inventory = TestFixtures.inventory();
        ItemDefinition shape = new ItemDefinition("Test",
                Collections.singletonList(new Cell(0, 0)));
        for (int i = 0; i < 10; i++) {
            assertTrue(inventory.addFind(new ItemInstance(shape, 1)));
        }
        assertEquals(10, inventory.getFinds().size());
        ItemInstance pistol = inventory.getBackpack().itemAt(3, 3);
        inventory.discardFinds();
        assertTrue(inventory.getFinds().isEmpty());
        assertSame(pistol, inventory.getBackpack().itemAt(3, 3));
    }
    @Test
    public void dropDisplacesWholeItemsAndHonoursFindsCapacity() {
        Inventory inventory = TestFixtures.inventory();
        ItemDefinition single = new ItemDefinition("Single", Collections.singletonList(new Cell(0, 0)));
        ItemInstance first = new ItemInstance(single, 1);
        ItemInstance second = new ItemInstance(single, 1);
        assertTrue(inventory.addFind(first));
        assertTrue(inventory.toBackpack(first, 4, 3));
        assertTrue(inventory.addFind(second));
        assertTrue(inventory.toBackpack(second, 4, 4));
        ItemInstance incoming = new ItemInstance(Weapons.pistol(), 4);
        assertTrue(inventory.addFind(incoming));
        for (int i = 0; i < 9; i++) {
            assertTrue(inventory.addFind(new ItemInstance(single, 1)));
        }
        assertFalse(inventory.canDrop(incoming, 4, 3));
        assertFalse(inventory.drop(incoming, 4, 3));
        assertSame(first, inventory.getBackpack().itemAt(4, 3));
        assertSame(second, inventory.getBackpack().itemAt(4, 4));
        assertSame(incoming, inventory.getFinds().get(0));
        inventory.discardFinds();
        assertTrue(inventory.addFind(incoming));
        assertTrue(inventory.canDrop(incoming, 4, 3));
        assertTrue(inventory.drop(incoming, 4, 3));
        assertSame(incoming, inventory.getBackpack().itemAt(4, 3));
        assertSame(first, inventory.getFinds().get(0));
        assertSame(second, inventory.getFinds().get(1));
    }

    @Test
    public void mergeCannotBypassClosedCellsAndTapDoesNotDisplace() {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance pistol = new ItemInstance(Weapons.pistol(), 1);
        assertTrue(inventory.addFind(pistol));
        assertFalse(inventory.canDrop(pistol, 3, 1));
        assertFalse(inventory.drop(pistol, 3, 1));
        assertSame(pistol, inventory.getFinds().get(0));
        ItemDefinition single = new ItemDefinition("Other", Collections.singletonList(new Cell(0, 0)));
        ItemInstance other = new ItemInstance(single, 1);
        assertTrue(inventory.addFind(other));
        assertTrue(inventory.takeFind(other));
        assertNotSame(other, inventory.getBackpack().itemAt(3, 3));
    }
}
