package org.l0vpre.shelter;

import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class ObtainedTraitTest {
    @Test
    public void groupsByTypeAndRarityInFirstObtainedOrderWithImmutableSnapshot() {
        RunProgress progress = new RunProgress();
        TraitOffer blue = new TraitOffer(TraitType.NORMAL_DAMAGE, TraitRarity.BLUE);
        TraitOffer purple = new TraitOffer(TraitType.NORMAL_DAMAGE, TraitRarity.PURPLE);
        TraitOffer other = new TraitOffer(TraitType.AREA_DAMAGE, TraitRarity.BLUE);
        progress.applyTrait(blue);
        progress.applyTrait(purple);
        progress.applyTrait(other);
        List<ObtainedTrait> snapshot = progress.getObtainedTraits();
        progress.applyTrait(new TraitOffer(TraitType.NORMAL_DAMAGE, TraitRarity.BLUE));
        assertEquals(List.of(new ObtainedTrait(blue, 1), new ObtainedTrait(purple, 1),
                new ObtainedTrait(other, 1)), snapshot);
        assertEquals(List.of(new ObtainedTrait(blue, 2), new ObtainedTrait(purple, 1),
                new ObtainedTrait(other, 1)), progress.getObtainedTraits());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.clear());
        assertEquals(3, progress.getTraitCount(TraitType.NORMAL_DAMAGE));
    }

    @Test
    public void selectionAndViewingDoNotApplyTraitUntilConfirmedAndNewRunClears() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        session.update(2.5f, CombatLayout.spawnY(960));
        session.getProgress().rewardKill();
        session.getProgress().rewardKill();
        assertTrue(session.useAbility());
        assertEquals(GameSession.State.CHOOSING_TRAIT, session.getState());
        TraitOffer offer = session.getTraitOffers().get(0);
        assertTrue(session.selectTrait(0));
        assertTrue(session.getProgress().getObtainedTraits().isEmpty());
        assertEquals(0, session.getProgress().getTraitCount(offer.type()));
        assertTrue(session.confirmTrait());
        assertEquals(List.of(new ObtainedTrait(offer, 1)), session.getProgress().getObtainedTraits());
        session.start();
        assertTrue(session.getProgress().getObtainedTraits().isEmpty());
    }

    @Test
    public void descriptionsReflectEachEffectAndRarity() {
        assertEquals("Normal weapons", new TraitOffer(TraitType.NORMAL_DAMAGE, TraitRarity.BLUE).appliesTo());
        assertEquals("AoE weapons", new TraitOffer(TraitType.AREA_DAMAGE, TraitRarity.BLUE).appliesTo());
        assertEquals("AoE weapons", new TraitOffer(TraitType.AREA_RELOAD, TraitRarity.BLUE).appliesTo());
        assertEquals("All weapons", new TraitOffer(TraitType.RELOAD, TraitRarity.BLUE).appliesTo());
        assertEquals("All kills", new TraitOffer(TraitType.XP_GAIN, TraitRarity.BLUE).appliesTo());
        for (TraitType type : TraitType.values()) {
            for (TraitRarity rarity : TraitRarity.values()) {
                TraitOffer offer = new TraitOffer(type, rarity);
                assertTrue(offer.description().contains(Math.round(offer.bonus() * 100) + "%"));
                assertFalse(offer.title().contains("%"));
                assertTrue(offer.label().startsWith(offer.title()));
            }
        }
    }
}
