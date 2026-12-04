package org.l0vpre.shelter;

import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class InventoryTest {
    private ItemInstance item() {
        return new ItemInstance(new ItemDefinition("Test",
                Collections.singletonList(new Cell(0, 0))), 1);
    }

    @Test
    public void transfersKeepOneOwnerAndRejectInvalidReturn() {
        Inventory inventory = new Inventory();
        ItemInstance pistol = inventory.getBackpack().itemAt(3, 3);
        assertTrue(inventory.toShelf(pistol));
        assertNull(inventory.getBackpack().itemAt(3, 3));
        assertSame(pistol, inventory.getShelfItem(0));
        assertFalse(inventory.toShelf(pistol));
        assertFalse(inventory.toBackpack(pistol, 2, 3));
        assertSame(pistol, inventory.getShelfItem(0));
        assertTrue(inventory.toBackpack(pistol, 4, 3));
        assertNull(inventory.getShelfItem(0));
        assertSame(pistol, inventory.getBackpack().itemAt(4, 3));
        assertTrue(inventory.toBackpack(pistol, 5, 3));
        assertSame(pistol, inventory.getBackpack().itemAt(5, 3));
    }

    @Test
    public void fullShelfCannotTakeAnotherItem() {
        Inventory inventory = new Inventory();
        for (int i = 0; i < Inventory.SHELF_SIZE; i++) {
            assertTrue(inventory.addToShelf(item()));
        }
        ItemInstance pistol = inventory.getBackpack().itemAt(3, 3);
        assertFalse(inventory.toShelf(pistol));
        assertSame(pistol, inventory.getBackpack().itemAt(3, 3));
    }

    @Test
    public void deleteRequiresConfirmationAndCannotRepeat() {
        Inventory inventory = new Inventory();
        ItemInstance pistol = inventory.getBackpack().itemAt(3, 3);
        assertTrue(inventory.requestDelete(pistol));
        inventory.cancelDelete();
        assertFalse(inventory.confirmDelete());
        assertSame(pistol, inventory.getBackpack().itemAt(3, 3));
        assertTrue(inventory.requestDelete(pistol));
        assertTrue(inventory.confirmDelete());
        assertFalse(inventory.confirmDelete());
        assertNull(inventory.getBackpack().itemAt(3, 3));
    }
}
