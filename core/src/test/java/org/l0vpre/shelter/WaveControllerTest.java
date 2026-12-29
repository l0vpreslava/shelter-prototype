package org.l0vpre.shelter;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class WaveControllerTest {
    @Test
    public void waitsBetweenSpawnsEvenWhenNoEnemiesAreAlive() {
        Battle battle = new Battle(new Barricade(100), 270, 210, 304);
        WaveController wave = new WaveController(battle);

        wave.update(0.1f, 864);
        assertEquals(1, battle.getEnemies().size());
        assertEquals(3, wave.getRemainingSpawns());
        battle.getEnemies().get(0).takeDamage(10000);
        wave.update(0.6f, 864);
        assertTrue(battle.getEnemies().isEmpty());
        assertFalse(wave.isComplete());
        wave.update(0.11f, 864);
        assertEquals(1, battle.getEnemies().size());
        assertEquals(2, wave.getRemainingSpawns());
    }

    @Test
    public void completesOnlyAfterAllFourEnemiesDie() {
        Battle battle = new Battle(new Barricade(100), 270, 210, 304);
        WaveController wave = new WaveController(battle);

        wave.update(2.5f, 864);
        assertEquals(0, wave.getRemainingSpawns());
        assertEquals(4, battle.getEnemies().size());
        assertFalse(wave.isComplete());
        for (Enemy enemy : battle.getEnemies()) {
            enemy.takeDamage(10000);
        }
        wave.update(0.1f, 864);
        assertTrue(wave.isComplete());
        assertEquals(4, battle.getKills());
        wave.update(10, 864);
        assertTrue(wave.isComplete());
        assertEquals(4, battle.getKills());
    }
}
