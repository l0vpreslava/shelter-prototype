package org.l0vpre.shelter;

import java.util.List;
import java.util.ArrayList;
import java.util.Collections;

public class ItemDefinition {
    private final String name;
    private final List<Cell> cells;
    private final boolean weapon;

    public ItemDefinition(String name, List<Cell> cells) {
        this(name, cells, false);
    }

    public ItemDefinition(String name, List<Cell> cells, boolean weapon) {
        this.name = name;
        this.weapon = weapon;
        this.cells = Collections.unmodifiableList(new ArrayList<>(cells));
    }

    public boolean isWeapon() {
        return weapon;
    }

    public String getName() {
        return name;
    }

    public List<Cell> getCells() {
        return cells;
    }
}
