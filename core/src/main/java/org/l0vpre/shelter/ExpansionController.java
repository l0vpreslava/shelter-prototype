package org.l0vpre.shelter;

public class ExpansionController {
    public static final int POINTS = 6;
    private final int points;
    private final Backpack backpack;
    private final boolean[][] selected = new boolean[Backpack.SIZE][Backpack.SIZE];
    private int count;
    private boolean confirmed;

    public ExpansionController(Backpack backpack) {
        this(backpack, POINTS);
    }

    public ExpansionController(Backpack backpack, int points) {
        if (points <= 0) {
            throw new IllegalArgumentException("Expansion points must be positive");
        }
        this.backpack = backpack;
        this.points = points;
    }

    public static boolean isExpansionLevel(int level) {
        return level == 1 || (level >= 5 && level <= 30 && level % 5 == 0);
    }

    public int getRemaining() {
        return points - count;
    }

    public boolean isSelected(int row, int column) {
        return row >= 0 && row < Backpack.SIZE && column >= 0 && column < Backpack.SIZE
                && selected[row][column];
    }

    public boolean toggle(int row, int column) {
        if (confirmed || row < 0 || row >= Backpack.SIZE || column < 0 || column >= Backpack.SIZE
                || backpack.isOpen(row, column)) {
            return false;
        }
        if (selected[row][column]) {
            selected[row][column] = false;
            count--;
            return true;
        }
        if (count == points) {
            return false;
        }
        selected[row][column] = true;
        count++;
        return true;
    }

    public void reset() {
        if (confirmed) {
            return;
        }
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                selected[row][column] = false;
            }
        }
        count = 0;
    }

    public boolean confirm() {
        if (confirmed || count != points) {
            return false;
        }
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                if (selected[row][column]) {
                    backpack.openCell(row, column);
                }
            }
        }
        confirmed = true;
        return true;
    }
}
