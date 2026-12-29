package org.l0vpre.shelter;

import java.lang.reflect.Field;
import org.junit.Test;
import static org.junit.Assert.*;

public class PrototypeWavesTest {
    @Test
    public void planPreservesFirstWaveAndGrowsToBoundedFinalWave() {
        WaveDefinition first = PrototypeWaves.forWave(1);
        assertEquals(new WaveDefinition(4, 120, 96, 0.8f, false), first);
        assertEquals(5, PrototypeWaves.forWave(2).enemyCount());
        WaveDefinition third = PrototypeWaves.forWave(3);
        assertEquals(6, third.enemyCount());
        assertTrue(third.rangedEnabled());
        WaveDefinition last = PrototypeWaves.forWave(99);
        assertEquals(24, last.enemyCount());
        assertEquals(4961, last.meleeHp());
        assertEquals(3969, last.rangedHp());
        assertEquals(0.31f, last.spawnInterval(), 0.0001f);
        assertThrows(IllegalArgumentException.class, () -> PrototypeWaves.forWave(0));
        assertThrows(IllegalArgumentException.class, () -> PrototypeWaves.forWave(100));
        WaveDefinition previous = first;
        for (int n = 2; n <= 99; n++) {
            WaveDefinition current = PrototypeWaves.forWave(n);
            assertTrue(current.enemyCount() >= previous.enemyCount());
            assertTrue(current.enemyCount() <= 24);
            assertTrue(current.meleeHp() >= previous.meleeHp());
            assertTrue(current.spawnInterval() <= previous.spawnInterval());
            assertTrue(current.spawnInterval() >= 0.3f);
            previous = current;
        }
    }

    @Test
    public void thirdWaveSpawnsRangedAndWaitsForEveryEnemy() {
        Battle battle = new Battle(new Barricade(100), 270, 210, 304);
        WaveController wave = new WaveController(battle, 3);
        wave.update(4, 864);
        assertEquals(0, wave.getRemainingSpawns());
        assertEquals(6, battle.getEnemies().size());
        assertEquals(1, battle.getEnemies().stream().filter(e -> e instanceof RangedEnemy).count());
        assertFalse(wave.isComplete());
        for (Enemy enemy : battle.getEnemies()) {
            enemy.takeDamage(100000);
        }
        wave.update(0.1f, 864);
        assertTrue(wave.isComplete());
        assertEquals(6, battle.getKills());
    }

    @Test
    public void lastWaveVictoryStopsBeforeChoicesAndSurvivesMenu() throws Exception {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        Field current = GameSession.class.getDeclaredField("currentWave");
        Field completed = GameSession.class.getDeclaredField("completedWaves");
        current.setAccessible(true);
        completed.setAccessible(true);
        current.setInt(session, 98);
        completed.setInt(session, 98);
        assertTrue(session.startWave());
        session.update(8, 864);
        assertEquals(0, session.getWave().getRemainingSpawns());
        for (Enemy enemy : session.getBattle().getEnemies()) {
            enemy.takeDamage(100000);
        }
        session.update(0.1f, 864);
        assertEquals(GameSession.State.VICTORY, session.getState());
        assertTrue(session.getProgress().hasPendingLevel());
        RunResult result = session.getResult();
        assertTrue(result.victory());
        assertEquals(99, result.reachedWave());
        assertEquals(99, result.completedWaves());
        assertEquals(24, result.kills());
        assertEquals(99 * 100L + 24 * 10L, result.score());
        session.update(10, 864);
        assertSame(result, session.getResult());
        assertFalse(session.startWave());
        session.menu();
        assertSame(result, session.getResult());
        session.start();
        assertNull(session.getResult());
    }
}
