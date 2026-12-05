package org.l0vpre.shelter;

public record WaveDefinition(int enemyCount, int meleeHp, int rangedHp,
        float spawnInterval, boolean rangedEnabled) {
}
