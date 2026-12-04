package org.l0vpre.shelter;

import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class MergeTest {
    private ItemInstance pistol(int quality) {
        return new ItemInstance(new ItemDefinition("pistol", "Pistol",
                Arrays.asList(new Cell(0, 0), new Cell(0, 1)), true), quality);
    }

    @Test
    public void previewCheckIsPureAndMatchesDrop() {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance target = inventory.getBackpack().itemAt(3, 3);
        ItemInstance source = pistol(1);
        assertTrue(inventory.addFind(source));
        assertTrue(inventory.canMerge(source, target));
        assertTrue(inventory.canDrop(source, 3, 3));
        assertSame(target, inventory.getBackpack().itemAt(3, 3));
        assertSame(source, inventory.getFinds().get(0));
        assertTrue(inventory.drop(source, 3, 3));
        assertEquals(2, inventory.getBackpack().itemAt(3, 3).getQuality());
        assertFalse(inventory.canMerge(source, target));
    }

    @Test
    public void mergesTwiceIntoTargetBackpackLocation() {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance target = inventory.getBackpack().itemAt(3, 3);
        ItemInstance source = pistol(1);
        assertTrue(inventory.addFind(source));
        assertTrue(inventory.merge(source, target));
        ItemInstance blue = inventory.getBackpack().itemAt(3, 3);
        assertEquals(2, blue.getQuality());
        assertTrue(inventory.getFinds().isEmpty());
        ItemInstance otherBlue = pistol(2);
        assertTrue(inventory.addFind(otherBlue));
        assertTrue(inventory.merge(otherBlue, blue));
        assertEquals(3, inventory.getBackpack().itemAt(3, 4).getQuality());
        assertEquals(1, inventory.getBackpack().getPlacements().size());
    }

    @Test
    public void targetCanBeFindAndSourceCanComeFromEitherOwner() {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance source = inventory.getBackpack().itemAt(3, 3);
        ItemInstance target = pistol(1);
        assertTrue(inventory.addFind(target));
        assertTrue(inventory.merge(source, target));
        assertNull(inventory.getBackpack().itemAt(3, 3));
        ItemInstance blue = inventory.getFinds().get(0);
        ItemInstance next = pistol(2);
        assertTrue(inventory.addFind(next));
        assertTrue(inventory.merge(next, blue));
        assertEquals(3, inventory.getFinds().get(0).getQuality());
        assertEquals(1, inventory.getFinds().size());
    }

    @Test
    public void mergesTwoBackpackItemsAtTargetPosition() {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance target = inventory.getBackpack().itemAt(3, 3);
        ItemInstance source = pistol(1);
        assertTrue(inventory.addFind(source));
        assertTrue(inventory.toBackpack(source, 4, 3));
        assertTrue(inventory.merge(source, target));
        assertEquals(2, inventory.getBackpack().itemAt(3, 3).getQuality());
        assertNull(inventory.getBackpack().itemAt(4, 3));
        assertEquals(1, inventory.getBackpack().getPlacements().size());
    }

    @Test
    public void rejectsDifferentTypesQualitiesAndMaximumWithoutChanges() {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance target = inventory.getBackpack().itemAt(3, 3);
        ItemInstance different = new ItemInstance(new ItemDefinition("other", "Other",
                Arrays.asList(new Cell(0, 0), new Cell(0, 1)), true), 1);
        ItemInstance blue = pistol(2);
        assertTrue(inventory.addFind(different));
        assertTrue(inventory.addFind(blue));
        assertFalse(inventory.merge(different, target));
        assertFalse(inventory.merge(blue, target));
        assertSame(target, inventory.getBackpack().itemAt(3, 3));
        assertEquals(2, inventory.getFinds().size());
        ItemInstance max1 = pistol(4);
        ItemInstance max2 = pistol(4);
        assertTrue(inventory.addFind(max1));
        assertTrue(inventory.addFind(max2));
        assertFalse(inventory.merge(max1, max2));
        assertFalse(inventory.merge(max1, max1));
        assertEquals(4, inventory.getFinds().size());
    }
}
