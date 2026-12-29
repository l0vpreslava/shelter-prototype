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
        if (type == TraitType.PIERCE_RELOAD) {
            switch (rarity) {
                case BLUE:
                    return PrototypeBalance.PIERCE_RELOAD_I;
                case PURPLE:
                    return PrototypeBalance.PIERCE_RELOAD_II;
                case GOLD:
                    return PrototypeBalance.PIERCE_RELOAD_III;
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

    public String title() {
        String name;
        switch (type) {
            case NORMAL_DAMAGE:
                name = "Normal Attack Damage";
                break;
            case AREA_DAMAGE:
                name = "AoE Attack Damage";
                break;
            case PIERCE_DAMAGE:
                name = "Pierce Attack Damage";
                break;
            case PIERCE_RELOAD:
                name = "Pierce Reload Time Decrease";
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
        return name + " " + rank;
    }

    public String description() {
        long percent = Math.round(bonus() * 100);
        switch (type) {
            case NORMAL_DAMAGE:
            case AREA_DAMAGE:
            case PIERCE_DAMAGE:
                return "Damage +" + percent + "%";
            case XP_GAIN:
                return "EXP per kill +" + percent + "%";
            case RELOAD:
            case AREA_RELOAD:
            case PIERCE_RELOAD:
                return "Reload time -" + percent + "% (minimum 20% of base)";
            default:
                throw new IllegalStateException("Unknown trait");
        }
    }

    public String appliesTo() {
        switch (type) {
            case NORMAL_DAMAGE:
                return "Normal weapons";
            case AREA_DAMAGE:
            case AREA_RELOAD:
                return "AoE weapons";
            case PIERCE_DAMAGE:
            case PIERCE_RELOAD:
                return "Pierce weapons";
            case RELOAD:
                return "All weapons";
            case XP_GAIN:
                return "All kills";
            default:
                throw new IllegalStateException("Unknown trait");
        }
    }

    public String label() {
        String sign = type == TraitType.RELOAD || type == TraitType.AREA_RELOAD || type == TraitType.PIERCE_RELOAD ? " -" : " +";
        return title() + sign + Math.round(bonus() * 100) + "%";
    }
}
