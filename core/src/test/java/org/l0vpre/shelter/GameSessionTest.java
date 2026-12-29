package org.l0vpre.shelter;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

public class GameSessionTest {
    @Test
    public void pauseAndMenuFreezeWaveAndBattle() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        session.update(0.1f, 864);
        Enemy enemy = session.getBattle().getEnemies().get(0);
        float position = enemy.getY();
        int remaining = session.getWave().getRemainingSpawns();

        session.pause();
        session.update(10, 864);
        assertEquals(position, enemy.getY(), 0);
        assertEquals(remaining, session.getWave().getRemainingSpawns());
        session.resume();
        session.update(0.1f, 864);
        assertTrue(enemy.getY() < position);
        session.menu();
        position = enemy.getY();
        session.update(10, 864);
        assertEquals(position, enemy.getY(), 0);
    }

    @Test
    public void retryCreatesFreshRun() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        Battle oldBattle = session.getBattle();
        session.update(1, 864);
        session.getBarricade().takeDamage(1000);
        session.update(0.1f, 864);
        assertEquals(GameSession.State.GAME_OVER, session.getState());

        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        assertNotSame(oldBattle, session.getBattle());
        assertEquals(1000, session.getBarricade().getHp());
        assertEquals(0, session.getBattle().getKills());
        assertEquals(4, session.getWave().getRemainingSpawns());
        assertTrue(session.getBattle().getEnemies().isEmpty());
        assertEquals(GameSession.State.PLAYING, session.getState());
    }

    @Test
    public void waveCompletionIsResultScreen() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        session.update(2.5f, 864);
        for (Enemy enemy : session.getBattle().getEnemies()) {
            enemy.takeDamage(enemy.getHp());
        }
        session.update(0.1f, 864);
        TestFixtures.resolveChoices(session);
        assertEquals(GameSession.State.PREPARING, session.getState());
        session.menu();
        assertEquals(GameSession.State.MENU, session.getState());
    }
}
