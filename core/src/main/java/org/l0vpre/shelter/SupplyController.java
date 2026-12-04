package org.l0vpre.shelter;

import java.util.Arrays;

public class SupplyController {
    public void addFinds(Inventory inventory) {
        ItemDefinition pistol = new ItemDefinition("pistol", "Pistol",
                Arrays.asList(new Cell(0, 0), new Cell(0, 1)), true);
        for (int i = 0; i < 3; i++) {
            inventory.addFind(new ItemInstance(pistol, 1));
        }
    }
}
