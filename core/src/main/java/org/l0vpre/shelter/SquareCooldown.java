package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.List;

public final class SquareCooldown {
    private SquareCooldown() {
    }

    public static List<float[]> triangles(float x, float y, float size, float remaining) {
        List<float[]> result = new ArrayList<>();
        float steps = Math.max(0, Math.min(1, remaining)) * 8;
        float centerX = x + size / 2;
        float centerY = y + size / 2;
        for (int step = 0; step < 8 && step < steps; step++) {
            double start = Math.PI * step / 4;
            double end = Math.PI * Math.min(step + 1, steps) / 4;
            float[] a = edge(centerX, centerY, size / 2, start);
            float[] b = edge(centerX, centerY, size / 2, end);
            result.add(new float[] {centerX, centerY, a[0], a[1], b[0], b[1]});
        }
        return result;
    }

    private static float[] edge(float x, float y, float half, double angle) {
        float dx = (float) Math.sin(angle);
        float dy = (float) Math.cos(angle);
        float scale = half / Math.max(Math.abs(dx), Math.abs(dy));
        return new float[] {x + dx * scale, y + dy * scale};
    }
}
