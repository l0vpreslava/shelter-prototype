package org.l0vpre.shelter;

/** A short accelerating sweep on a shared world-coordinate pixel grid. */
public final class ShimmerGeometry {
    public static final float DURATION = 0.55f;
    public static final int PIXEL_SIZE = 4;
    public static final float OUTER_HALF_WIDTH = 18;

    private ShimmerGeometry() {
    }

    public static float progress(float elapsed) {
        float phase = Math.max(0, elapsed) % DURATION / DURATION;
        return 0.3f * phase + 0.7f * phase * phase;
    }

    /** Returns the brightness of a world-aligned pixel block, from zero to three. */
    public static int brightness(int gridX, int gridY, float center) {
        float quantizedCenter = Math.round(center / PIXEL_SIZE) * PIXEL_SIZE;
        float distance = Math.abs(gridX - gridY - quantizedCenter);
        if (distance <= 6) {
            return 3;
        }
        if (distance <= 11) {
            return 2;
        }
        if (distance <= OUTER_HALF_WIDTH) {
            return 1;
        }
        return 0;
    }
}
