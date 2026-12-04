package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Backpack {
    public static final int SIZE = 9;
    private final boolean[][] open = new boolean[SIZE][SIZE];
    private final ArrayList<Placement> placements = new ArrayList<>();

    public Backpack() {
        for (int row = 3; row <= 5; row++) {
            for (int column = 2; column <= 6; column++) {
                open[row][column] = true;
            }
        }
        place(new ItemInstance(Weapons.pistol(), 1), 3, 3);
    }

    public int getWeaponCount() {
        int count = 0;
        for (Placement placement : placements) {
            if (placement.item().getDefinition().isWeapon()) {
                count++;
            }
        }
        return count;
    }

    public boolean hasWeapon() {
        for (Placement placement : placements) {
            if (placement.item().getDefinition().isWeapon()) {
                return true;
            }
        }
        return false;
    }

    public List<Placement> getPlacements() {
        return Collections.unmodifiableList(placements);
    }

    public ItemInstance itemAt(int row, int column) {
        for (Placement placement : placements) {
            for (Cell cell : placement.item().getDefinition().getCells()) {
                if (placement.row() + cell.row() == row
                        && placement.column() + cell.column() == column) {
                    return placement.item();
                }
            }
        }
        return null;
    }

    public boolean canPlace(ItemInstance item, int row, int column) {
        for (Cell cell : item.getDefinition().getCells()) {
            int targetRow = row + cell.row();
            int targetColumn = column + cell.column();
            ItemInstance occupant = itemAt(targetRow, targetColumn);
            if (!isOpen(targetRow, targetColumn) || (occupant != null && occupant != item)) {
                return false;
            }
        }
        return true;
    }

    boolean place(ItemInstance item, int row, int column) {
        for (Placement placement : placements) {
            if (placement.item() == item) {
                return false;
            }
        }
        if (!canPlace(item, row, column)) {
            return false;
        }
        placements.add(new Placement(item, row, column));
        return true;
    }

    boolean move(ItemInstance item, int row, int column) {
        for (int i = 0; i < placements.size(); i++) {
            if (placements.get(i).item() == item) {
                if (!canPlace(item, row, column)) {
                    return false;
                }
                placements.set(i, new Placement(item, row, column));
                return true;
            }
        }
        return false;
    }

    boolean remove(ItemInstance item) {
        for (int i = 0; i < placements.size(); i++) {
            if (placements.get(i).item() == item) {
                placements.remove(i);
                return true;
            }
        }
        return false;
    }

    void openCell(int row, int column) {
        open[row][column] = true;
    }

    public boolean isOpen(int row, int column) {
        if (row < 0 || row >= SIZE || column < 0 || column >= SIZE) {
            return false;
        }
        return open[row][column];
    }
}
