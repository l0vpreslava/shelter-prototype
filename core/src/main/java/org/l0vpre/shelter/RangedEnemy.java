package org.l0vpre.shelter;

public class RangedEnemy extends Enemy {
    public RangedEnemy(float x, float y) {
        this(x, y, 12, 30);
    }

    public RangedEnemy(float x, float y, int hp, float speed) {
        super(x, y, hp, speed);
    }

    @Override
    public String getSpriteName() {
        return "enemy-ranged";
    }

    @Override
    public float getStopY(float barricadeStopY) {
        return barricadeStopY + 80;
    }

    @Override
    public float getAttackInterval() {
        return 1.5f;
    }

    @Override
    public float getRed() {
        return 0.30f;
    }

    @Override
    public float getGreen() {
        return 0.55f;
    }

    @Override
    public float getBlue() {
        return 0.85f;
    }

    @Override
    protected boolean hasRangedAttack() {
        return true;
    }
}
