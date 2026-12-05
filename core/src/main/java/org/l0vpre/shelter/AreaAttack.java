package org.l0vpre.shelter;

import java.util.List;

public class AreaAttack implements AttackBehavior {
    private final float radius;

    public AreaAttack(float radius) {
        this.radius = radius;
    }

    @Override
    public void attack(Enemy target, List<Enemy> enemies, float damage, float originX, float originY, float range) {
        for (Enemy enemy : enemies) {
            float dx = enemy.getX() - target.getX();
            float dy = enemy.getY() - target.getY();
            if (enemy.getHp() > 0 && dx * dx + dy * dy <= radius * radius) {
                enemy.takeDamage(damage);
            }
        }
    }

    @Override
    public AttackCategory getCategory() {
        return AttackCategory.AREA;
    }

    @Override
    public float getEffectRadius() {
        return radius;
    }
}
