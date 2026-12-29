package org.l0vpre.shelter;

/** Immutable visual snapshot of one attack; age is simulated seconds. */
public record ShotEffect(String weaponId, float startX, float startY, float targetX, float targetY,
        float radius, float age) {
}
