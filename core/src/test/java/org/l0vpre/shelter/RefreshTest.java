package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class RefreshTest {
    @Test
    public void refreshReplacesFindsButKeepsBackpackAndHasThreeUses() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        ItemInstance pistol = session.getBackpack().itemAt(3, 3);
        ItemInstance oldFind = session.getInventory().getFinds().get(0);
        assertTrue(session.refreshFinds());
        assertFalse(session.getInventory().getFinds().contains(oldFind));
        assertSame(pistol, session.getBackpack().itemAt(3, 3));
        assertEquals(3, session.getInventory().getFinds().size());
        assertTrue(session.refreshFinds());
        assertTrue(session.refreshFinds());
        assertEquals(0, session.getRefreshesRemaining());
        ItemInstance finalFind = session.getInventory().getFinds().get(0);
        assertFalse(session.refreshFinds());
        assertSame(finalFind, session.getInventory().getFinds().get(0));
    }

    @Test
    public void attemptsPersistBetweenWavesAndResetOnRetry() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.refreshFinds());
        assertTrue(session.startWave());
        assertFalse(session.refreshFinds());
        session.pause();
        assertFalse(session.refreshFinds());
        session.resume();
        session.update(2.5f, 864);
        assertTrue(session.useAbility());
        TestFixtures.resolveChoices(session);
        assertEquals(GameSession.State.WAVE_COMPLETE, session.getState());
        assertFalse(session.refreshFinds());
        session.openSupply();
        assertEquals(2, session.getRefreshesRemaining());
        assertTrue(session.refreshFinds());
        session.start();
        TestFixtures.confirmExpansion(session);
        assertEquals(3, session.getRefreshesRemaining());
    }
}
