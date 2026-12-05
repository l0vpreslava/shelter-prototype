package org.l0vpre.shelter;

import java.util.Arrays;

public class Weapons {
    public static ItemDefinition pistol() {
        return new ItemDefinition("pistol", "Pistol",
                Arrays.asList(new Cell(0, 0), new Cell(0, 1)), 6, 1, 450, new SingleAttack());
    }

    public static ItemDefinition grenade() {
        return new ItemDefinition("grenade", "Grenade",
                Arrays.asList(new Cell(0, 0), new Cell(0, 1), new Cell(1, 0), new Cell(1, 1)),
                9, 3, 400, new AreaAttack(70));
    }

    public static ItemDefinition bow() {
        return new ItemDefinition("bow", "Bow Gun",
                Arrays.asList(new Cell(0, 0), new Cell(0, 1), new Cell(0, 2),
                        new Cell(1, 1), new Cell(2, 1)), 8, 2, 500, new PierceAttack());
    }
}
