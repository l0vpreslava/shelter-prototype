package org.l0vpre.shelter;

public class Barricade {
    private int hp;

    public Barricade(int hp) {
        if (hp < 0) {
            throw new IllegalArgumentException("HP must not be negative");
        }

        this.hp = hp;
    }

    public int getHp() {
        return hp;
    }

    public void takeDamage(int damage) {
        if (damage < 0) {
            throw new IllegalArgumentException("Damage must not be negative");
        }

        hp = Math.max(0, hp - damage);
    }
}
