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
            List<FindLayout.Position> positions = FindLayout.arrange(items, 54, 100, 432, 130);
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
    public void layoutsFitWithoutOverlapAndPreserveOffsets() {
        ItemDefinition shape = new ItemDefinition("offset", Arrays.asList(
                new Cell(1, 2), new Cell(2, 2), new Cell(2, 3)));
        for (float height : new float[] {960, 1200}) {
            PreparationLayout shop = PreparationLayout.shop(height);
            PreparationLayout expansion = PreparationLayout.expansion(height);
            assertTrue(shop.gridY + shop.gridSize < shop.detailY);
            assertTrue(shop.findsY + shop.findsHeight < shop.gridY);
            assertTrue(shop.buttonY + shop.buttonHeight < shop.findsY);
            assertTrue(shop.rightButtonX + shop.buttonWidth <= 540);
            assertTrue(expansion.buttonY + expansion.buttonHeight < expansion.gridY);
            assertTrue(expansion.gridY + expansion.gridSize < expansion.detailY);
            assertTrue(expansion.headerY < height - 76);
            for (int count = 0; count <= 10; count++) {
                List<ItemInstance> items = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    items.add(new ItemInstance(shape, 1));
                }
                List<FindLayout.Position> positions = FindLayout.arrange(items,
                        shop.findsX, shop.findsY, shop.findsWidth, shop.findsHeight);
                assertEquals(count, positions.size());
                for (int i = 0; i < count; i++) {
                    FindLayout.Position a = positions.get(i);
                    assertTrue(a.x() >= shop.findsX - 0.01f);
                    assertTrue(a.x() + a.width() <= shop.findsX + shop.findsWidth + 0.01f);
                    assertTrue(a.y() >= shop.findsY - 0.01f);
                    assertTrue(a.y() + a.height() <= shop.findsY + shop.findsHeight + 0.01f);
                    assertEquals(1, a.minRow());
                    assertEquals(2, a.minColumn());
                    for (int j = 0; j < i; j++) {
                        FindLayout.Position b = positions.get(j);
                        assertTrue(a.x() >= b.x() + b.width() - 0.01f
                                || b.x() >= a.x() + a.width() - 0.01f
                                || a.y() >= b.y() + b.height() - 0.01f
                                || b.y() >= a.y() + a.height() - 0.01f);
                    }
                }
            }
        }
    }

    @Test
    public void smallCollectionsUseSameBaseScaleWithRoom() {
        PreparationLayout shop = PreparationLayout.shop(960);
        for (ItemDefinition definition : Arrays.asList(Weapons.pistol(), Weapons.grenade())) {
            for (int count = 1; count <= 3; count++) {
                List<ItemInstance> items = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    items.add(new ItemInstance(definition, 1));
                }
                List<FindLayout.Position> positions = FindLayout.arrange(items,
                        shop.findsX, shop.findsY, shop.findsWidth, shop.findsHeight);
                for (FindLayout.Position position : positions) {
                    assertEquals(56, position.cellSize(), 0.001f);
                }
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
