package org.l0vpre.shelter;

class ItemGeometry {
    static Cell centeredAnchor(ItemInstance item, float row, float column) {
        int minRow = Integer.MAX_VALUE;
        int maxRow = Integer.MIN_VALUE;
        int minColumn = Integer.MAX_VALUE;
        int maxColumn = Integer.MIN_VALUE;
        for (Cell cell : item.getDefinition().getCells()) {
            minRow = Math.min(minRow, cell.row());
            maxRow = Math.max(maxRow, cell.row());
            minColumn = Math.min(minColumn, cell.column());
            maxColumn = Math.max(maxColumn, cell.column());
        }
        int anchorRow = (int) Math.floor(row - (minRow + maxRow + 1) / 2f + 0.5f);
        int anchorColumn = (int) Math.floor(column - (minColumn + maxColumn + 1) / 2f + 0.5f);
        return new Cell(anchorRow, anchorColumn);
    }
}
