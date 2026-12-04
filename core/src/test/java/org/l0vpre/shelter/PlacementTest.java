package org.l0vpre.shelter;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class PlacementTest {
    @Test
    public void checksBoundsOpenCellsOccupancyAndOwnCellsWithoutChanges() {
        Backpack backpack = TestFixtures.backpack();
        ItemInstance pistol = backpack.itemAt(3, 3);
        ItemInstance other = new ItemInstance(pistol.getDefinition(), 1);

        assertTrue(backpack.canPlace(pistol, 3, 3));
        assertTrue(backpack.canPlace(pistol, 3, 4));
        assertFalse(backpack.canPlace(other, 3, 3));
        assertFalse(backpack.canPlace(other, 2, 3));
        assertFalse(backpack.canPlace(other, 8, 8));
        assertTrue(backpack.canPlace(other, 4, 3));
        assertSame(pistol, backpack.itemAt(3, 3));
        assertSame(pistol, backpack.itemAt(3, 4));
        assertNull(backpack.itemAt(4, 3));
        assertEquals(1, backpack.getPlacements().size());
    }

    @Test
    public void lShapeLeavesItsCornerFree() {
        Backpack backpack = TestFixtures.backpack();
        ItemDefinition shape = new ItemDefinition("L", Arrays.asList(
                new Cell(0, 0), new Cell(1, 0), new Cell(1, 1)));
        ItemInstance item = new ItemInstance(shape, 1);
        assertTrue(backpack.place(item, 4, 3));
        assertNull(backpack.itemAt(4, 4));
        ItemInstance single = new ItemInstance(new ItemDefinition("Single",
                Collections.singletonList(new Cell(0, 0))), 1);
        assertTrue(backpack.canPlace(single, 4, 4));
        assertFalse(backpack.canPlace(single, 5, 4));
    }
}
