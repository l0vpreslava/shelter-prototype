package org.l0vpre.shelter;

import java.util.List;

/** Temporary directional cone; width is a cosine-independent ratio to forward distance. */
public class ConeAttack implements AttackBehavior {
    private final float width;
    private final AttackCategory category;

    public ConeAttack(float width) {
        this(width, AttackCategory.NORMAL);
    }

    public ConeAttack(float width, AttackCategory category) {
        this.width = width;
        this.category = category;
    }

    @Override
    public void attack(Enemy target, List<Enemy> enemies, float damage, float originX, float originY, float range) {
        double dx = target.getX() - originX;
        double dy = target.getY() - originY;
        double length = Math.hypot(dx, dy);
        if (length == 0) {
            target.takeDamage(damage);
            return;
        }
        double ux = dx / length;
        double uy = dy / length;
        for (Enemy enemy : enemies) {
            double ex = enemy.getX() - originX;
            double ey = enemy.getY() - originY;
            double along = ex * ux + ey * uy;
            double across = Math.abs(ex * uy - ey * ux);
            if (enemy.getHp() > 0 && along > 0 && ex * ex + ey * ey <= range * range
                    && across <= along * width) {
                enemy.takeDamage(damage);
                if (category == AttackCategory.NORMAL) {
                    enemy.knockBack(32);
                }
            }
        }
    }

    @Override
    public float getEffectRadius() {
        return 0;
    }

    @Override
    public AttackCategory getCategory() {
        return category;
    }
}
