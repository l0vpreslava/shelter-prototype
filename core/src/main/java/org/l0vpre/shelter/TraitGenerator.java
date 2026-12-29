package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class TraitGenerator {
    private final Random random;

    public TraitGenerator(Random random) {
        this.random = random;
    }

    public List<TraitOffer> generate(int count) {
        return generate(count, 1);
    }

    public List<TraitOffer> generate(int count, int wave) {
        List<TraitOffer> pool = new ArrayList<>();
        for (TraitType type : TraitType.values()) {
            for (TraitRarity rarity : TraitRarity.values()) {
                pool.add(new TraitOffer(type, rarity));
            }
        }
        if (count < 0 || count > pool.size()) {
            throw new IllegalArgumentException("Invalid offer count");
        }
        List<TraitOffer> offers = new ArrayList<>();
        while (offers.size() < count) {
            int totalWeight = 0;
            for (TraitOffer offer : pool) {
                totalWeight += PrototypeBalance.traitRarityWeight(offer.rarity(), wave);
            }
            int choice = random.nextInt(totalWeight);
            for (int i = 0; i < pool.size(); i++) {
                choice -= PrototypeBalance.traitRarityWeight(pool.get(i).rarity(), wave);
                if (choice < 0) {
                    offers.add(pool.remove(i));
                    break;
                }
            }
        }
        return Collections.unmodifiableList(offers);
    }

}
