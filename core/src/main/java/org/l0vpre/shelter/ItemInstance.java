package org.l0vpre.shelter;

public class ItemInstance {
    private final ItemDefinition definition;
    private final int quality;

    public ItemInstance(ItemDefinition definition, int quality) {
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
