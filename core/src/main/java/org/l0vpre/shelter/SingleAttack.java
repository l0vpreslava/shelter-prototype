package org.l0vpre.shelter;

import java.util.List;

public class SingleAttack implements AttackBehavior {
    @Override
    public void attack(Enemy target, List<Enemy> enemies, float damage, float originX, float originY, float range) {
        target.takeDamage(damage);
    }

    @Override
    public AttackCategory getCategory() {
        return AttackCategory.NORMAL;
    }

    @Override
    public float getEffectRadius() {
        return 0;
    }
}
