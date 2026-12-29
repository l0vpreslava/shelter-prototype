package org.l0vpre.shelter;

import java.lang.reflect.Field;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class WaveExpansionTest {
    private void resolveTraits(GameSession session) {
        while (session.getState() == GameSession.State.CHOOSING_TRAIT) {
            assertTrue(session.selectTrait(0));
            assertTrue(session.confirmTrait());
        }
    }

    @Test
    public void xpLevelThirtyOnFirstWaveDoesNotExpand() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        for (int i = 0; i < 800; i++) {
            session.getProgress().rewardKill();
        }
        session.update(0.1f, 864);
        assertEquals(30, session.getProgress().getLevel());
        resolveTraits(session);
        assertEquals(GameSession.State.PLAYING, session.getState());
        assertEquals(0, session.getCompletedWaves());
    }

    @Test
    public void waveCompletionWithoutNewLevelsImmediatelyOpensShop() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        for (int i = 0; i < 800; i++) {
            session.getProgress().rewardKill();
        }
        session.update(0.1f, 864);
        resolveTraits(session);
        session.update(2.5f, 864);
        for (Enemy enemy : session.getBattle().getEnemies()) {
            enemy.takeDamage(enemy.getHp());
        }
        session.update(0.1f, 864);
        assertEquals(GameSession.State.PREPARING, session.getState());
        assertEquals(1, session.getCompletedWaves());
        assertEquals(3, session.getInventory().getFinds().size());
        session.update(10, 864);
        assertEquals(3, session.getInventory().getFinds().size());
    }

    @Test
    public void beforeWaveFourExpandsOnceThenEntersShop() throws Exception {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        Field wave = GameSession.class.getDeclaredField("currentWave");
        Field completed = GameSession.class.getDeclaredField("completedWaves");
        wave.setAccessible(true);
        completed.setAccessible(true);
        wave.setInt(session, 2);
        completed.setInt(session, 2);
        assertTrue(session.startWave());
        assertEquals(3, session.getCurrentWave());
        session.update(5, 864);
        assertEquals(0, session.getWave().getRemainingSpawns());
        for (Enemy enemy : session.getBattle().getEnemies()) {
            enemy.takeDamage(1000);
        }
        session.update(0.1f, 864);
        assertEquals(3, session.getCompletedWaves());
        resolveTraits(session);
        assertEquals(GameSession.State.EXPANDING, session.getState());
        assertEquals(4, session.getExpansionWave());
        assertEquals(6, session.getExpansion().getRemaining());
        assertTrue(session.getInventory().getFinds().isEmpty());
        session.pause();
        assertEquals(GameSession.State.PAUSED, session.getState());
        assertFalse(session.confirmExpansion());
        assertTrue(session.resume());
        TestFixtures.resolveChoices(session);
        assertEquals(GameSession.State.PREPARING, session.getState());
        assertEquals(3, session.getInventory().getFinds().size());
        session.update(20, 864);
        assertEquals(3, session.getInventory().getFinds().size());
        assertFalse(session.confirmExpansion());
        assertTrue(session.startWave());
        assertEquals(4, session.getCurrentWave());
    }

    @Test
    public void pausePreservesPreparationAndSelectedTrait() {
        GameSession session = new GameSession();
        session.start();
        session.getExpansion().toggle(8, 8);
        session.pause();
        assertFalse(session.confirmExpansion());
        assertTrue(session.resume());
        assertEquals(GameSession.State.EXPANDING, session.getState());
        assertTrue(session.getExpansion().isSelected(8, 8));
        session.getExpansion().toggle(8, 8);
        TestFixtures.confirmExpansion(session);
        session.pause();
        assertFalse(session.startWave());
        assertTrue(session.resume());
        assertEquals(GameSession.State.PREPARING, session.getState());
        assertTrue(session.startWave());
        session.update(2.5f, 864);
        session.getProgress().rewardKill();
        session.getProgress().rewardKill();
        assertTrue(session.useAbility());
        assertEquals(GameSession.State.CHOOSING_TRAIT, session.getState());
        assertTrue(session.selectTrait(2));
        List<TraitOffer> offers = session.getTraitOffers();
        session.pause();
        assertFalse(session.confirmTrait());
        assertTrue(session.resume());
        assertSame(offers, session.getTraitOffers());
        assertEquals(2, session.getSelectedTrait());
    }
}
