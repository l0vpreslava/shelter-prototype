package org.l0vpre.shelter;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.*;

public class PierceTraitTest {
    @Test
    public void pierceBonusesAreSeparateAndGlobalReloadApplies() {
        RunProgress progress = new RunProgress();
        TraitOffer damage = new TraitOffer(TraitType.PIERCE_DAMAGE, TraitRarity.PURPLE);
        TraitOffer reload = new TraitOffer(TraitType.PIERCE_RELOAD, TraitRarity.BLUE);
        progress.applyTrait(damage);
        progress.applyTrait(reload);
        progress.applyTrait(new TraitOffer(TraitType.RELOAD, TraitRarity.BLUE));
        assertEquals(1.07f, progress.damageMultiplier(AttackCategory.PIERCE), 0.0001f);
        assertEquals(1f, progress.damageMultiplier(AttackCategory.NORMAL), 0.0001f);
        assertEquals(1f, progress.damageMultiplier(AttackCategory.AREA), 0.0001f);
        assertEquals(0.93f, progress.reloadMultiplier(AttackCategory.PIERCE), 0.0001f);
        assertEquals(0.96f, progress.reloadMultiplier(AttackCategory.NORMAL), 0.0001f);
        assertEquals(0.96f, progress.reloadMultiplier(AttackCategory.AREA), 0.0001f);
        progress.applyTrait(new TraitOffer(TraitType.AREA_DAMAGE, TraitRarity.GOLD));
        progress.applyTrait(new TraitOffer(TraitType.AREA_RELOAD, TraitRarity.GOLD));
        assertEquals(1.07f, progress.damageMultiplier(AttackCategory.PIERCE), 0.0001f);
        assertEquals(0.93f, progress.reloadMultiplier(AttackCategory.PIERCE), 0.0001f);
        assertEquals(1, progress.getTraitCount(TraitType.PIERCE_DAMAGE));
        assertEquals(1, progress.getTraitCount(TraitType.PIERCE_RELOAD));
        assertEquals("Pierce weapons", damage.appliesTo());
        assertEquals("Pierce weapons", reload.appliesTo());
        assertEquals(1, progress.getObtainedTraits().get(0).count());
    }

    @Test
    public void allTwentyOneOffersIncludeEachPierceRarity() {
        List<TraitOffer> offers = new TraitGenerator(new Random(5)).generate(21);
        assertEquals(21, new HashSet<>(offers).size());
        for (TraitRarity rarity : TraitRarity.values()) {
            assertTrue(offers.contains(new TraitOffer(TraitType.PIERCE_DAMAGE, rarity)));
            assertTrue(offers.contains(new TraitOffer(TraitType.PIERCE_RELOAD, rarity)));
        }
        assertEquals(-0.03, -new TraitOffer(TraitType.PIERCE_RELOAD, TraitRarity.BLUE).bonus(), 0.0001);
        assertEquals(-0.05, -new TraitOffer(TraitType.PIERCE_RELOAD, TraitRarity.PURPLE).bonus(), 0.0001);
        assertEquals(-0.07, -new TraitOffer(TraitType.PIERCE_RELOAD, TraitRarity.GOLD).bonus(), 0.0001);
    }
}
