package org.l0vpre.shelter;

public record RunResult(boolean victory, int reachedWave, int completedWaves, int kills, int gold,
        int goldEarned, int goldSpent) {
    public RunResult(boolean victory, int reachedWave, int completedWaves, int kills, int gold) {
        this(victory, reachedWave, completedWaves, kills, gold, gold, 0);
    }

    public long score() {
        return (long) completedWaves * PrototypeBalance.SCORE_PER_COMPLETED_WAVE
                + (long) kills * PrototypeBalance.SCORE_PER_KILL;
    }
}
