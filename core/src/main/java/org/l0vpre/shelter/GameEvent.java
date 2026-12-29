package org.l0vpre.shelter;

/**
 * Immutable notification about a fact that already happened in the model.
 * Coordinates are advisory and never affect damage or simulation.
 */
public record GameEvent(Type type, String subject, int value, float x, float y) {
    public enum Type {
        WEAPON_FIRE,
        EXPLOSION,
        CRITICAL,
        ENEMY_HIT,
        ENEMY_DEATH,
        ENEMY_ATTACK,
        BOSS_ARRIVE,
        BARRICADE_HIT,
        BARRICADE_DESTROY,
        HEAL,
        PULSE_CAST,
        PULSE_READY,
        ITEM_PLACE,
        ITEM_MERGE,
        REFRESH,
        LEVEL_UP,
        TRAIT_SELECT,
        TRAIT_CONFIRM,
        EXPAND_ON,
        EXPAND_OFF,
        EXPAND_RESET,
        EXPAND_CONFIRM,
        WAVE_START,
        WAVE_COMPLETE,
        RUN_START,
        RUN_END,
        ACTION_DENIED,
        UI_CLICK,
        UI_BACK,
        UI_SELECT,
        ITEM_PICKUP,
        STATUS_SLOW,
        STATUS_STUN,
        STATUS_VULNERABLE,
        REFLECT
    }

    public GameEvent {
        if (type == null) {
            throw new IllegalArgumentException("Event type must not be null");
        }
        subject = subject == null ? "" : subject;
    }

    public static GameEvent of(Type type) {
        return new GameEvent(type, "", 0, 0, 0);
    }

    public static GameEvent of(Type type, String subject, int value) {
        return new GameEvent(type, subject, value, 0, 0);
    }

    public static GameEvent at(Type type, String subject, int value, float x, float y) {
        return new GameEvent(type, subject, value, x, y);
    }
}
