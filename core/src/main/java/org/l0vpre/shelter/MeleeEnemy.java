package org.l0vpre.shelter;

public class MeleeEnemy extends Enemy {
    public MeleeEnemy(float x, float y) {
        super(x, y, 15, 35);
    }

    public MeleeEnemy(float x, float y, int hp, float speed) {
        super(x, y, hp, speed);
    }

    @Override
    public String getSpriteName() {
        return "enemy-melee";
    }

    @Override
    public float getStopY(float barricadeStopY) {
        return barricadeStopY;
    }

    @Override
    public float getAttackInterval() {
        return 1;
    }

    @Override
    public float getRed() {
        return 0.72f;
    }

    @Override
    public float getGreen() {
        return 0.24f;
    }

    @Override
    public float getBlue() {
        return 0.20f;
    }

    @Override
    protected boolean hasRangedAttack() {
        return false;
    }
}
