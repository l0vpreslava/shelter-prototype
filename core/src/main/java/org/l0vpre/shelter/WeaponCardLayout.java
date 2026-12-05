package org.l0vpre.shelter;

public final class WeaponCardLayout {
    public static final float SIZE = 57;
    public static final float GAP = 6;

    private WeaponCardLayout() {
    }

    public record Position(float x, float y) { }

    public static Position position(int index, int count) {
        int row = index / 8;
        int rowCount = Math.min(8, count - row * 8);
        float width = rowCount * SIZE + (rowCount - 1) * GAP;
        float x = (CombatLayout.WORLD_WIDTH - width) / 2 + (index % 8) * (SIZE + GAP);
        float y = CombatLayout.PANEL_Y + CombatLayout.PANEL_HEIGHT - 66 - row * (SIZE + GAP);
        return new Position(x, y);
    }
}
