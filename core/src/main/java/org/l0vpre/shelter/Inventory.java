package org.l0vpre.shelter;

public class Inventory {
    public static final int SHELF_SIZE = 6;
    private final Backpack backpack = new Backpack();
    private final ItemInstance[] shelf = new ItemInstance[SHELF_SIZE];
    private ItemInstance pendingDelete;

    public Backpack getBackpack() {
        return backpack;
    }

    public ItemInstance getShelfItem(int slot) {
        if (slot < 0 || slot >= SHELF_SIZE) {
            return null;
        }
        return shelf[slot];
    }

    public boolean addToShelf(ItemInstance item) {
        if (item == null || findShelf(item) >= 0 || containsInBackpack(item)) {
            return false;
        }
        int slot = freeSlot();
        if (slot < 0) {
            return false;
        }
        shelf[slot] = item;
        return true;
    }

    public boolean toShelf(ItemInstance item) {
        int slot = freeSlot();
        if (slot < 0 || !containsInBackpack(item)) {
            return false;
        }
        backpack.remove(item);
        shelf[slot] = item;
        return true;
    }

    public boolean toBackpack(ItemInstance item, int row, int column) {
        if (containsInBackpack(item)) {
            return backpack.move(item, row, column);
        }
        int slot = findShelf(item);
        if (slot < 0 || !backpack.canPlace(item, row, column)) {
            return false;
        }
        if (!backpack.place(item, row, column)) {
            return false;
        }
        shelf[slot] = null;
        return true;
    }

    public boolean requestDelete(ItemInstance item) {
        if (item == null || (!containsInBackpack(item) && findShelf(item) < 0)) {
            return false;
        }
        pendingDelete = item;
        return true;
    }

    public void cancelDelete() {
        pendingDelete = null;
    }

    public boolean confirmDelete() {
        if (pendingDelete == null) {
            return false;
        }
        int slot = findShelf(pendingDelete);
        boolean removed = backpack.remove(pendingDelete);
        if (slot >= 0) {
            shelf[slot] = null;
            removed = true;
        }
        pendingDelete = null;
        return removed;
    }

    private boolean containsInBackpack(ItemInstance item) {
        for (Placement placement : backpack.getPlacements()) {
            if (placement.item() == item) {
                return true;
            }
        }
        return false;
    }

    private int findShelf(ItemInstance item) {
        if (item == null) {
            return -1;
        }
        for (int i = 0; i < SHELF_SIZE; i++) {
            if (shelf[i] == item) {
                return i;
            }
        }
        return -1;
    }

    private int freeSlot() {
        for (int i = 0; i < SHELF_SIZE; i++) {
            if (shelf[i] == null) {
                return i;
            }
        }
        return -1;
    }
}
