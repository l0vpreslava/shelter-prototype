package org.l0vpre.shelter;

public record TraitOffer(TraitType type, TraitRarity rarity) {
    public double bonus() {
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
            default:
                throw new IllegalStateException("Unknown trait");
        }
        String rank = rarity == TraitRarity.BLUE ? "I" : rarity == TraitRarity.PURPLE ? "II" : "III";
        return name + " " + rank + " +" + Math.round(bonus() * 100) + "%";
    }
}
