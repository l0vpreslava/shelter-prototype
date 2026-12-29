package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class SupplyTest {
    @Test
    public void preparationFreezesAndUnclaimedFindsAreDiscarded() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertEquals(GameSession.State.PREPARING, session.getState());
        session.update(10, 864);
        assertTrue(session.getBattle().getEnemies().isEmpty());
        assertEquals(3, session.getInventory().getFinds().size());
        ItemInstance item = session.getInventory().getFinds().get(0);
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                session.getBackpack().openCell(row, column);
            }
        }
        assertTrue(session.getInventory().autoPlace(item));
        assertTrue(session.startWave());
        assertTrue(session.getInventory().getFinds().isEmpty());
        assertTrue(session.getBackpack().getPlacements().stream().anyMatch(placement -> placement.item() == item));
    }

    @Test
    public void noWeaponBlocksStartWithoutDiscardingFinds() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        ItemInstance pistol = session.getBackpack().itemAt(3, 3);
        assertTrue(session.getInventory().leaveHere(pistol));
        assertFalse(session.startWave());
        assertEquals(4, session.getInventory().getFinds().size());
        assertEquals(GameSession.State.PREPARING, session.getState());
    }

    @Test
    public void nextSupplyKeepsRunAndCreatesFreshWave() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        session.getBarricade().takeDamage(10);
        session.update(2.5f, 864);
        assertTrue(session.useAbility());
        TestFixtures.resolveChoices(session);
        assertEquals(GameSession.State.PREPARING, session.getState());
        Battle oldBattle = session.getBattle();
        Inventory oldInventory = session.getInventory();
        assertEquals(GameSession.State.PREPARING, session.getState());
        assertSame(oldBattle, session.getBattle());
        assertSame(oldInventory, session.getInventory());
        assertEquals(990, session.getBarricade().getHp());
        assertEquals(4, session.getBattle().getKills());
        assertEquals(15, session.getAbilityCooldown(), 0);
        assertTrue(session.startWave());
        assertEquals(5, session.getWave().getRemainingSpawns());
    }
}
