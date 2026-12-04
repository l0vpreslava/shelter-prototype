package org.l0vpre.shelter;

import java.util.Arrays;

public class SupplyController {
    private final ItemInstance[] offers = new ItemInstance[3];

    public SupplyController() {
        ItemDefinition pistol = new ItemDefinition("Pistol",
                Arrays.asList(new Cell(0, 0), new Cell(0, 1)), true);
        for (int i = 0; i < offers.length; i++) {
            offers[i] = new ItemInstance(pistol, 1);
        }
    }

    public ItemInstance getOffer(int index) {
        if (index < 0 || index >= offers.length) {
            return null;
        }
        return offers[index];
    }

    public boolean take(int index, Inventory inventory) {
        ItemInstance offer = getOffer(index);
        if (offer == null || !inventory.addToShelf(offer)) {
            return false;
        }
        offers[index] = null;
        return true;
    }

    public void discard() {
        Arrays.fill(offers, null);
    }
}
