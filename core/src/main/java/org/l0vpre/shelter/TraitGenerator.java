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
                totalWeight += weight(offer.rarity());
            }
            int choice = random.nextInt(totalWeight);
            for (int i = 0; i < pool.size(); i++) {
                choice -= weight(pool.get(i).rarity());
                if (choice < 0) {
                    offers.add(pool.remove(i));
                    break;
                }
            }
        }
        return Collections.unmodifiableList(offers);
    }

    private int weight(TraitRarity rarity) {
        switch (rarity) {
            case BLUE:
                return PrototypeBalance.TRAIT_WEIGHT_BLUE;
            case PURPLE:
                return PrototypeBalance.TRAIT_WEIGHT_PURPLE;
            case GOLD:
                return PrototypeBalance.TRAIT_WEIGHT_GOLD;
            default:
                throw new IllegalStateException("Unknown rarity");
        }
    }
}
