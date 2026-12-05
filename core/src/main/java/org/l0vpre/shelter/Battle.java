package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.IdentityHashMap;
import java.util.Map;

public class Battle {
    private static final float SHOT_DURATION = 0.12f;

    private final ArrayList<Enemy> enemies = new ArrayList<>();
    private final Barricade barricade;
    private final RunProgress progress;
    private final float heroX;
    private final float heroY;
    private final float stopY;
    private final ArrayList<ItemInstance> weapons = new ArrayList<>();
    private final Map<ItemInstance, Float> cooldowns = new IdentityHashMap<>();
    private float shotTime;
    private float shotX;
    private float shotY;
    private float shotRadius;
    private int kills;
    private long shotSequence;
    private Float pistolRange;

    public Battle(Barricade barricade, float heroX, float heroY, float stopY) {
        this(barricade, heroX, heroY, stopY, null);
    }

    public Battle(Barricade barricade, float heroX, float heroY, float stopY, RunProgress progress) {
        this.progress = progress;
        this.barricade = barricade;
        this.heroX = heroX;
        this.heroY = heroY;
        this.stopY = stopY;
    }

    public boolean hasPendingLevel() {
        return progress != null && progress.hasPendingLevel();
    }

    public void setWeapons(Backpack backpack) {
        weapons.clear();
        for (Placement placement : backpack.getPlacements()) {
            ItemInstance item = placement.item();
            if (item.getDefinition().isWeapon()) {
                weapons.add(item);
                if (!cooldowns.containsKey(item)) {
                    cooldowns.put(item, 0f);
                }
            }
        }
    }

    public List<ItemInstance> getActiveWeapons() {
        return Collections.unmodifiableList(weapons);
    }

    public void setSpawnY(float spawnY) {
        pistolRange = CombatLayout.pistolRange(spawnY);
    }

    public float getRange(ItemInstance item) {
        ItemDefinition definition = item.getDefinition();
        if (pistolRange != null && "pistol".equals(definition.getId())) {
            return pistolRange;
        }
        return definition.getRange();
    }

    public float getDamage(ItemInstance item) {
        ItemDefinition definition = item.getDefinition();
        if (!definition.isWeapon()) {
            return 0;
        }
        float qualityMultiplier = 1;
        if (item.getQuality() == 2) {
            qualityMultiplier = 1.5f;
        } else if (item.getQuality() >= 3) {
            // Gold temporarily uses purple damage until the original value is known.
            qualityMultiplier = 2.2f;
        }
        return definition.getDamage() * qualityMultiplier
                * (progress == null ? 1 : progress.damageMultiplier(definition.getAttack().getCategory()));
    }

    public float getReloadInterval(ItemInstance item) {
        ItemDefinition definition = item.getDefinition();
        float multiplier = progress == null ? 1 : progress.reloadMultiplier(definition.getAttack().getCategory());
        return definition.getInterval() * multiplier;
    }

    public void applyTrait(TraitOffer offer) {
        if (progress == null) {
            return;
        }
        Map<ItemInstance, Float> oldIntervals = new IdentityHashMap<>();
        for (ItemInstance item : cooldowns.keySet()) {
            oldIntervals.put(item, getReloadInterval(item));
        }
        progress.applyTrait(offer);
        for (ItemInstance item : cooldowns.keySet()) {
            float remaining = cooldowns.get(item);
            cooldowns.put(item, remaining * getReloadInterval(item) / oldIntervals.get(item));
        }
    }

    public float getCooldown(ItemInstance item) {
        Float cooldown = cooldowns.get(item);
        return cooldown == null ? 0 : cooldown;
    }

    public int getWeaponCount() {
        return weapons.size();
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

    public long getShotSequence() {
        return shotSequence;
    }

    public boolean isShotVisible() {
        return shotTime > 0;
    }

    public float getShotX() {
        return shotX;
    }

    public float getShotRadius() {
        return shotRadius;
    }

    public float getShotY() {
        return shotY;
    }

    public void update(float delta) {
        if (isGameOver() || delta <= 0) {
            return;
        }

        shotTime = Math.max(0, shotTime - delta);
        for (ItemInstance weapon : weapons) {
            cooldowns.put(weapon, Math.max(0, cooldowns.get(weapon) - delta));
        }

        for (Enemy enemy : enemies) {
            float enemyStopY = enemy.getStopY(stopY);
            float travelTime = 0;
            if (enemy.getY() > enemyStopY && enemy.getSpeed() > 0) {
                travelTime = (enemy.getY() - enemyStopY) / enemy.getSpeed();
            }

            enemy.update(delta, enemyStopY);
            enemy.attack(Math.max(0, delta - travelTime), enemyStopY, barricade);
            if (isGameOver()) {
                return;
            }
        }

        for (ItemInstance weapon : weapons) {
            if (cooldowns.get(weapon) > 0) {
                continue;
            }
            ItemDefinition definition = weapon.getDefinition();
            float range = getRange(weapon);
            Enemy target = null;
            for (Enemy enemy : enemies) {
                float dx = enemy.getX() - heroX;
                float dy = enemy.getY() - heroY;
                if (enemy.getHp() > 0 && dx * dx + dy * dy <= range * range
                        && (target == null || enemy.getY() < target.getY())) {
                    target = enemy;
                }
            }
            if (target != null) {
                definition.getAttack().attack(target, enemies, getDamage(weapon), heroX, heroY, range);
                cooldowns.put(weapon, getReloadInterval(weapon));
                shotX = target.getX();
                shotY = target.getY();
                if (definition.getAttack().getCategory() == AttackCategory.PIERCE) {
                    float dx = target.getX() - heroX;
                    float dy = target.getY() - heroY;
                    float distance = (float) Math.hypot(dx, dy);
                    if (distance > 0) {
                        shotX = heroX + dx * range / distance;
                        shotY = heroY + dy * range / distance;
                    }
                }
                shotRadius = definition.getAttack().getEffectRadius();
                shotTime = SHOT_DURATION;
                shotSequence++;
            }
        }

        removeDeadEnemies();
    }

    public void pulse() {
        for (Enemy enemy : enemies) {
            if (enemy.getHp() > 0) {
                enemy.takeDamage(15);
            }
        }
        removeDeadEnemies();
    }

    private void removeDeadEnemies() {
        Iterator<Enemy> iterator = enemies.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getHp() <= 0) {
                iterator.remove();
                kills++;
                if (progress != null) {
                    progress.rewardKill();
                }
            }
        }
    }
}
