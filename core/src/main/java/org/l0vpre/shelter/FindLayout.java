package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.List;

public class FindLayout {
    public record Position(float x, float y, float width, float height, float cellSize,
                           int minRow, int minColumn) { }

    public static List<Position> arrange(List<ItemInstance> items, float left, float bottom, float width, float height) {
        List<Position> result = new ArrayList<>();
        int count = items.size();
        if (count == 0) {
            return result;
        }
        int rows = count > 5 ? 2 : 1;
        int offset = 0;
        for (int row = 0; row < rows; row++) {
            int rowCount = Math.min(5, count - offset);
            int[] minRows = new int[rowCount];
            int[] minCols = new int[rowCount];
            int[] widths = new int[rowCount];
            int[] heights = new int[rowCount];
            int totalWidth = 0;
            int maxHeight = 1;
            for (int i = 0; i < rowCount; i++) {
                int minRow = Integer.MAX_VALUE;
                int maxRow = Integer.MIN_VALUE;
                int minCol = Integer.MAX_VALUE;
                int maxCol = Integer.MIN_VALUE;
                for (Cell cell : items.get(offset + i).getDefinition().getCells()) {
                    minRow = Math.min(minRow, cell.row());
                    maxRow = Math.max(maxRow, cell.row());
                    minCol = Math.min(minCol, cell.column());
                    maxCol = Math.max(maxCol, cell.column());
                }
                minRows[i] = minRow;
                minCols[i] = minCol;
                widths[i] = maxCol - minCol + 1;
                heights[i] = maxRow - minRow + 1;
                totalWidth += widths[i];
                maxHeight = Math.max(maxHeight, heights[i]);
            }
            float fit = Math.min((width - (rowCount - 1) * 12) / totalWidth,
                    (height / rows - 12) / maxHeight) * 0.85f;
            float cellSize = Math.min(56, fit);
            float rowWidth = totalWidth * cellSize + (rowCount - 1) * 12;
            float x = left + (width - rowWidth) / 2;
            float centerY = bottom + height * (rows - row - 0.5f) / rows;
            for (int i = 0; i < rowCount; i++) {
                float itemWidth = widths[i] * cellSize;
                float itemHeight = heights[i] * cellSize;
                result.add(new Position(x, centerY - itemHeight / 2, itemWidth, itemHeight,
                        cellSize, minRows[i], minCols[i]));
                x += itemWidth + 12;
            }
            offset += rowCount;
        }
        return result;
    }
}
