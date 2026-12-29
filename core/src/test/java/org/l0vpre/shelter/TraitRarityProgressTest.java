package org.l0vpre.shelter;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.*;

public class TraitRarityProgressTest {
    @Test
    public void provisionalWeightsShiftGraduallyAndAllRemainAvailable() {
        assertEquals(70, PrototypeBalance.traitRarityWeight(TraitRarity.BLUE, 1));
        assertEquals(25, PrototypeBalance.traitRarityWeight(TraitRarity.PURPLE, 1));
        assertEquals(5, PrototypeBalance.traitRarityWeight(TraitRarity.GOLD, 1));
        assertEquals(45, PrototypeBalance.traitRarityWeight(TraitRarity.BLUE, 50));
        assertEquals(35, PrototypeBalance.traitRarityWeight(TraitRarity.PURPLE, 50));
        assertEquals(20, PrototypeBalance.traitRarityWeight(TraitRarity.GOLD, 50));
        assertEquals(20, PrototypeBalance.traitRarityWeight(TraitRarity.BLUE, 99));
        assertEquals(45, PrototypeBalance.traitRarityWeight(TraitRarity.PURPLE, 99));
        assertEquals(35, PrototypeBalance.traitRarityWeight(TraitRarity.GOLD, 99));
        for (int wave = 1; wave <= 99; wave++) {
            for (TraitRarity rarity : TraitRarity.values()) {
                assertTrue(PrototypeBalance.traitRarityWeight(rarity, wave) > 0);
            }
        }
    }

    @Test
    public void seededChoicesStayDistinctAndIncludeEveryTypeAtBothEnds() {
        for (int wave : new int[]{1, 50, 99}) {
            for (int count : new int[]{3, 4}) {
                List<TraitOffer> a = new TraitGenerator(new Random(17)).generate(count, wave);
                List<TraitOffer> b = new TraitGenerator(new Random(17)).generate(count, wave);
                assertEquals(a, b);
                assertEquals(count, new HashSet<>(a).size());
            }
            List<TraitOffer> all = new TraitGenerator(new Random(17))
                    .generate(TraitType.values().length * TraitRarity.values().length, wave);
            assertEquals(TraitType.values().length * TraitRarity.values().length, new HashSet<>(all).size());
        }
        assertEquals(new TraitGenerator(new Random(4)).generate(4),
                new TraitGenerator(new Random(4)).generate(4, 1));
    }

    @Test
    public void unequippedScopeAndSilencerNeverAffectCriticalChance() {
        Inventory inventory = TestFixtures.inventory();
        Battle battle = new Battle(new Barricade(1000), 270, 252, 368);
        battle.setBackpack(inventory.getBackpack());
        float base = battle.getCriticalChance();
        ItemInstance silencer = new ItemInstance(PassiveItems.of("silencer"), 1);
        ItemInstance scope = new ItemInstance(PassiveItems.of("scope"), 1);
        assertTrue(inventory.addFind(silencer));
        assertTrue(inventory.addFind(scope));
        assertEquals(base, battle.getCriticalChance(), 0);
        assertTrue(inventory.toBackpack(silencer, 4, 3));
        assertTrue(inventory.toBackpack(scope, 4, 5));
        assertTrue(battle.getCriticalChance() > base);
        assertTrue(inventory.leaveHere(silencer));
        assertTrue(inventory.leaveHere(scope));
        assertEquals(base, battle.getCriticalChance(), 0);
        assertEquals(PrototypeBalance.BASE_CRIT_MULTIPLIER, battle.getCriticalMultiplier(), 0);
    }
}
