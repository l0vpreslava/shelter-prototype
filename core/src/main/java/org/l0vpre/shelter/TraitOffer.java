package org.l0vpre.shelter;

public record TraitOffer(TraitType type, TraitRarity rarity) {
    public double bonus() {
        if (type == TraitType.RELOAD) {
            switch (rarity) {
                case BLUE:
                    return PrototypeBalance.RELOAD_I;
                case PURPLE:
                    return PrototypeBalance.RELOAD_II;
                case GOLD:
                    return PrototypeBalance.RELOAD_III;
            }
        }
        if (type == TraitType.AREA_RELOAD) {
            switch (rarity) {
                case BLUE:
                    return PrototypeBalance.AREA_RELOAD_I;
                case PURPLE:
                    return PrototypeBalance.AREA_RELOAD_II;
                case GOLD:
                    return PrototypeBalance.AREA_RELOAD_III;
            }
        }
        switch (rarity) {
            case BLUE:
                return PrototypeBalance.TRAIT_BONUS_I;
            case PURPLE:
                return PrototypeBalance.TRAIT_BONUS_II;
            case GOLD:
                return PrototypeBalance.TRAIT_BONUS_III;
            default:
                throw new IllegalStateException("Unknown rarity");
        }
    }

    public String label() {
        String name;
        switch (type) {
            case NORMAL_DAMAGE:
                name = "Normal Attack Damage";
                break;
            case AREA_DAMAGE:
                name = "AoE Attack Damage";
                break;
            case XP_GAIN:
                name = "EXP Gain Increase";
                break;
            case RELOAD:
                name = "Reload Time Decrease";
                break;
            case AREA_RELOAD:
                name = "AoE Reload Time Decrease";
                break;
            default:
                throw new IllegalStateException("Unknown trait");
        }
        String rank = rarity == TraitRarity.BLUE ? "I" : rarity == TraitRarity.PURPLE ? "II" : "III";
        String sign = type == TraitType.RELOAD || type == TraitType.AREA_RELOAD ? " -" : " +";
        return name + " " + rank + sign + Math.round(bonus() * 100) + "%";
    }
}
