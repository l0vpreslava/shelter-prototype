package org.l0vpre.shelter;

/** Temporary boss profile: tougher melee enemy with a stronger barricade attack. */
public class BossEnemy extends MeleeEnemy {
    public BossEnemy(float x, float y, int hp, float speed) {
        super(x, y, hp, speed);
    }

    @Override
    public String getSpriteName() {
        return "boss";
    }

    @Override
    public int getAttackDamage() {
        return PrototypeBalance.ENEMY_HIT_DAMAGE * 2;
    }
}
