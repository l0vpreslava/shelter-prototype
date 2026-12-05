package org.l0vpre.shelter;

public class PreparationLayout {
    public static final int GRID_X = 18;
    public static final int CELL_SIZE = 56;

    public final float gridX = GRID_X;
    public final float cellSize = CELL_SIZE;
    public final float gridSize = cellSize * Backpack.SIZE;
    public final float findsX = 18;
    public final float findsY = 96;
    public final float findsWidth = 504;
    public final float findsHeight;
    public final float buttonY;
    public final float buttonHeight = 60;
    public final float leftButtonX = 18;
    public final float rightButtonX = 278;
    public final float buttonWidth = 244;
    public final float gridY;
    public final float headerY;
    public final float detailY;

    private PreparationLayout(float worldHeight, boolean expansion) {
        if (expansion) {
            gridY = (worldHeight - gridSize) / 2;
            buttonY = gridY - 76;
            headerY = gridY + gridSize + 75;
            detailY = gridY + gridSize + 40;
            findsHeight = 0;
        } else {
            gridY = worldHeight - 150 - gridSize;
            buttonY = 24;
            headerY = worldHeight - 100;
            detailY = worldHeight - 125;
            findsHeight = gridY - findsY - 12;
        }
    }

    public static PreparationLayout shop(float worldHeight) {
        return new PreparationLayout(worldHeight, false);
    }

    public static PreparationLayout expansion(float worldHeight) {
        return new PreparationLayout(worldHeight, true);
    }
}
