package org.l0vpre.shelter;

/** Shared drawing and touch geometry for the trait selection dialog. */
public class TraitChoiceLayout {
    public record Rect(float x, float y, float width, float height) {
        public boolean contains(float px, float py) {
            return px >= x && px <= x + width && py >= y && py <= y + height;
        }
    }

    public final Rect panel;
    public final Rect inventory;
    public final Rect obtained;
    public final Rect select;
    private final int count;

    public TraitChoiceLayout(float worldHeight, int count) {
        if (count < 1 || count > 4) {
            throw new IllegalArgumentException("Expected one to four trait offers");
        }
        this.count = count;
        float panelHeight = 178 + count * 112;
        panel = new Rect(40, (worldHeight - panelHeight) / 2, 460, panelHeight);
        inventory = new Rect(52, panel.y + 64, 210, 48);
        obtained = new Rect(278, panel.y + 64, 210, 48);
        select = new Rect(150, panel.y + 8, 240, 48);
    }

    public Rect offer(int index) {
        if (index < 0 || index >= count) {
            throw new IllegalArgumentException("Invalid offer index");
        }
        return new Rect(52, panel.y + panel.height - 54 - 104 - index * 112, 436, 104);
    }
}
