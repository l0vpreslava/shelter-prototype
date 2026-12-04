package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class MoveItemTest {
    @Test
    public void validMoveKeepsSameItemAndReleasesOldCells() {
        Backpack backpack = TestFixtures.backpack();
        ItemInstance pistol = backpack.itemAt(3, 3);
        assertTrue(backpack.move(pistol, 4, 4));
        assertNull(backpack.itemAt(3, 3));
        assertNull(backpack.itemAt(3, 4));
        assertSame(pistol, backpack.itemAt(4, 4));
        assertSame(pistol, backpack.itemAt(4, 5));
        assertEquals(1, backpack.getPlacements().size());
    }

    @Test
    public void invalidMoveLeavesOldPlacementUntouched() {
        Backpack backpack = TestFixtures.backpack();
        ItemInstance pistol = backpack.itemAt(3, 3);
        assertFalse(backpack.move(pistol, 2, 3));
        assertSame(pistol, backpack.itemAt(3, 3));
        assertSame(pistol, backpack.itemAt(3, 4));
        assertEquals(1, backpack.getPlacements().size());
        assertTrue(backpack.move(pistol, 3, 4));
        assertNull(backpack.itemAt(3, 3));
        assertSame(pistol, backpack.itemAt(3, 5));
    }
}
