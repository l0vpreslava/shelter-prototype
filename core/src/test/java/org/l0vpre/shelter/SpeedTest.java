package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class SpeedTest {
    private GameSession run(int speed, int frames, float delta) {
        GameSession session = new GameSession(new java.util.Random(1), new java.util.Random(2), TestFixtures.noCrit());
        session.start();
        TestFixtures.confirmExpansion(session);
        for (int i = 1; i < speed; i++) {
            session.cycleSpeed();
        }
        assertTrue(session.startWave());
        session.getBattle().addEnemy(new MeleeEnemy(270, 500, 30, 0));
        session.getBattle().addEnemy(new MeleeEnemy(900, 304, 1000, 0));
        for (int i = 0; i < frames; i++) {
            session.update(delta, 864);
        }
        return session;
    }

    @Test
    public void equalGameTimeMatchesAcrossSpeedsAndFrameRates() {
        GameSession one = run(1, 360, 1f / 60);
        GameSession lowerFps = run(1, 180, 1f / 30);
        GameSession two = run(2, 180, 1f / 60);
        GameSession three = run(3, 120, 1f / 60);
        assertEquals(2, one.getBattle().getKills());
        assertEquals(100, one.getProgress().getGold());
        assertEquals(20, one.getProgress().getXp(), 0.001);
        for (GameSession other : new GameSession[]{lowerFps, two, three}) {
            assertEquals(one.getWave().getRemainingSpawns(), other.getWave().getRemainingSpawns());
            assertEquals(one.getBattle().getKills(), other.getBattle().getKills());
            assertEquals(one.getProgress().getGold(), other.getProgress().getGold());
            assertEquals(one.getProgress().getXp(), other.getProgress().getXp(), 0.001);
            assertEquals(one.getBarricade().getHp(), other.getBarricade().getHp());
            assertEquals(one.getBattle().getEnemies().size(), other.getBattle().getEnemies().size());
            for (int i = 0; i < one.getBattle().getEnemies().size(); i++) {
                assertEquals(one.getBattle().getEnemies().get(i).getY(),
                        other.getBattle().getEnemies().get(i).getY(), 0.001f);
                assertEquals(one.getBattle().getEnemies().get(i).getHp(),
                        other.getBattle().getEnemies().get(i).getHp());
            }
            ItemInstance first = one.getBattle().getActiveWeapons().get(0);
            ItemInstance second = other.getBattle().getActiveWeapons().get(0);
            assertEquals(one.getBattle().getCooldown(first), other.getBattle().getCooldown(second), 0.001f);
        }
    }

    @Test
    public void speedPersistsThroughPauseAndNewRunResetsIt() {
        GameSession session = new GameSession();
        session.start();
        session.cycleSpeed();
        session.cycleSpeed();
        assertEquals(3, session.getSpeed());
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        session.pause();
        session.update(5, 864);
        assertEquals(0, session.getLastSimulatedDelta(), 0);
        assertEquals(4, session.getWave().getRemainingSpawns());
        assertTrue(session.resume());
        session.update(1f / 60, 864);
        assertEquals(0.05f, session.getLastSimulatedDelta(), 0.0001f);
        session.start();
        assertEquals(1, session.getSpeed());
    }
}
