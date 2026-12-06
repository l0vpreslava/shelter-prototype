package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class InventoryDisplacementTest {
    private final ItemDefinition single = new ItemDefinition("single", Collections.singletonList(new Cell(0, 0)));
    private final ItemDefinition weapon = new ItemDefinition("weapon", Collections.singletonList(new Cell(0, 0)), true);

    private Inventory emptyInventory() {
        Inventory inventory = new Inventory();
        Backpack backpack = inventory.getBackpack();
        backpack.remove(backpack.itemAt(3, 3));
        for (int row = 0; row < 9; row++) {
            for (int column = 0; column < 9; column++) {
                backpack.openCell(row, column);
            }
        }
        return inventory;
    }

    private ItemInstance put(Inventory inventory, ItemDefinition definition, int quality, int row, int column) {
        ItemInstance item = new ItemInstance(definition, quality);
        assertTrue(inventory.addFind(item));
        assertTrue(inventory.toBackpack(item, row, column));
        return item;
    }

    private void fillFinds(Inventory inventory, int count) {
        for (int i = 0; i < count; i++) {
            assertTrue(inventory.addFind(new ItemInstance(single, 1)));
        }
    }

    @Test
    public void fullFindsReplaceOneButRejectMoveFromBagWithoutMutation() {
        Inventory inventory = emptyInventory();
        ItemInstance blocker = put(inventory, single, 1, 0, 0);
        ItemInstance incoming = new ItemInstance(weapon, 1);
        assertTrue(inventory.addFind(incoming));
        fillFinds(inventory, 9);
        assertTrue(inventory.canDrop(incoming, 0, 0));
        assertSame(blocker, inventory.getBackpack().itemAt(0, 0));
        assertSame(incoming, inventory.getFinds().get(0));
        assertTrue(inventory.drop(incoming, 0, 0));
        assertEquals(10, inventory.getFinds().size());
        assertSame(blocker, inventory.getFinds().get(9));
        ItemInstance target = putAfterFreeingSlot(inventory, 0, 1);
        ItemInstance filler = new ItemInstance(single, 1);
        assertTrue(inventory.addFind(filler));
        List<ItemInstance> findsBefore = new ArrayList<>(inventory.getFinds());
        List<Placement> placementsBefore = new ArrayList<>(inventory.getBackpack().getPlacements());
        assertFalse(inventory.canDrop(incoming, 0, 1));
        assertFalse(inventory.drop(incoming, 0, 1));
        assertEquals(findsBefore, inventory.getFinds());
        assertEquals(placementsBefore, inventory.getBackpack().getPlacements());
        assertSame(target, inventory.getBackpack().itemAt(0, 1));
    }

    private ItemInstance putAfterFreeingSlot(Inventory inventory, int row, int column) {
        ItemInstance item = inventory.getFinds().get(0);
        assertTrue(inventory.toBackpack(item, row, column));
        return item;
    }

    @Test
    public void weaponCapCountsDisplacedWeaponsOnly() {
        Inventory inventory = emptyInventory();
        for (int i = 0; i < 16; i++) {
            put(inventory, weapon, 4, i / 9, i % 9);
        }
        ItemInstance nonweapon = put(inventory, single, 1, 2, 0);
        ItemInstance incoming = new ItemInstance(weapon, 4);
        assertTrue(inventory.addFind(incoming));
        assertFalse(inventory.canDrop(incoming, 2, 0));
        assertFalse(inventory.drop(incoming, 2, 0));
        assertSame(nonweapon, inventory.getBackpack().itemAt(2, 0));
        assertTrue(inventory.drop(incoming, 0, 0));
        assertEquals(16, inventory.getBackpack().getWeaponCount());
        assertSame(incoming, inventory.getBackpack().itemAt(0, 0));
    }

    @Test
    public void tShapeIgnoresEmptyCornersAndDisplacesWholeObjectOnce() {
        Inventory inventory = emptyInventory();
        ItemInstance left = put(inventory, single, 1, 2, 0);
        ItemInstance right = put(inventory, single, 1, 2, 2);
        ItemDefinition wide = new ItemDefinition("wide", Arrays.asList(new Cell(0, 0), new Cell(0, 1)));
        ItemInstance blocker = put(inventory, wide, 1, 0, 0);
        ItemInstance bow = new ItemInstance(Weapons.bow(), 1);
        assertTrue(inventory.addFind(bow));
        assertTrue(inventory.drop(bow, 0, 0));
        assertSame(left, inventory.getBackpack().itemAt(2, 0));
        assertSame(right, inventory.getBackpack().itemAt(2, 2));
        assertEquals(Collections.singletonList(blocker), inventory.getFinds());
    }

    @Test
    public void ownOverlapAndGoldDisplacementAreAllowed() {
        Inventory inventory = emptyInventory();
        ItemInstance first = put(inventory, Weapons.pistol(), 4, 0, 0);
        assertTrue(inventory.drop(first, 0, 1));
        assertSame(first, inventory.getBackpack().itemAt(0, 1));
        ItemInstance second = put(inventory, Weapons.pistol(), 4, 0, 3);
        assertTrue(inventory.drop(first, 0, 2));
        assertSame(first, inventory.getBackpack().itemAt(0, 2));
        assertSame(second, inventory.getFinds().get(0));
    }

    @Test
    public void fullFindsMergeAndActualCellsDetermineBounds() {
        Inventory inventory = emptyInventory();
        ItemInstance target = put(inventory, Weapons.pistol(), 1, 0, 0);
        ItemInstance source = put(inventory, Weapons.pistol(), 1, 1, 0);
        fillFinds(inventory, 10);
        assertTrue(inventory.drop(source, 0, 0));
        assertEquals(2, inventory.getBackpack().itemAt(0, 0).getQuality());
        assertEquals(10, inventory.getFinds().size());
        assertFalse(inventory.getBackpack().getPlacements().stream().anyMatch(p -> p.item() == target));
        ItemDefinition offset = new ItemDefinition("offset", Collections.singletonList(new Cell(1, 0)));
        ItemInstance offsetItem = putAfterFreeingSlot(inventory, 2, 0);
        assertTrue(inventory.leaveHere(offsetItem));
        inventory.discardFinds();
        ItemInstance shifted = new ItemInstance(offset, 1);
        assertTrue(inventory.addFind(shifted));
        assertTrue(inventory.drop(shifted, -1, 3));
        assertSame(shifted, inventory.getBackpack().itemAt(0, 3));
        assertFalse(inventory.canDrop(shifted, -2, 3));
    }

    @Test
    public void matchingTargetCannotBypassClosedOrOutsideDestinationCells() {
        Inventory closed = new Inventory();
        ItemInstance original = closed.getBackpack().itemAt(3, 3);
        assertTrue(closed.toBackpack(original, 3, 2));
        ItemInstance source = new ItemInstance(Weapons.pistol(), 1);
        assertTrue(closed.addFind(source));
        List<Placement> placementsBefore = new ArrayList<>(closed.getBackpack().getPlacements());
        assertFalse(closed.canDrop(source, 3, 1));
        assertFalse(closed.drop(source, 3, 1));
        assertEquals(placementsBefore, closed.getBackpack().getPlacements());
        assertSame(source, closed.getFinds().get(0));
        assertEquals(1, original.getQuality());

        Inventory outside = emptyInventory();
        ItemInstance target = put(outside, Weapons.pistol(), 1, 0, 0);
        ItemInstance other = new ItemInstance(Weapons.pistol(), 1);
        assertTrue(outside.addFind(other));
        assertFalse(outside.canDrop(other, 0, -1));
        assertFalse(outside.drop(other, 0, -1));
        assertSame(target, outside.getBackpack().itemAt(0, 0));
        assertSame(other, outside.getFinds().get(0));
        assertEquals(1, target.getQuality());
    }

    @Test
    public void autoTakeDoesNotDisplaceWhenNoRoom() {
        Inventory inventory = emptyInventory();
        for (int row = 0; row < 9; row++) {
            for (int column = 0; column < 9; column++) {
                put(inventory, single, 1, row, column);
            }
        }
        ItemInstance incoming = new ItemInstance(weapon, 4);
        assertTrue(inventory.addFind(incoming));
        List<Placement> before = new ArrayList<>(inventory.getBackpack().getPlacements());
        assertFalse(inventory.takeFind(incoming));
        assertFalse(inventory.autoPlace(incoming));
        assertEquals(before, inventory.getBackpack().getPlacements());
        assertSame(incoming, inventory.getFinds().get(0));
    }
}
