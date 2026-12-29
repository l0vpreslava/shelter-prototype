package org.l0vpre.shelter;

import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class ItemGeometryTest {
    @Test
    public void centersPistolAndGrenadeOnPointer() {
        assertEquals(new Cell(3, 3), ItemGeometry.centeredAnchor(
                new ItemInstance(Weapons.pistol(), 1), 3.5f, 4f));
        assertEquals(new Cell(3, 3), ItemGeometry.centeredAnchor(
                new ItemInstance(Weapons.grenade(), 1), 4f, 4f));
    }

    @Test
    public void authoredScopeAndMachineGunOccupyTheirVisibleCells() {
        assertEquals(Arrays.asList(new Cell(0, 0), new Cell(1, 0)),
                PassiveItems.of("scope").getCells());
        assertEquals(Arrays.asList(new Cell(0, 0), new Cell(0, 1), new Cell(1, 1)),
                Weapons.machinegun().getCells());
        assertEquals(new Cell(0, 0), ItemGeometry.centeredAnchor(
                new ItemInstance(Weapons.machinegun(), 1), 1f, 1f));
    }

    @Test
    public void handlesIrregularShapeAndNonzeroOffsetsWithoutClamping() {
        ItemDefinition shape = new ItemDefinition("L", Arrays.asList(
                new Cell(-1, 2), new Cell(0, 2), new Cell(0, 3)));
        ItemInstance item = new ItemInstance(shape, 1);
        assertEquals(new Cell(3, 1), ItemGeometry.centeredAnchor(item, 3f, 4f));
        assertEquals(new Cell(-1, -3), ItemGeometry.centeredAnchor(item, -1f, 0f));
    }
}
