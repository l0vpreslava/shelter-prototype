package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class ShimmerGeometryTest {
    @Test
    public void sweepStartsMovingAndAccelerates() {
        float a = ShimmerGeometry.progress(0);
        float b = ShimmerGeometry.progress(0.1f);
        float c = ShimmerGeometry.progress(0.2f);
        float d = ShimmerGeometry.progress(0.3f);
        assertTrue(b > a);
        assertTrue(c - b > b - a);
        assertTrue(d - c > c - b);
        assertEquals(0, ShimmerGeometry.progress(ShimmerGeometry.DURATION), 0.0001f);
    }

    @Test
    public void diagonalBandStaysWithinOccupiedCellAndSkipsDistantEmptyCell() {
        float[] vertices = ShimmerGeometry.clip(0, 0, 52, 0, 4);
        assertTrue(vertices.length >= 6);
        boolean diagonalEdge = false;
        for (int i = 0; i < vertices.length; i += 2) {
            float x = vertices[i];
            float y = vertices[i + 1];
            assertTrue(x >= 0 && x <= 52 && y >= 0 && y <= 52);
            assertTrue(Math.abs(x - y) <= 4.001f);
            int next = (i + 2) % vertices.length;
            if (Math.abs(x - y - (vertices[next] - vertices[next + 1])) < 0.001f
                    && Math.abs(x - vertices[next]) > 1 && Math.abs(y - vertices[next + 1]) > 1) {
                diagonalEdge = true;
            }
        }
        assertTrue(diagonalEdge);
        assertEquals(0, ShimmerGeometry.clip(112, 0, 52, 0, 4).length);
    }
}
