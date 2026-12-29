package org.l0vpre.shelter;

public class WaveController {
    private static final float[] SPAWN_X = {120, 220, 320, 420};

    private final Battle battle;
    private final WaveDefinition definition;
    private final int waveNumber;
    private int spawned;
    private float spawnTimer;
    private boolean complete;

    public WaveController(Battle battle) {
        this(battle, 1);
    }

    public WaveController(Battle battle, int waveNumber) {
        this.battle = battle;
        this.waveNumber = waveNumber;
        this.definition = PrototypeWaves.forWave(waveNumber);
    }

    public int getRemainingSpawns() {
        return definition.enemyCount() - spawned;
    }

    public boolean isComplete() {
        return complete;
    }

    public void checkComplete() {
        if (!battle.isGameOver() && spawned == definition.enemyCount() && battle.getEnemies().isEmpty()) {
            complete = true;
        }
    }

    public void update(float delta, float spawnY) {
        if (complete || battle.isGameOver() || delta <= 0) {
            return;
        }

        float remaining = delta;
        while (remaining > 0 && !complete && !battle.isGameOver()) {
            if (spawned < definition.enemyCount() && spawnTimer <= 0) {
                float x = SPAWN_X[spawned % SPAWN_X.length];
                boolean ranged = definition.rangedEnabled() && (spawned + 1) % 4 == 0;
                if (PrototypeWaves.isBossWave(waveNumber) && spawned == definition.enemyCount() - 1) {
                    battle.addEnemy(new BossEnemy(x, spawnY, PrototypeWaves.bossHp(waveNumber), 25));
                } else {
                    battle.addEnemy(ranged
                            ? new RangedEnemy(x, spawnY, definition.rangedHp(), 30)
                            : new MeleeEnemy(x, spawnY, definition.meleeHp(), 35));
                }
                spawned++;
                spawnTimer = definition.spawnInterval();
            }

            float step = remaining;
            if (spawned < definition.enemyCount()) {
                step = Math.min(step, spawnTimer);
            }

            battle.update(step);
            remaining -= step;
            spawnTimer -= step;

            checkComplete();
            if (battle.hasPendingLevel()) {
                break;
            }
        }
    }
}
