package org.l0vpre.shelter;

public class TestFixtures {
    public static void confirmExpansion(GameSession session) {
        ExpansionController expansion = session.getExpansion();
        for (int column = 0; column < 9; column++) {
            expansion.toggle(7, column);
        }
        for (int column = 0; column < 3; column++) {
            expansion.toggle(8, column);
        }
        session.confirmExpansion();
    }

    public static Backpack backpack() {
        return inventory().getBackpack();
    }

    public static Inventory inventory() {
        Inventory inventory = new Inventory();
        ExpansionController expansion = new ExpansionController(inventory.getBackpack());
        for (int column = 0; column < 6; column++) {
            expansion.toggle(6, column);
        }
        expansion.confirm();
        return inventory;
    }
}
