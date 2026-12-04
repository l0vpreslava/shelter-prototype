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
}
