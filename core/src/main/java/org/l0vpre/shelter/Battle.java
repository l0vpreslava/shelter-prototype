package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public class Battle {
    private static final float PISTOL_RANGE = 450;
    private static final float SHOT_DURATION = 0.12f;

    private final ArrayList<Enemy> enemies = new ArrayList<>();
    private final Barricade barricade;
    private final float heroX;
    private final float heroY;
    private final float stopY;
    private float pistolCooldown;
    private float shotTime;
    private float shotX;
    private float shotY;
    private int kills;

    public Battle(Barricade barricade, float heroX, float heroY, float stopY) {
        this.barricade = barricade;
        this.heroX = heroX;
        this.heroY = heroY;
        this.stopY = stopY;
    }

    public void addEnemy(Enemy enemy) {
        enemies.add(enemy);
    }

    public List<Enemy> getEnemies() {
        return Collections.unmodifiableList(enemies);
    }

    public int getKills() {
        return kills;
    }

    public boolean isGameOver() {
        return barricade.getHp() == 0;
    }

    public boolean isShotVisible() {
        return shotTime > 0;
    }

    public float getShotX() {
        return shotX;
    }

    public float getShotY() {
        return shotY;
    }

    public void update(float delta) {
        if (isGameOver() || delta <= 0) {
            return;
        }

        shotTime = Math.max(0, shotTime - delta);
        pistolCooldown = Math.max(0, pistolCooldown - delta);

        for (Enemy enemy : enemies) {
            float travelTime = 0;
            if (enemy.getY() > stopY && enemy.getSpeed() > 0) {
                travelTime = (enemy.getY() - stopY) / enemy.getSpeed();
            }

            enemy.update(delta, stopY);
            enemy.attack(Math.max(0, delta - travelTime), stopY, barricade);
            if (isGameOver()) {
                return;
            }
        }

        Enemy target = null;
        for (Enemy enemy : enemies) {
            float dx = enemy.getX() - heroX;
            float dy = enemy.getY() - heroY;
            if (enemy.getHp() > 0 && dx * dx + dy * dy <= PISTOL_RANGE * PISTOL_RANGE
                    && (target == null || enemy.getY() < target.getY())) {
                target = enemy;
            }
        }

        if (target != null && pistolCooldown <= 0) {
            target.takeDamage(6);
            pistolCooldown = 1;
            shotX = target.getX();
            shotY = target.getY();
            shotTime = SHOT_DURATION;
        }

        Iterator<Enemy> iterator = enemies.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getHp() <= 0) {
                iterator.remove();
                kills++;
            }
        }
    }
}
