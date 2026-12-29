package org.l0vpre.shelter;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.*;

public class TraitOfferTest {
    @Test
    public void generatorReturnsDistinctReadonlyOffersAndValidatesCount() {
        TraitGenerator generator = new TraitGenerator(new Random(5));
        for (int count : new int[]{3, 4, 21}) {
            List<TraitOffer> offers = generator.generate(count);
            assertEquals(count, offers.size());
            assertEquals(count, new HashSet<>(offers).size());
            assertThrows(UnsupportedOperationException.class, () -> offers.clear());
        }
        assertThrows(IllegalArgumentException.class, () -> generator.generate(-1));
        assertThrows(IllegalArgumentException.class, () -> generator.generate(22));
    }

    @Test
    public void bonusesAddByTypeAndRarity() {
        RunProgress progress = new RunProgress();
        for (TraitRarity rarity : TraitRarity.values()) {
            progress.applyTrait(new TraitOffer(TraitType.NORMAL_DAMAGE, rarity));
            progress.applyTrait(new TraitOffer(TraitType.XP_GAIN, rarity));
        }
        progress.applyTrait(new TraitOffer(TraitType.AREA_DAMAGE, TraitRarity.PURPLE));
        assertEquals(1.22f, progress.damageMultiplier(AttackCategory.NORMAL), 0.0001f);
        assertEquals(1.07f, progress.damageMultiplier(AttackCategory.AREA), 0.0001f);
        progress.rewardKill();
        assertEquals(12.2, progress.getXp(), 0.0001);
        assertEquals(3, progress.getTraitCount(TraitType.NORMAL_DAMAGE));
    }

    @Test
    public void offersStayStableUntilNextQueuedLevel() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        session.update(2.5f, 864);
        for (int i = 0; i < 10; i++) {
            session.getProgress().rewardKill();
        }
        assertTrue(session.useAbility());
        assertEquals(GameSession.State.CHOOSING_TRAIT, session.getState());
        List<TraitOffer> offers = session.getTraitOffers();
        assertEquals(4, offers.size());
        assertTrue(session.selectTrait(3));
        session.update(10, 864);
        assertSame(offers, session.getTraitOffers());
        assertTrue(session.selectTrait(0));
        assertSame(offers, session.getTraitOffers());
        assertTrue(session.confirmTrait());
        assertEquals(GameSession.State.CHOOSING_TRAIT, session.getState());
        assertNotSame(offers, session.getTraitOffers());
        assertEquals(-1, session.getSelectedTrait());
    }
}
