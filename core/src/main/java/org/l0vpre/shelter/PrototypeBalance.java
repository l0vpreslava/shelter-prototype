package org.l0vpre.shelter;

// Временные значения для проверки прототипа, не подтверждённый баланс оригинала.
public class PrototypeBalance {
    public static final double XP_PER_KILL = 10;
    public static final int GOLD_PER_KILL = 50;
    public static final int MAX_LEVEL = 30;
    public static final int MAX_WAVE = 99;
    public static final int SCORE_PER_COMPLETED_WAVE = 100;
    public static final int SCORE_PER_KILL = 10;
    public static final int FIND_WEIGHT_GRAY = 850;
    public static final int FIND_WEIGHT_BLUE = 120;
    public static final int FIND_WEIGHT_PURPLE = 25;
    public static final int FIND_WEIGHT_GOLD = 5;
    public static final int TRAIT_OFFER_COUNT = 4;
    public static final int TRAIT_WEIGHT_BLUE = 70;
    public static final int TRAIT_WEIGHT_PURPLE = 25;
    public static final int TRAIT_WEIGHT_GOLD = 5;
    // Provisional end-of-run rarity weights; all trait types remain available from the start.
    public static final int TRAIT_END_WEIGHT_BLUE = 20;
    public static final int TRAIT_END_WEIGHT_PURPLE = 45;
    public static final int TRAIT_END_WEIGHT_GOLD = 35;
    public static final double TRAIT_BONUS_I = 0.05;
    public static final double TRAIT_BONUS_II = 0.07;
    public static final double TRAIT_BONUS_III = 0.10;
    public static final double RELOAD_I = 0.04;
    public static final double RELOAD_II = 0.08;
    public static final double RELOAD_III = 0.12;
    public static final double AREA_RELOAD_I = 0.03;
    public static final double AREA_RELOAD_II = 0.05;
    public static final double AREA_RELOAD_III = 0.07;
    public static final double PIERCE_RELOAD_I = 0.03;
    public static final double PIERCE_RELOAD_II = 0.05;
    public static final double PIERCE_RELOAD_III = 0.07;
    public static final double MIN_RELOAD_FRACTION = 0.20;

    // Quality indices: 1 gray, 2 blue, 3 purple, 4 gold. Values marked
    // observed below come from instance cards or fully-upgraded guide entries;
    // interpolation and all other entries are provisional, not original data.
    public static final int BARRICADE_HP = 1000;
    public static final int ENEMY_HIT_DAMAGE = 20;
    public static final float PULSE_DAMAGE = 200f;
    public static final int FREE_REFRESHES = 3;
    public static final float TOOLBOX_INTERVAL = 30f;
    // Provisional status values: source footage confirms effects, not their magnitudes.
    public static final float BASE_CRIT_CHANCE = 0.05f;
    public static final float BASE_CRIT_MULTIPLIER = 2f;
    public static final float GRENADE_SLOW_FRACTION = 0.30f;
    public static final float GRENADE_SLOW_DURATION = 1.5f;
    public static final float GRENADE_STUN_CHANCE = 0.12f;
    public static final float GRENADE_STUN_DURATION = 0.35f;
    public static final float LAUNCHER_VULNERABILITY = 0.15f;
    public static final float LAUNCHER_DEBUFF_DURATION = 2f;

    public static int traitRarityWeight(TraitRarity rarity, int wave) {
        float progress = (Math.max(1, Math.min(MAX_WAVE, wave)) - 1f) / (MAX_WAVE - 1);
        switch (rarity) {
            case BLUE:
                return Math.round(TRAIT_WEIGHT_BLUE + progress * (TRAIT_END_WEIGHT_BLUE - TRAIT_WEIGHT_BLUE));
            case PURPLE:
                return Math.round(TRAIT_WEIGHT_PURPLE + progress * (TRAIT_END_WEIGHT_PURPLE - TRAIT_WEIGHT_PURPLE));
            case GOLD:
                return Math.round(TRAIT_WEIGHT_GOLD + progress * (TRAIT_END_WEIGHT_GOLD - TRAIT_WEIGHT_GOLD));
            default:
                throw new IllegalArgumentException("Unknown rarity");
        }
    }

