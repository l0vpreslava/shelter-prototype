package org.l0vpre.shelter;

import java.util.List;
import java.util.ArrayList;
import java.util.Collections;

public class ItemDefinition {
    private final String id;
    private final String name;
    private final List<Cell> cells;
    private final boolean weapon;
    private final float damage;
    private final float interval;
    private final float range;
    private final AttackBehavior attack;

    public ItemDefinition(String name, List<Cell> cells) {
        this(name, name, cells, false);
    }

    public ItemDefinition(String name, List<Cell> cells, boolean weapon) {
        this(name, name, cells, weapon);
    }

    public ItemDefinition(String id, String name, List<Cell> cells, boolean weapon) {
        this(id, name, cells, weapon ? 6 : 0, 1, 450,
                weapon ? new SingleAttack() : null);
    }

    public ItemDefinition(String id, String name, List<Cell> cells, float damage,
            float interval, float range, AttackBehavior attack) {
        this.id = id;
        this.name = name;
        this.weapon = attack != null;
        this.damage = damage;
        this.interval = interval;
        this.range = range;
        this.attack = attack;
        this.cells = Collections.unmodifiableList(new ArrayList<>(cells));
    }

    public float getDamage() {
        return damage;
    }

    public float getInterval() {
        return interval;
    }

    public float getRange() {
        return range;
    }

    public AttackBehavior getAttack() {
        return attack;
    }

    public String getId() {
        return id;
    }

    public boolean isWeapon() {
        return weapon;
    }

    public String getName() {
        return name;
    }

    public List<Cell> getCells() {
        return cells;
    }
}
