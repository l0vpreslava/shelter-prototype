package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Inventory {
    private final Backpack backpack = new Backpack();
    private final ArrayList<ItemInstance> finds = new ArrayList<>();

    public Backpack getBackpack() {
        return backpack;
    }

    public List<ItemInstance> getFinds() {
        return Collections.unmodifiableList(finds);
    }

    public boolean addFind(ItemInstance item) {
        if (item == null || finds.contains(item) || containsInBackpack(item)) {
            return false;
        }
        finds.add(item);
        return true;
    }

    public boolean leaveHere(ItemInstance item) {
        if (!containsInBackpack(item)) {
            return false;
        }
        backpack.remove(item);
        finds.add(item);
        return true;
    }

    public boolean toBackpack(ItemInstance item, int row, int column) {
        if (containsInBackpack(item)) {
            return backpack.move(item, row, column);
        }
        if (!finds.contains(item) || !backpack.canPlace(item, row, column)) {
            return false;
        }
        if (!backpack.place(item, row, column)) {
            return false;
        }
        finds.remove(item);
        return true;
    }

    public void discardFinds() {
        finds.clear();
    }

    private boolean containsInBackpack(ItemInstance item) {
        for (Placement placement : backpack.getPlacements()) {
            if (placement.item() == item) {
                return true;
            }
        }
        return false;
    }
}
