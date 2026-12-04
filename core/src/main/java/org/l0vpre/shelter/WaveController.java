package org.l0vpre.shelter;

public class WaveController {
    private static final int ENEMY_COUNT = 4;
    private static final float SPAWN_INTERVAL = 0.8f;
    private static final float[] SPAWN_X = {120, 220, 320, 420};

    private final Battle battle;
    private int spawned;
    private float spawnTimer;
    private boolean complete;

    public WaveController(Battle battle) {
        this.battle = battle;
    }

    public int getRemainingSpawns() {
        return ENEMY_COUNT - spawned;
    }

    public boolean isComplete() {
        return complete;
    }

    public void checkComplete() {
        if (!battle.isGameOver() && spawned == ENEMY_COUNT && battle.getEnemies().isEmpty()) {
            complete = true;
        }
    }

    public void update(float delta, float spawnY) {
        if (complete || battle.isGameOver() || delta <= 0) {
            return;
        }

        float remaining = delta;
        while (remaining > 0 && !complete && !battle.isGameOver()) {
            if (spawned < ENEMY_COUNT && spawnTimer <= 0) {
                battle.addEnemy(new MeleeEnemy(SPAWN_X[spawned], spawnY));
                spawned++;
                spawnTimer = SPAWN_INTERVAL;
            }

            float step = remaining;
            if (spawned < ENEMY_COUNT) {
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
