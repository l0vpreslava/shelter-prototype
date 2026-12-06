package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class TraitChoiceLayoutTest {
    @Test
    public void offersAndButtonsFitWithinCenteredPanelWithoutOverlaps() {
        for (float height : new float[] {960, 1200, 1400}) {
            for (int count : new int[] {3, 4}) {
                TraitChoiceLayout layout = new TraitChoiceLayout(height, count);
                assertEquals(height / 2, layout.panel.y() + layout.panel.height() / 2, 0.001f);
                assertEquals(40, layout.panel.x(), 0);
                assertEquals(460, layout.panel.width(), 0);
                assertTrue(layout.panel.y() >= 0);
                for (int i = 0; i < count; i++) {
                    TraitChoiceLayout.Rect rect = layout.offer(i);
                    assertTrue(layout.panel.contains(rect.x(), rect.y()));
                    assertTrue(layout.panel.contains(rect.x() + rect.width(), rect.y() + rect.height()));
                    assertTrue(rect.contains(rect.x() + rect.width() / 2, rect.y() + rect.height() / 2));
                    assertTrue(rect.y() > layout.inventory.y() + layout.inventory.height());
                    if (i > 0) {
                        assertTrue(rect.y() + rect.height() < layout.offer(i - 1).y());
                    }
                }
                assertTrue(layout.inventory.x() + layout.inventory.width() < layout.obtained.x());
                assertTrue(layout.select.y() + layout.select.height() < layout.inventory.y());
                assertFalse(layout.offer(0).contains(10, height / 2));
                assertFalse(layout.inventory.contains(layout.obtained.x() + 10, layout.obtained.y() + 10));
            }
        }
    }
}
