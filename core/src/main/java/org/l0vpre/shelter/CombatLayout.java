package org.l0vpre.shelter;

/** Shared world coordinates for the battle model and its presentation. */
public final class CombatLayout {
    public static final float WORLD_WIDTH = 540;
    public static final float PANEL_Y = 16;
    public static final float PANEL_HEIGHT = 152;
    public static final float HERO_X = 270;
    public static final float HERO_Y = 252;
    public static final float HERO_SIZE = 80;
    public static final float BARRICADE_X = 32;
    public static final float BARRICADE_Y = 312;
    public static final float BARRICADE_WIDTH = 476;
    public static final float BARRICADE_HEIGHT = 24;
    public static final float ENEMY_SIZE = 64;
    public static final float STOP_Y = BARRICADE_Y + BARRICADE_HEIGHT + ENEMY_SIZE / 2;

    private CombatLayout() {
    }

    public static float spawnY(float worldHeight) {
        return worldHeight - 136;
    }

    /** Aim for roughly 18% of the route, allowing for enemies across the spawn width. */
    public static float pistolRange(float spawnY) {
        float targetY = spawnY - 0.18f * (spawnY - STOP_Y);
        float vertical = targetY - HERO_Y;
        float horizontalSquared = 150 * 150 / 2f;
        return (float) Math.sqrt(vertical * vertical + horizontalSquared);
    }
}
