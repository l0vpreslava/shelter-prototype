package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class ExpansionTest {
    @Test
    public void previewResetAndConfirmationPreserveExistingCellsAndWeapon() {
        Backpack backpack = new Backpack();
        ItemInstance pistol = backpack.itemAt(3, 3);
        ExpansionController expansion = new ExpansionController(backpack);
        assertTrue(expansion.toggle(8, 8));
        assertFalse(backpack.isOpen(8, 8));
        expansion.reset();
        assertFalse(expansion.isSelected(8, 8));
        assertSame(pistol, backpack.itemAt(3, 3));
        for (int column = 0; column < 6; column++) {
            assertTrue(expansion.toggle(8, column));
        }
        assertFalse(expansion.toggle(0, 0));
        assertTrue(expansion.confirm());
        assertFalse(expansion.confirm());
        for (int column = 0; column < 6; column++) {
            assertTrue(backpack.isOpen(8, column));
        }
        assertFalse(backpack.isOpen(0, 0));
        assertSame(pistol, backpack.itemAt(3, 3));
    }

    @Test
    public void initialExpansionBlocksBattleUntilTwelveAreConfirmed() {
        GameSession session = new GameSession();
        session.start();
        assertEquals(GameSession.State.EXPANDING, session.getState());
        assertFalse(session.startWave());
        assertFalse(session.confirmExpansion());
        assertEquals(12, session.getExpansion().getRemaining());
        session.update(10, 864);
        assertTrue(session.getBattle().getEnemies().isEmpty());
        for (int column = 0; column < 6; column++) {
            session.getExpansion().toggle(8, column);
        }
        assertFalse(session.confirmExpansion());
        for (int column = 0; column < 6; column++) {
            session.getExpansion().toggle(7, column);
        }
        assertTrue(session.confirmExpansion());
        assertEquals(GameSession.State.PREPARING, session.getState());
        assertEquals(3, session.getInventory().getFinds().size());
        assertFalse(session.confirmExpansion());
        assertTrue(ExpansionController.isExpansionLevel(1));
        assertTrue(ExpansionController.isExpansionLevel(30));
        assertFalse(ExpansionController.isExpansionLevel(29));
    }
}
