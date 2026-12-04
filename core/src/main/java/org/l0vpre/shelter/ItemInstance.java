package org.l0vpre.shelter;

public class ItemInstance {
    public static final int MAX_QUALITY = 4;
    private final ItemDefinition definition;
    private final int quality;

    public ItemInstance(ItemDefinition definition, int quality) {
        if (quality < 1 || quality > MAX_QUALITY) {
            throw new IllegalArgumentException("Quality must be between 1 and " + MAX_QUALITY);
        }
        this.definition = definition;
        this.quality = quality;
    }

    public ItemDefinition getDefinition() {
        return definition;
    }

    public int getQuality() {
        return quality;
    }
}
