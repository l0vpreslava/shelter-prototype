package org.l0vpre.shelter;

public abstract class Enemy {
    private final float x;
    private float y;
    private final float speed;
    private float hp;
    private float attackTime;
    private float shotTime;

    protected Enemy(float x, float y, int hp, float speed) {
        if (hp < 0 || speed < 0) {
            throw new IllegalArgumentException("HP and speed must not be negative");
        }

        this.x = x;
        this.y = y;
        this.hp = hp;
        this.speed = speed;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getSpeed() {
        return speed;
    }

    public int getHp() {
        return (int) Math.ceil(hp);
    }

    public abstract String getSpriteName();

    public abstract float getStopY(float barricadeStopY);

    public abstract float getAttackInterval();

    public abstract float getRed();

    public abstract float getGreen();

    public abstract float getBlue();

    protected abstract boolean hasRangedAttack();

    public boolean isShotVisible() {
        return shotTime > 0;
    }

    public void update(float delta, float stopY) {
        shotTime = Math.max(0, shotTime - Math.max(0, delta));
        if (hp > 0 && delta > 0 && y > stopY) {
            y = Math.max(stopY, y - speed * delta);
        }
    }

    public void attack(float delta, float stopY, Barricade barricade) {
        if (hp <= 0 || y > stopY || delta <= 0) {
            return;
        }

        attackTime += delta;
        while (attackTime >= getAttackInterval() && barricade.getHp() > 0) {
            barricade.takeDamage(2);
            attackTime -= getAttackInterval();
            if (hasRangedAttack()) {
                shotTime = 0.12f;
            }
        }
    }

    public void takeDamage(float damage) {
        if (damage < 0) {
            throw new IllegalArgumentException("Damage must not be negative");
        }

        hp = Math.max(0, hp - damage);
    }
}
