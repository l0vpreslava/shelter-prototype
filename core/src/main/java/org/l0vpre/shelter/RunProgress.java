package org.l0vpre.shelter;

import java.util.ArrayDeque;

public class RunProgress {
    private int level = 1;
    private double xp;
    private int gold;
    private int normalTraits;
    private int areaTraits;
    private int xpTraits;
    private double normalBonus;
    private double areaBonus;
    private double xpBonus;
    private final ArrayDeque<Integer> pendingLevels = new ArrayDeque<>();

    public int getLevel() {
        return level;
    }

    public double getXp() {
        return xp;
    }

    public int getGold() {
        return gold;
    }

    public int getTraitCount(TraitType type) {
        switch (type) {
            case NORMAL_DAMAGE:
                return normalTraits;
            case AREA_DAMAGE:
                return areaTraits;
            case XP_GAIN:
                return xpTraits;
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
        }
    }

    public float damageMultiplier(AttackCategory category) {
        double bonus = category == AttackCategory.AREA ? areaBonus : normalBonus;
        return (float) (1 + bonus);
    }
}
