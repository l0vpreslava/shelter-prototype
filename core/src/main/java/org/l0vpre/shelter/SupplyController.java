package org.l0vpre.shelter;

import java.util.Random;

public class SupplyController {
    private final Random random = new Random();

    public void addFinds(Inventory inventory) {
        for (int i = 0; i < 3; i++) {
            ItemDefinition definition = random.nextBoolean() ? Weapons.pistol() : Weapons.grenade();
            inventory.addFind(new ItemInstance(definition, 1));
        }
    }
}