    public static float weaponDamage(String id, int quality) {
        checkQuality(quality);
        float[] values = switch (id) {
            case "pistol" -> new float[]{160, 210, 260, 310}; // purple card, gold guide
            case "machinegun" -> new float[]{20, 35, 50, 65}; // gold guide; others provisional
            case "bow" -> new float[]{140, 150, 160, 170}; // purple and gold cards
            case "grenade" -> new float[]{150, 175, 200, 225}; // blue card, gold guide
            case "shotgun" -> new float[]{50, 60, 70, 80}; // gold guide
            case "assault-rifle" -> new float[]{80, 90, 100, 110}; // gray card, gold guide
            case "grenade-launcher" -> new float[]{180, 230, 280, 330}; // gray/purple cards, gold guide
            case "flamethrower" -> new float[]{25, 50, 75, 100}; // gray card, gold guide
            case "sniper" -> new float[]{275, 325, 375, 425}; // gray and gold cards
            case "laser" -> new float[]{310, 360, 410, 460}; // purple card only
            default -> throw new IllegalArgumentException("Unknown weapon: " + id);
        };
        return values[quality - 1];
    }

    public static float weaponInterval(String id) {
        return switch (id) {
            case "pistol" -> 3.5f;
            case "machinegun", "grenade-launcher" -> 5f;
            case "bow", "assault-rifle" -> 6f;
            case "grenade", "shotgun" -> 4f;
            case "flamethrower" -> 7f;
            case "sniper" -> 8f;
            case "laser" -> 7.5f;
            default -> throw new IllegalArgumentException("Unknown weapon: " + id);
        };
    }

    public static float weaponRangeMeters(String id) {
        return switch (id) {
            case "pistol", "grenade-launcher" -> 6f;
            case "machinegun", "assault-rifle" -> 6.5f;
            case "bow" -> 8f;
            case "grenade", "shotgun", "flamethrower" -> 5.5f;
            case "sniper" -> 9f;
            case "laser" -> 7f;
            default -> throw new IllegalArgumentException("Unknown weapon: " + id);
        };
    }

    // Temporary conversion; original game-world scale is not known.
    public static float weaponRange(String id) {
        return weaponRangeMeters(id) * 75f;
    }

    // Fractions except toolbox, which is flat HP per TOOLBOX_INTERVAL.
    // Exact rarity scaling is provisional, including the scope trade-off.
    public static float passiveBonus(String id, int quality) {
        checkQuality(quality);
        return switch (id) {
            case "coin", "medal" -> 0.05f * quality;
            case "spiked-barricade" -> 0.10f * quality;
            case "silencer" -> 0.05f * quality;
            case "scope" -> 0.15f * quality;
            case "stimpack" -> 0.10f * quality;
            case "toolbox" -> 100f * quality;
            default -> throw new IllegalArgumentException("Unknown passive: " + id);
        };
    }

    public static float passivePenalty(String id, int quality) {
        checkQuality(quality);
        return switch (id) {
            case "scope" -> 0.02f * quality;
            case "stimpack" -> 0.05f * quality;
            default -> 0f;
        };
    }

    public static float passiveReflect(String id, int quality) {
        checkQuality(quality);
        return "spiked-barricade".equals(id) ? 0.10f * quality : 0f;
    }

    // No evidence establishes the initial paid price or escalation ratio.
    public static int refreshCost(int paidCount) {
        if (paidCount < 0) {
            throw new IllegalArgumentException("Negative refresh count");
        }
        double cost = 1000 * Math.pow(1.5, paidCount);
        return cost >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) Math.round(cost);
    }

    public static double requiredXp(int level) {
        if (level < 1 || level > MAX_LEVEL) {
            throw new IllegalArgumentException("Invalid level");
        }
        return level == MAX_LEVEL ? 0 : 60 + 15.0 * (level - 1);
    }

    private static void checkQuality(int quality) {
        if (quality < 1 || quality > 4) {
            throw new IllegalArgumentException("Invalid quality");
        }
    }
}
