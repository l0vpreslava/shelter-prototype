package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class AbilityTest {
    @Test
    public void pulseKillsAllLivingEnemiesOnce() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        session.getBattle().addEnemy(new MeleeEnemy(900, 600));
        session.getBattle().addEnemy(new RangedEnemy(900, 600));
        assertTrue(session.useAbility());
        assertEquals(2, session.getBattle().getKills());
        assertTrue(session.getBattle().getEnemies().isEmpty());
        assertFalse(session.useAbility());
        session.update(0.1f, 864);
        assertEquals(2, session.getBattle().getKills());
    }

    @Test
    public void cooldownFreezesOnPauseAndRetryResets() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        assertTrue(session.useAbility());
        session.pause();
        session.update(10, 864);
        assertEquals(15, session.getAbilityCooldown(), 0);
        assertFalse(session.useAbility());
        session.resume();
        session.update(5, 864);
        assertEquals(10, session.getAbilityCooldown(), 0.001f);
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        assertEquals(0, session.getAbilityCooldown(), 0);
        assertTrue(session.useAbility());
        session.menu();
        assertFalse(session.useAbility());
    }

    @Test
    public void pulseEndsWaveOnlyAfterAllSpawns() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        session.update(2.5f, 864);
        assertTrue(session.useAbility());
        assertEquals(4, session.getBattle().getKills());
        TestFixtures.resolveChoices(session);
        assertEquals(GameSession.State.WAVE_COMPLETE, session.getState());
        assertFalse(session.useAbility());
        session.update(20, 864);
        assertEquals(4, session.getBattle().getKills());
    }
}
