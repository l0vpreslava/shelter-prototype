package org.l0vpre.shelter;

public class Enemy {
    private final float x;
    private float y;
    private final float speed;
    private int hp;
    private float attackTime;

    public Enemy(float x, float y, int hp, float speed) {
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
        return hp;
    }

    public void update(float delta, float stopY) {
        if (hp > 0 && delta > 0 && y > stopY) {
            y = Math.max(stopY, y - speed * delta);
        }
    }

    public void attack(float delta, float stopY, Barricade barricade) {
        if (hp <= 0 || y > stopY || delta <= 0) {
            return;
        }

        attackTime += delta;
        while (attackTime >= 1 && barricade.getHp() > 0) {
            barricade.takeDamage(2);
            attackTime -= 1;
        }
    }

    public void takeDamage(int damage) {
        if (damage < 0) {
            throw new IllegalArgumentException("Damage must not be negative");
        }

        hp = Math.max(0, hp - damage);
    }
}
