package org.l0vpre.shelter;

public abstract class Enemy {
    private final float x;
    private float y;
    private final float speed;
    private float hp;
    private float attackTime;
    private float shotTime;
    private float slowRemaining;
    private float slowFraction;
    private float stunRemaining;
    private float vulnerabilityRemaining;
    private float vulnerability;
    private GameEventSink eventSink = GameEventSink.NONE;

    protected Enemy(float x, float y, int hp, float speed) {
        if (hp < 0 || speed < 0) {
            throw new IllegalArgumentException("HP and speed must not be negative");
        }

        this.x = x;
        this.y = y;
        this.hp = hp;
        this.speed = speed;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getSpeed() {
        return speed;
    }

    public int getHp() {
        return (int) Math.ceil(hp);
    }

    public abstract String getSpriteName();

    public abstract float getStopY(float barricadeStopY);

    public abstract float getAttackInterval();

    public int getAttackDamage() {
        return PrototypeBalance.ENEMY_HIT_DAMAGE;
    }

    public abstract float getRed();

    public abstract float getGreen();

    public abstract float getBlue();

    protected abstract boolean hasRangedAttack();

    public void setEventSink(GameEventSink sink) {
        eventSink = GameEventSink.safe(sink);
    }

    private void emit(GameEvent event) {
        eventSink.emit(event);
    }

    /** Remaining simulated seconds for the current ranged attack effect. */
    public float getShotTimeRemaining() {
        return shotTime;
    }

    public boolean isShotVisible() {
        return shotTime > 0;
    }

    public void update(float delta, float stopY) {
        shotTime = Math.max(0, shotTime - Math.max(0, delta));
        float activeDelta = Math.max(0, delta - stunRemaining);
        float slowedDelta = Math.min(activeDelta, Math.max(0, slowRemaining - Math.min(delta, stunRemaining)));
        if (hp > 0 && delta > 0 && y > stopY) {
            float distance = speed * (activeDelta - slowedDelta * slowFraction);
            y = Math.max(stopY, y - distance);
        }
        slowRemaining = Math.max(0, slowRemaining - delta);
        stunRemaining = Math.max(0, stunRemaining - delta);
        vulnerabilityRemaining = Math.max(0, vulnerabilityRemaining - delta);
        if (slowRemaining == 0) {
            slowFraction = 0;
        }
        if (vulnerabilityRemaining == 0) {
            vulnerability = 0;
        }
    }

    public void attack(float delta, float stopY, Barricade barricade) {
        if (hp <= 0 || y > stopY || delta <= 0 || stunRemaining > 0) {
            return;
        }

        attackTime += delta;
        while (attackTime >= getAttackInterval() && barricade.getHp() > 0) {
            int damage = getAttackDamage();
            emit(GameEvent.at(GameEvent.Type.ENEMY_ATTACK, getSpriteName(), damage, x, y));
            barricade.takeDamage(damage);
            attackTime -= getAttackInterval();
            if (hasRangedAttack()) {
                shotTime = 0.12f;
            }
        }
    }

    public boolean isSlowed() {
        return slowRemaining > 0;
    }

    public boolean isStunned() {
        return stunRemaining > 0;
    }

    public boolean isVulnerable() {
        return vulnerabilityRemaining > 0;
    }

    public void applySlow(float fraction, float duration) {
        boolean wasSlowed = slowRemaining > 0 && slowFraction > 0;
        slowFraction = Math.max(slowFraction, Math.max(0, Math.min(1, fraction)));
        slowRemaining = Math.max(slowRemaining, duration);
        if (!wasSlowed && slowRemaining > 0 && slowFraction > 0) {
            emit(GameEvent.at(GameEvent.Type.STATUS_SLOW, getSpriteName(), 0, x, y));
        }
    }

    public void applyStun(float duration) {
        boolean wasStunned = stunRemaining > 0;
        stunRemaining = Math.max(stunRemaining, duration);
        if (!wasStunned && stunRemaining > 0) {
            emit(GameEvent.at(GameEvent.Type.STATUS_STUN, getSpriteName(), 0, x, y));
        }
    }

    public void applyVulnerability(float fraction, float duration) {
        boolean wasVulnerable = vulnerabilityRemaining > 0 && vulnerability > 0;
        vulnerability = Math.max(vulnerability, Math.max(0, fraction));
        vulnerabilityRemaining = Math.max(vulnerabilityRemaining, duration);
        if (!wasVulnerable && vulnerabilityRemaining > 0 && vulnerability > 0) {
            emit(GameEvent.at(GameEvent.Type.STATUS_VULNERABLE, getSpriteName(), 0, x, y));
        }
    }

    public void knockBack(float distance) {
        if (distance > 0 && hp > 0) {
            y += distance;
        }
    }

    public void takeDamage(float damage) {
        if (damage < 0) {
            throw new IllegalArgumentException("Damage must not be negative");
        }

        float before = hp;
        hp = Math.max(0, hp - damage * (1 + vulnerability));
        if (before <= 0) {
            return;
        }
        float actual = before - hp;
        if (actual <= 0) {
            return;
        }
        if (hp > 0) {
            emit(GameEvent.at(GameEvent.Type.ENEMY_HIT, getSpriteName(), Math.round(actual), x, y));
        } else {
            emit(GameEvent.at(GameEvent.Type.ENEMY_DEATH, getSpriteName(), 0, x, y));
        }
    }
}
