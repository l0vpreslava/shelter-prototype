package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Random;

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
    private Float sniperRange;
    private Backpack equippedBackpack;
    private final Random criticalRandom;
    private float healingElapsed;
    private final ArrayList<ShotEffect> shotEffects = new ArrayList<>();
    private final Map<ItemInstance, Integer> burstRemaining = new IdentityHashMap<>();
    private final Map<ItemInstance, Float> burstTimers = new IdentityHashMap<>();
    private final ArrayList<Burn> burns = new ArrayList<>();
    private GameEventSink eventSink = GameEventSink.NONE;

    private static class Burn {
        float x;
        float y;
        float damage;
        float timer = 0.5f;
        int remaining = 3;
    }

    public Battle(Barricade barricade, float heroX, float heroY, float stopY) {
        this(barricade, heroX, heroY, stopY, null);
    }

    public Battle(Barricade barricade, float heroX, float heroY, float stopY, RunProgress progress) {
        this(barricade, heroX, heroY, stopY, progress, new Random());
    }

    public Battle(Barricade barricade, float heroX, float heroY, float stopY, RunProgress progress, Random random) {
        this.progress = progress;
        this.criticalRandom = random;
        this.barricade = barricade;
        this.heroX = heroX;
        this.heroY = heroY;
        this.stopY = stopY;
    }

    public void setEventSink(GameEventSink sink) {
        eventSink = GameEventSink.safe(sink);
        barricade.setEventSink(eventSink);
        for (Enemy enemy : enemies) {
            enemy.setEventSink(eventSink);
        }
    }

    private void emit(GameEvent event) {
        eventSink.emit(event);
    }

    public boolean hasPendingLevel() {
        return progress != null && progress.hasPendingLevel();
    }

    public void setWeapons(Backpack backpack) {
        setBackpack(backpack);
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

    public void setBackpack(Backpack backpack) {
        equippedBackpack = backpack;
        recalculateBarricade();
    }

    public float getPassiveBonus(String id) {
        float total = 0;
        if (equippedBackpack != null) {
            for (Placement placement : equippedBackpack.getPlacements()) {
                ItemInstance item = placement.item();
                if (!item.getDefinition().isWeapon() && id.equals(item.getDefinition().getId())) {
                    total += PrototypeBalance.passiveBonus(id, item.getQuality());
                }
            }
        }
        return total;
    }

    private float getPassivePenalty(String id) {
        float total = 0;
        if (equippedBackpack != null) {
            for (Placement placement : equippedBackpack.getPlacements()) {
                ItemInstance item = placement.item();
                if (!item.getDefinition().isWeapon() && id.equals(item.getDefinition().getId())) {
                    total += PrototypeBalance.passivePenalty(id, item.getQuality());
                }
            }
        }
        return total;
    }

    private float getReflection() {
        float total = 0;
        if (equippedBackpack != null) {
            for (Placement placement : equippedBackpack.getPlacements()) {
                ItemInstance item = placement.item();
                if ("spiked-barricade".equals(item.getDefinition().getId())) {
                    total += PrototypeBalance.passiveReflect("spiked-barricade", item.getQuality());
                }
            }
        }
        return total;
    }

    public void recalculateBarricade() {
        float multiplier = Math.max(0.01f, 1 + getPassiveBonus("spiked-barricade") - getPassivePenalty("stimpack"));
        barricade.setMaxHp(Math.max(1, Math.round(barricade.getBaseMaxHp() * multiplier)));
    }

    public float getCriticalChance() {
        return Math.max(0, Math.min(1, PrototypeBalance.BASE_CRIT_CHANCE + getPassiveBonus("silencer") - getPassivePenalty("scope")));
    }

    public float getCriticalMultiplier() {
        return PrototypeBalance.BASE_CRIT_MULTIPLIER + getPassiveBonus("scope");
    }

    public List<ShotEffect> getShotEffects() {
        return List.copyOf(shotEffects);
    }

    public List<ItemInstance> getActiveWeapons() {
        return Collections.unmodifiableList(weapons);
    }

    public void setSpawnY(float spawnY) {
        pistolRange = CombatLayout.pistolRange(spawnY);
        float targetY = spawnY - 0.06f * (spawnY - stopY);
        sniperRange = (float) Math.hypot(targetY - heroY, 110);
    }

    public float getRange(ItemInstance item) {
        ItemDefinition definition = item.getDefinition();
        if (pistolRange != null && "pistol".equals(definition.getId())) {
            return pistolRange;
        }
        if (sniperRange != null && "sniper".equals(definition.getId())) {
            return sniperRange;
        }
        return definition.getRange();
    }

    public float getDamage(ItemInstance item) {
        ItemDefinition definition = item.getDefinition();
        if (!definition.isWeapon()) {
            return 0;
        }
        float damage;
        if (Weapons.isCatalogWeapon(definition.getId())) {
            damage = PrototypeBalance.weaponDamage(definition.getId(), item.getQuality());
        } else {
            float qualityMultiplier = item.getQuality() == 1 ? 1 : item.getQuality() == 2 ? 1.5f : 2.2f;
            damage = definition.getDamage() * qualityMultiplier;
        }
        return damage * (1 + getPassiveBonus("stimpack"))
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
        enemy.setEventSink(eventSink);
        enemies.add(enemy);
        if (enemy instanceof BossEnemy) {
            emit(GameEvent.at(GameEvent.Type.BOSS_ARRIVE, "boss", 0, enemy.getX(), enemy.getY()));
        }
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

        recalculateBarricade();
        healingElapsed += delta;
        while (healingElapsed >= PrototypeBalance.TOOLBOX_INTERVAL) {
            healingElapsed -= PrototypeBalance.TOOLBOX_INTERVAL;
            barricade.heal(Math.round(getPassiveBonus("toolbox")));
        }
        for (int i = shotEffects.size() - 1; i >= 0; i--) {
            ShotEffect effect = shotEffects.get(i);
            float age = effect.age() + delta;
            if (age >= 0.8f) {
                shotEffects.remove(i);
            } else {
                shotEffects.set(i, new ShotEffect(effect.weaponId(), effect.startX(), effect.startY(),
                        effect.targetX(), effect.targetY(), effect.radius(), age));
            }
        }
        for (int i = burns.size() - 1; i >= 0; i--) {
            Burn burn = burns.get(i);
            burn.timer -= delta;
            while (burn.timer <= 0 && burn.remaining > 0) {
                for (Enemy enemy : enemies) {
                    float dx = enemy.getX() - burn.x;
                    float dy = enemy.getY() - burn.y;
                    if (enemy.getHp() > 0 && dx * dx + dy * dy <= 70 * 70) {
                        enemy.takeDamage(burn.damage);
                    }
                }
                burn.remaining--;
                burn.timer += 0.5f;
            }
            if (burn.remaining == 0) {
                burns.remove(i);
            }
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
            int previousHp = barricade.getHp();
            enemy.attack(Math.max(0, delta - travelTime), enemyStopY, barricade);
            int received = previousHp - barricade.getHp();
            if (received > 0) {
                float reflectedDamage = received * getReflection();
                if (reflectedDamage > 0) {
                    emit(GameEvent.at(GameEvent.Type.REFLECT, "spiked-barricade",
                            Math.round(reflectedDamage), enemy.getX(), enemy.getY()));
                }
                enemy.takeDamage(reflectedDamage);
            }
            if (isGameOver()) {
                return;
            }
        }

        for (ItemInstance weapon : weapons) {
            int pending = burstRemaining.getOrDefault(weapon, 0);
            if (pending > 0) {
                float timer = burstTimers.get(weapon) - delta;
                burstTimers.put(weapon, timer);
                if (timer > 0) {
                    continue;
                }
            } else if (cooldowns.get(weapon) > 0) {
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
                emit(GameEvent.at(GameEvent.Type.WEAPON_FIRE, definition.getId(),
                        weapon.getQuality(), target.getX(), target.getY()));
                float damage = getDamage(weapon);
                boolean critical = getCriticalChance() > 0
                        && criticalRandom.nextFloat() < getCriticalChance();
                if (critical) {
                    damage *= getCriticalMultiplier();
                    emit(GameEvent.at(GameEvent.Type.CRITICAL, definition.getId(), 0,
                            target.getX(), target.getY()));
                }
                if ("grenade".equals(definition.getId()) || "grenade-launcher".equals(definition.getId())) {
                    emit(GameEvent.at(GameEvent.Type.EXPLOSION, definition.getId(),
                            weapon.getQuality(), target.getX(), target.getY()));
                }
                definition.getAttack().attack(target, enemies, damage, heroX, heroY, range);
                if ("grenade".equals(definition.getId()) || "grenade-launcher".equals(definition.getId())) {
                    applyExplosionStatus(definition.getId(), target, definition.getAttack().getEffectRadius());
                }
                if (pending > 0) {
                    burstRemaining.put(weapon, pending - 1);
                    burstTimers.put(weapon, 0.12f);
                } else {
                    cooldowns.put(weapon, getReloadInterval(weapon));
                    if ("machinegun".equals(definition.getId())) {
                        burstRemaining.put(weapon, 3);
                        burstTimers.put(weapon, 0.12f);
                    }
                }
                if ("flamethrower".equals(definition.getId())) {
                    Burn burn = new Burn();
                    burn.x = target.getX();
                    burn.y = target.getY();
                    burn.damage = damage * 0.25f;
                    burns.add(burn);
                }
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
                shotEffects.add(new ShotEffect(definition.getId(), heroX, heroY,
                        shotX, shotY, shotRadius, 0));
                shotTime = SHOT_DURATION;
                shotSequence++;
            } else if (pending > 0) {
                burstRemaining.remove(weapon);
                burstTimers.remove(weapon);
            }
        }

        removeDeadEnemies();
    }

    private void applyExplosionStatus(String id, Enemy target, float radius) {
        for (Enemy enemy : enemies) {
            float dx = enemy.getX() - target.getX();
            float dy = enemy.getY() - target.getY();
            if (enemy.getHp() <= 0 || dx * dx + dy * dy > radius * radius) {
                continue;
            }
            if (id.equals("grenade")) {
                enemy.applySlow(PrototypeBalance.GRENADE_SLOW_FRACTION, PrototypeBalance.GRENADE_SLOW_DURATION);
                if (criticalRandom.nextFloat() < PrototypeBalance.GRENADE_STUN_CHANCE) {
                    enemy.applyStun(PrototypeBalance.GRENADE_STUN_DURATION);
                }
            } else {
                enemy.applyVulnerability(PrototypeBalance.LAUNCHER_VULNERABILITY,
                        PrototypeBalance.LAUNCHER_DEBUFF_DURATION);
            }
        }
    }

    public void pulse() {
        emit(GameEvent.at(GameEvent.Type.PULSE_CAST, "pulse", 0, heroX, heroY));
        for (Enemy enemy : enemies) {
            if (enemy.getHp() > 0) {
                enemy.takeDamage(PrototypeBalance.PULSE_DAMAGE);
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
                    progress.rewardKill(getPassiveBonus("coin"), getPassiveBonus("medal"));
                }
            }
        }
    }
}
