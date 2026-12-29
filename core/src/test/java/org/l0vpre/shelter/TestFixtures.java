package org.l0vpre.shelter;

public class TestFixtures {
    public static java.util.Random noCrit() {
        return new java.util.Random() {
            @Override
            public float nextFloat() {
                return 1f;
            }
        };
    }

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

    public static void resolveChoices(GameSession session) {
        while (session.getState() == GameSession.State.CHOOSING_TRAIT
                || session.getState() == GameSession.State.EXPANDING) {
            if (session.getState() == GameSession.State.CHOOSING_TRAIT) {
                session.selectTrait(0);
                session.confirmTrait();
            } else {
                ExpansionController expansion = session.getExpansion();
                for (int row = 0; row < Backpack.SIZE && expansion.getRemaining() > 0; row++) {
                    for (int column = 0; column < Backpack.SIZE && expansion.getRemaining() > 0; column++) {
                        if (!session.getBackpack().isOpen(row, column)) {
                            expansion.toggle(row, column);
                        }
                    }
                }
                session.confirmExpansion();
            }
        }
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
