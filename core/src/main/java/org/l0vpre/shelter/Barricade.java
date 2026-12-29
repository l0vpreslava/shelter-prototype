package org.l0vpre.shelter;

public class Barricade {
    private int hp;
    private final int baseMaxHp;
    private int maxHp;
    private GameEventSink eventSink = GameEventSink.NONE;

    public Barricade(int hp) {
        if (hp < 0) {
            throw new IllegalArgumentException("HP must not be negative");
        }

        this.hp = hp;
        this.baseMaxHp = hp;
        this.maxHp = hp;
    }

    public int getHp() {
        return hp;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public int getBaseMaxHp() {
        return baseMaxHp;
    }

    public void setEventSink(GameEventSink sink) {
        eventSink = GameEventSink.safe(sink);
    }

    public void setMaxHp(int value) {
        maxHp = Math.max(1, value);
        hp = Math.min(hp, maxHp);
    }

    public void heal(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Healing must not be negative");
        }
        if (hp > 0) {
            int before = hp;
            hp = Math.min(maxHp, hp + amount);
            int healed = hp - before;
            if (healed > 0) {
                eventSink.emit(GameEvent.of(GameEvent.Type.HEAL, "barricade", healed));
            }
        }
    }

    public void takeDamage(int damage) {
        if (damage < 0) {
            throw new IllegalArgumentException("Damage must not be negative");
        }

        int before = hp;
        hp = Math.max(0, hp - damage);
        int taken = before - hp;
        if (taken <= 0) {
            return;
        }
        if (hp > 0) {
            eventSink.emit(GameEvent.of(GameEvent.Type.BARRICADE_HIT, "barricade", taken));
        } else {
            eventSink.emit(GameEvent.of(GameEvent.Type.BARRICADE_DESTROY, "barricade", taken));
        }
    }
}
