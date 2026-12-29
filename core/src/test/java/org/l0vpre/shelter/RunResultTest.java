package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class RunResultTest {
    @Test
    public void defeatCapturesOneSnapshotAndRetainsItUntilNewRun() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        session.getBattle().addEnemy(new MeleeEnemy(900, 600, 15, 0));
        assertTrue(session.useAbility());
        assertEquals(1, session.getBattle().getKills());
        session.getBarricade().takeDamage(998);
        session.getBattle().addEnemy(new MeleeEnemy(120, CombatLayout.STOP_Y, 1000, 0));
        session.update(1.1f, CombatLayout.spawnY(960));
        assertEquals(GameSession.State.GAME_OVER, session.getState());
        RunResult result = session.getResult();
        assertEquals(new RunResult(false, 1, 0, 1, 50), result);
        session.update(10, CombatLayout.spawnY(1400));
        assertSame(result, session.getResult());
        session.menu();
        assertSame(result, session.getResult());
        session.start();
        assertNull(session.getResult());
    }

    @Test
    public void quittingOrPausingDoesNotCreateResult() {
        GameSession session = new GameSession();
        assertNull(session.getResult());
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        session.pause();
        session.update(1, CombatLayout.spawnY(960));
        assertNull(session.getResult());
        session.menu();
        assertNull(session.getResult());
    }

    @Test
    public void defeatDetectedByAbilityAlsoCapturesResult() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        session.getBarricade().takeDamage(1000);
        assertFalse(session.useAbility());
        assertEquals(new RunResult(false, 1, 0, 0, 0), session.getResult());
        assertEquals(GameSession.State.GAME_OVER, session.getState());
    }
}
