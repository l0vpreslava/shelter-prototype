package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class SupplyTest {
    @Test
    public void preparationFreezesAndOffersCanBeTakenOnce() {
        GameSession session = new GameSession();
        session.start();
        assertEquals(GameSession.State.PREPARING, session.getState());
        session.update(10, 864);
        assertTrue(session.getBattle().getEnemies().isEmpty());
        assertTrue(session.getSupply().take(0, session.getInventory()));
        assertFalse(session.getSupply().take(0, session.getInventory()));
        assertTrue(session.startWave());
        assertNull(session.getSupply().getOffer(1));
        assertNull(session.getSupply().getOffer(2));
    }

    @Test
    public void fullShelfKeepsOfferAndNoWeaponBlocksStart() {
        GameSession session = new GameSession();
        session.start();
        ItemInstance pistol = session.getBackpack().itemAt(3, 3);
        assertTrue(session.getInventory().toShelf(pistol));
        for (int i = 0; i < 3; i++) {
            assertTrue(session.getSupply().take(i, session.getInventory()));
        }
        SupplyController more = new SupplyController();
        assertTrue(more.take(0, session.getInventory()));
        assertTrue(more.take(1, session.getInventory()));
        assertFalse(more.take(2, session.getInventory()));
        assertNotNull(more.getOffer(2));
        assertFalse(session.startWave());
        assertEquals(GameSession.State.PREPARING, session.getState());
    }

    @Test
    public void nextSupplyKeepsRunAndCreatesFreshWave() {
        GameSession session = new GameSession();
        session.start();
        assertTrue(session.startWave());
        session.getBarricade().takeDamage(10);
        session.update(2.5f, 864);
        assertTrue(session.useAbility());
        assertEquals(GameSession.State.WAVE_COMPLETE, session.getState());
        Battle oldBattle = session.getBattle();
        Inventory oldInventory = session.getInventory();
        session.openSupply();
        assertEquals(GameSession.State.PREPARING, session.getState());
        assertSame(oldBattle, session.getBattle());
        assertSame(oldInventory, session.getInventory());
        assertEquals(90, session.getBarricade().getHp());
        assertEquals(4, session.getBattle().getKills());
        assertEquals(15, session.getAbilityCooldown(), 0);
        assertTrue(session.startWave());
        assertEquals(4, session.getWave().getRemainingSpawns());
    }
}
