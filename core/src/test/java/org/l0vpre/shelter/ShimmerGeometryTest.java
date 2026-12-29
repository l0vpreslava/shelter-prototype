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
    public void pixelGridMakesDiagonalStepsAndLeavesDistantCellsUnlit() {
        assertEquals(4, ShimmerGeometry.PIXEL_SIZE);
        assertEquals(3, ShimmerGeometry.brightness(24, 24, 0));
        assertEquals(3, ShimmerGeometry.brightness(28, 28, 0));
        assertEquals(0, ShimmerGeometry.brightness(48, 24, 0));
        assertEquals(1, ShimmerGeometry.brightness(40, 24, 0));
        assertEquals(ShimmerGeometry.brightness(24, 24, 0),
                ShimmerGeometry.brightness(24, 24, 1));
        assertEquals(0, ShimmerGeometry.brightness(112, 0, 0));
    }
}
