package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.*;

public class SeededSessionTest {
    private List<String> finds(GameSession session) {
        List<String> values = new ArrayList<>();
        for (ItemInstance item : session.getInventory().getFinds()) {
            values.add(item.getDefinition().getId() + ":" + item.getQuality());
        }
        return values;
    }

    @Test
    public void equalSeedsAndActionsProduceSameOffersAcrossShops() {
        GameSession a = new GameSession(new Random(1), new Random(10001));
        GameSession b = new GameSession(new Random(1), new Random(10001));
        for (GameSession session : new GameSession[] {a, b}) {
            session.start();
            TestFixtures.confirmExpansion(session);
        }
        assertEquals(finds(a), finds(b));
        assertTrue(a.refreshFinds());
        assertTrue(b.refreshFinds());
        assertEquals(finds(a), finds(b));
        assertTrue(a.startWave());
        assertTrue(b.startWave());
        a.update(2.5f, CombatLayout.spawnY(960));
        b.update(2.5f, CombatLayout.spawnY(960));
        for (int i = 0; i < 2; i++) {
            a.getProgress().rewardKill();
            b.getProgress().rewardKill();
        }
        assertTrue(a.useAbility());
        assertTrue(b.useAbility());
        assertEquals(GameSession.State.CHOOSING_TRAIT, a.getState());
        while (a.getState() == GameSession.State.CHOOSING_TRAIT) {
            assertEquals(a.getTraitOffers(), b.getTraitOffers());
            assertTrue(a.selectTrait(0));
            assertTrue(b.selectTrait(0));
            assertTrue(a.confirmTrait());
            assertTrue(b.confirmTrait());
        }
        assertEquals(GameSession.State.PREPARING, a.getState());
        assertEquals(a.getState(), b.getState());
        assertEquals(finds(a), finds(b));
        assertTrue(a.refreshFinds());
        assertTrue(b.refreshFinds());
        assertEquals(finds(a), finds(b));

        GameSession ordinary = new GameSession();
        ordinary.start();
        TestFixtures.confirmExpansion(ordinary);
        assertEquals(GameSession.State.PREPARING, ordinary.getState());
        assertEquals(3, ordinary.getInventory().getFinds().size());
        assertTrue(ordinary.startWave());
    }
}
