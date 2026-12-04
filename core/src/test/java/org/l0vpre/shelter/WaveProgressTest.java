package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class WaveProgressTest {
    private void finishWave(GameSession session) {
        session.update(2.5f, 864);
        for (Enemy enemy : session.getBattle().getEnemies()) {
            enemy.takeDamage(15);
        }
        session.update(0.1f, 864);
        TestFixtures.resolveChoices(session);
    }

    @Test
    public void pulseCompletesWaveOnlyOnce() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        session.update(2.5f, 864);
        assertTrue(session.useAbility());
        TestFixtures.resolveChoices(session);
        assertEquals(GameSession.State.WAVE_COMPLETE, session.getState());
        assertEquals(1, session.getCompletedWaves());
        assertFalse(session.useAbility());
        session.update(5, 864);
        assertEquals(1, session.getCompletedWaves());
    }

    @Test
    public void completedAndReachedWavesStaySeparate() {
        GameSession session = new GameSession();
        session.start();
        assertEquals(0, session.getCurrentWave());
        assertEquals(0, session.getCompletedWaves());
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        assertEquals(1, session.getCurrentWave());
        session.pause();
        session.update(10, 864);
        assertEquals(1, session.getCurrentWave());
        session.resume();
        finishWave(session);
        assertEquals(1, session.getCompletedWaves());
        session.update(10, 864);
        assertEquals(1, session.getCompletedWaves());
        session.openSupply();
        assertEquals(1, session.getCurrentWave());
        assertTrue(session.startWave());
        assertFalse(session.startWave());
        assertEquals(2, session.getCurrentWave());
        session.getBarricade().takeDamage(100);
        session.update(0.1f, 864);
        assertEquals(GameSession.State.GAME_OVER, session.getState());
        assertEquals(2, session.getCurrentWave());
        assertEquals(1, session.getCompletedWaves());
        session.update(10, 864);
        assertEquals(1, session.getCompletedWaves());
        session.menu();
        session.start();
        assertEquals(GameSession.State.EXPANDING, session.getState());
        assertEquals(0, session.getCurrentWave());
        assertEquals(0, session.getCompletedWaves());
    }
}
