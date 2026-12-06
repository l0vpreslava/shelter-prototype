package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.List;

/** A short accelerating sweep, clipped to one occupied grid cell. */
public final class ShimmerGeometry {
    public static final float DURATION = 0.55f;

    private ShimmerGeometry() {
    }

    public static float progress(float elapsed) {
        float phase = Math.max(0, elapsed) % DURATION / DURATION;
        return 0.3f * phase + 0.7f * phase * phase;
    }

    public static float[] clip(float x, float y, float size, float center, float halfWidth) {
        List<float[]> polygon = new ArrayList<>();
        polygon.add(new float[]{x, y});
        polygon.add(new float[]{x + size, y});
        polygon.add(new float[]{x + size, y + size});
        polygon.add(new float[]{x, y + size});
        polygon = clipEdge(polygon, center - halfWidth, true);
        polygon = clipEdge(polygon, center + halfWidth, false);
        float[] result = new float[polygon.size() * 2];
        for (int i = 0; i < polygon.size(); i++) {
            result[i * 2] = polygon.get(i)[0];
            result[i * 2 + 1] = polygon.get(i)[1];
        }
        return result;
    }

    private static List<float[]> clipEdge(List<float[]> input, float boundary, boolean keepAbove) {
        List<float[]> output = new ArrayList<>();
        if (input.isEmpty()) {
            return output;
        }
        float[] previous = input.get(input.size() - 1);
        for (float[] current : input) {
            float currentDistance = current[0] - current[1] - boundary;
            float previousDistance = previous[0] - previous[1] - boundary;
            boolean currentInside = keepAbove ? currentDistance >= 0 : currentDistance <= 0;
            boolean previousInside = keepAbove ? previousDistance >= 0 : previousDistance <= 0;
            if (currentInside != previousInside) {
                float fraction = previousDistance / (previousDistance - currentDistance);
                output.add(new float[]{previous[0] + fraction * (current[0] - previous[0]),
                        previous[1] + fraction * (current[1] - previous[1])});
            }
            if (currentInside) {
                output.add(current);
            }
            previous = current;
        }
        return output;
    }
}
