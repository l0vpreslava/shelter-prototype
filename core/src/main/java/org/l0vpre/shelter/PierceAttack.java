package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class PierceAttack implements AttackBehavior {
    // Temporary prototype tuning: full width in world units, not an original-game value.
    public static final float STRIP_WIDTH = 32;
    private static final int MAX_TARGETS = 2;
    private static final double BOUNDARY_EPSILON = 0.0001;

    @Override
    public void attack(Enemy target, List<Enemy> enemies, float damage,
            float originX, float originY, float range) {
        if (target.getHp() <= 0) {
            return;
        }
        double targetX = target.getX() - originX;
        double targetY = target.getY() - originY;
        double length = Math.hypot(targetX, targetY);
        if (range < 0 || length > range + BOUNDARY_EPSILON) {
            return;
        }
        if (length == 0) {
            target.takeDamage(damage);
            return;
        }
        double unitX = targetX / length;
        double unitY = targetY / length;
        List<Enemy> candidates = new ArrayList<>();
        for (Enemy enemy : enemies) {
            if (enemy.getHp() <= 0) {
                continue;
            }
            double dx = enemy.getX() - originX;
            double dy = enemy.getY() - originY;
            double along = dx * unitX + dy * unitY;
            double perpendicular = Math.abs(dx * unitY - dy * unitX);
            if (enemy == target || (along > 0 && dx * dx + dy * dy <= (double) range * range
                    && perpendicular <= STRIP_WIDTH / 2)) {
                if (!candidates.contains(enemy)) {
                    candidates.add(enemy);
                }
            }
        }
        candidates.sort(Comparator.comparingDouble(enemy ->
                (enemy.getX() - originX) * unitX + (enemy.getY() - originY) * unitY));
        int hits = 0;
        boolean primaryHit = false;
        for (Enemy enemy : candidates) {
            if (enemy == target) {
                enemy.takeDamage(damage);
                primaryHit = true;
                hits++;
            } else if (hits < MAX_TARGETS - (primaryHit ? 0 : 1)) {
                enemy.takeDamage(damage);
                hits++;
            }
            if (hits == MAX_TARGETS) {
                break;
            }
        }
    }

    @Override
    public float getEffectRadius() {
        return 0;
    }

    @Override
    public AttackCategory getCategory() {
        return AttackCategory.PIERCE;
    }
}
