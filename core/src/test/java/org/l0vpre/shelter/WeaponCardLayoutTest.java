package org.l0vpre.shelter;

import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class WeaponCardLayoutTest {
    @Test
    public void cardsFitInTwoRowsWithoutOverlap() {
        for (int count = 1; count <= 16; count++) {
            for (int i = 0; i < count; i++) {
                WeaponCardLayout.Position a = WeaponCardLayout.position(i, count);
                assertTrue(a.x() >= 16);
                assertTrue(a.x() + WeaponCardLayout.SIZE <= 524);
                assertTrue(a.y() >= CombatLayout.PANEL_Y);
                assertTrue(a.y() + WeaponCardLayout.SIZE <= CombatLayout.PANEL_Y + CombatLayout.PANEL_HEIGHT);
                for (int j = 0; j < i; j++) {
                    WeaponCardLayout.Position b = WeaponCardLayout.position(j, count);
                    assertTrue(a.x() >= b.x() + WeaponCardLayout.SIZE
                            || b.x() >= a.x() + WeaponCardLayout.SIZE
                            || a.y() >= b.y() + WeaponCardLayout.SIZE
                            || b.y() >= a.y() + WeaponCardLayout.SIZE);
                }
            }
        }
    }

    @Test
    public void cooldownCoversCorrectAreaAndStaysInsideSquare() {
        for (float fraction : new float[] {0, 0.25f, 0.5f, 0.75f, 1}) {
            List<float[]> triangles = SquareCooldown.triangles(10, 20, 100, fraction);
            float area = 0;
            for (float[] t : triangles) {
                for (int i = 0; i < t.length; i += 2) {
                    assertTrue(t[i] >= 9.999f && t[i] <= 110.001f);
                    assertTrue(t[i + 1] >= 19.999f && t[i + 1] <= 120.001f);
                }
                area += Math.abs((t[2] - t[0]) * (t[5] - t[1])
                        - (t[4] - t[0]) * (t[3] - t[1])) / 2;
            }
            assertEquals(10000 * fraction, area, 0.01f);
        }
    }
}
