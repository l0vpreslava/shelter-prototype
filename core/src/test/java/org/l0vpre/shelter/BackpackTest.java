package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class BackpackTest {
    @Test
    public void opensExactlyTheInitialFifteenCells() {
        Backpack backpack = new Backpack();
        int count = 0;
        for (int row = 0; row < 9; row++) {
            for (int column = 0; column < 9; column++) {
                boolean expected = row >= 3 && row <= 5 && column >= 2 && column <= 6;
                assertEquals(expected, backpack.isOpen(row, column));
                if (backpack.isOpen(row, column)) {
                    count++;
                }
            }
        }
        assertEquals(15, count);
        assertFalse(backpack.isOpen(-1, 0));
        assertFalse(backpack.isOpen(0, 9));
    }

    @Test
    public void retryCreatesNewBackpack() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        Backpack old = session.getBackpack();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertNotSame(old, session.getBackpack());
        assertTrue(session.getBackpack().isOpen(3, 3));
    }
}
