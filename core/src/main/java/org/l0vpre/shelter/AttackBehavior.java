package org.l0vpre.shelter;

import java.util.List;

public interface AttackBehavior {
    void attack(Enemy target, List<Enemy> enemies, float damage);

    float getEffectRadius();

    AttackCategory getCategory();
}
