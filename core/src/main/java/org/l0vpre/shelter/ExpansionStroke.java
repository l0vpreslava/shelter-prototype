package org.l0vpre.shelter;

class ExpansionStroke {
    private final ExpansionController expansion;
    private final boolean[][] changed = new boolean[Backpack.SIZE][Backpack.SIZE];
    private float previousRow;
    private float previousColumn;

    ExpansionStroke(ExpansionController expansion, float row, float column) {
        this.expansion = expansion;
        previousRow = row;
        previousColumn = column;
        apply(row, column);
    }

    void move(float row, float column) {
        float dr = row - previousRow;
        float dc = column - previousColumn;
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dr), Math.abs(dc)) * 4));
        for (int i = 1; i <= steps; i++) {
            float fraction = i / (float) steps;
            apply(previousRow + dr * fraction, previousColumn + dc * fraction);
        }
        previousRow = row;
        previousColumn = column;
    }

    private void apply(float row, float column) {
        int r = (int) Math.floor(row);
        int c = (int) Math.floor(column);
        if (r >= 0 && r < Backpack.SIZE && c >= 0 && c < Backpack.SIZE
                && !changed[r][c] && expansion.toggle(r, c)) {
            changed[r][c] = true;
        }
    }
}
