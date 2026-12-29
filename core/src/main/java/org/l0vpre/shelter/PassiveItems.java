package org.l0vpre.shelter;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class PassiveItems {
    public static final List<String> IDS = List.of("coin", "medal", "spiked-barricade", "silencer", "scope", "stimpack", "toolbox");

    public static ItemDefinition of(String id) {
        switch (id) {
            case "coin":
                return new ItemDefinition(id, "Coin", Collections.singletonList(new Cell(0, 0)), false);
            case "medal":
                return new ItemDefinition(id, "Medal", Arrays.asList(new Cell(0, 0), new Cell(1, 0)), false);
            case "spiked-barricade":
                return new ItemDefinition(id, "Spiked Barricade", Arrays.asList(new Cell(0, 0), new Cell(0, 1), new Cell(0, 2)), false);
            case "silencer":
                return new ItemDefinition(id, "Silencer", Arrays.asList(new Cell(0, 0), new Cell(1, 0)), false);
            case "scope":
                return new ItemDefinition(id, "Scope", Arrays.asList(new Cell(0, 0), new Cell(1, 0)), false);
            case "stimpack":
                return new ItemDefinition(id, "Stimpack", Arrays.asList(new Cell(0, 0), new Cell(1, 0)), false);
            case "toolbox":
                return new ItemDefinition(id, "Toolbox", Arrays.asList(new Cell(0, 0), new Cell(0, 1), new Cell(1, 0), new Cell(1, 1)), false);
            default:
                throw new IllegalArgumentException("Unknown passive: " + id);
        }
    }
}
