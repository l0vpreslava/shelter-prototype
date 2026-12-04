package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class FindLayoutTest {
    @Test
    public void rowsAreCenteredAndWithinArea() {
        ItemDefinition shape = new ItemDefinition("L", Arrays.asList(
                new Cell(0, 0), new Cell(1, 0), new Cell(1, 1)));
        for (int count = 2; count <= 10; count++) {
            List<ItemInstance> items = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                items.add(new ItemInstance(shape, 1));
            }
            List<FindLayout.Position> positions = FindLayout.arrange(items, 54, 100, 432);
            assertEquals(count, positions.size());
            int firstRow = Math.min(5, count);
            assertEquals(270, (positions.get(0).x()
                    + positions.get(firstRow - 1).x() + positions.get(firstRow - 1).width()) / 2, 0.01f);
            if (count > 5) {
                assertEquals(270, (positions.get(5).x() + positions.get(count - 1).x()
                        + positions.get(count - 1).width()) / 2, 0.01f);
            }
            for (FindLayout.Position position : positions) {
                assertTrue(position.x() >= 54 && position.x() + position.width() <= 486);
                assertTrue(position.y() >= 100 && position.y() + position.height() <= 230);
            }
        }
    }

    @Test
    public void autoFitAndLimitPreserveExistingItems() {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance original = inventory.getBackpack().itemAt(3, 3);
        ItemDefinition shape = new ItemDefinition("L", Arrays.asList(
                new Cell(0, 0), new Cell(1, 0), new Cell(1, 1)));
        ItemInstance item = new ItemInstance(shape, 1);
        assertTrue(inventory.addFind(item));
        assertTrue(inventory.autoPlace(item));
        assertSame(original, inventory.getBackpack().itemAt(3, 3));
        assertSame(item, inventory.getBackpack().itemAt(4, 3));
        for (int i = 0; i < 10; i++) {
            assertTrue(inventory.addFind(new ItemInstance(shape, 1)));
        }
        assertFalse(inventory.leaveHere(original));
        assertSame(original, inventory.getBackpack().itemAt(3, 3));
        assertEquals(10, inventory.getFinds().size());
    }
}
