package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class ExpansionStrokeTest {
    @Test
    public void oneStrokeChangesEachCellAtMostOnce() {
        Backpack backpack = new Backpack();
        ExpansionController expansion = new ExpansionController(backpack, 6);
        ExpansionStroke stroke = new ExpansionStroke(expansion, 0.5f, 0.5f);
        stroke.move(0.5f, 4.5f);
        stroke.move(0.5f, 0.5f);
        assertEquals(1, expansion.getRemaining());
        for (int column = 0; column < 5; column++) {
            assertTrue(expansion.isSelected(0, column));
            assertFalse(backpack.isOpen(0, column));
        }
        new ExpansionStroke(expansion, 0.5f, 0.5f);
        assertFalse(expansion.isSelected(0, 0));
        assertEquals(2, expansion.getRemaining());
    }

    @Test
    public void failedCellCanBeRetriedAfterFreeingBudget() {
        ExpansionController expansion = new ExpansionController(new Backpack(), 2);
        assertTrue(expansion.toggle(0, 0));
        assertTrue(expansion.toggle(0, 1));
        ExpansionStroke stroke = new ExpansionStroke(expansion, 0.5f, 2.5f);
        assertFalse(expansion.isSelected(0, 2));
        stroke.move(0.5f, 1.5f);
        assertFalse(expansion.isSelected(0, 1));
        stroke.move(0.5f, 2.5f);
        assertTrue(expansion.isSelected(0, 2));
        assertEquals(0, expansion.getRemaining());
    }

    @Test
    public void endingStrokeKeepsSelectionAndNewStrokeCanToggleIt() {
        ExpansionController expansion = new ExpansionController(new Backpack(), 6);
        new ExpansionStroke(expansion, 1.5f, 1.5f);
        assertTrue(expansion.isSelected(1, 1));
        new ExpansionStroke(expansion, 1.5f, 1.5f);
        assertFalse(expansion.isSelected(1, 1));
    }
}
