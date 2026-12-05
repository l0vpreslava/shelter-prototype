package org.l0vpre.shelter;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class RunProgress {
    private int level = 1;
    private double xp;
    private int gold;
    private int normalTraits;
    private int areaTraits;
    private int xpTraits;
    private int reloadTraits;
    private int areaReloadTraits;
    private double normalBonus;
    private double areaBonus;
    private double xpBonus;
    private double reloadBonus;
    private double areaReloadBonus;
    private final ArrayDeque<Integer> pendingLevels = new ArrayDeque<>();
    private final Map<TraitOffer, Integer> obtainedTraits = new LinkedHashMap<>();

    public int getLevel() {
        return level;
    }

    public double getXp() {
        return xp;
    }

    public int getGold() {
        return gold;
    }

    public List<ObtainedTrait> getObtainedTraits() {
        List<ObtainedTrait> snapshot = new ArrayList<>();
        for (Map.Entry<TraitOffer, Integer> entry : obtainedTraits.entrySet()) {
            snapshot.add(new ObtainedTrait(entry.getKey(), entry.getValue()));
        }
        return List.copyOf(snapshot);
    }

    public int getTraitCount(TraitType type) {
        switch (type) {
            case NORMAL_DAMAGE:
                return normalTraits;
            case AREA_DAMAGE:
                return areaTraits;
            case XP_GAIN:
                return xpTraits;
            case RELOAD:
                return reloadTraits;
            case AREA_RELOAD:
                return areaReloadTraits;
            default:
                return 0;
        }
    }

    public boolean hasPendingLevel() {
        return !pendingLevels.isEmpty();
    }

    public int takePendingLevel() {
        return pendingLevels.removeFirst();
    }

    public void rewardKill() {
        gold += PrototypeBalance.GOLD_PER_KILL;
        if (level >= PrototypeBalance.MAX_LEVEL) {
            return;
        }
        xp += PrototypeBalance.XP_PER_KILL * (1 + xpBonus);
        while (xp >= PrototypeBalance.XP_PER_LEVEL && level < PrototypeBalance.MAX_LEVEL) {
            xp -= PrototypeBalance.XP_PER_LEVEL;
            level++;
            pendingLevels.addLast(level);
        }
        if (level == PrototypeBalance.MAX_LEVEL) {
            xp = 0;
        }
    }

    public void applyTrait(TraitOffer offer) {
        obtainedTraits.merge(offer, 1, Integer::sum);
        switch (offer.type()) {
            case NORMAL_DAMAGE:
                normalTraits++;
                normalBonus += offer.bonus();
                break;
            case AREA_DAMAGE:
                areaTraits++;
                areaBonus += offer.bonus();
                break;
            case XP_GAIN:
                xpTraits++;
                xpBonus += offer.bonus();
                break;
            case RELOAD:
                reloadTraits++;
                reloadBonus += offer.bonus();
                break;
            case AREA_RELOAD:
                areaReloadTraits++;
                areaReloadBonus += offer.bonus();
                break;
        }
    }

    public float reloadMultiplier(AttackCategory category) {
        double reduction = reloadBonus;
        if (category == AttackCategory.AREA) {
            reduction += areaReloadBonus;
        }
        return (float) Math.max(PrototypeBalance.MIN_RELOAD_FRACTION, 1 - reduction);
    }

    public float damageMultiplier(AttackCategory category) {
        double bonus = category == AttackCategory.AREA ? areaBonus : normalBonus;
        return (float) (1 + bonus);
    }
}
