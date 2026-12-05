package org.l0vpre.shelter;

/** Tracks a shot clip using simulated time and a monotonic shot counter. */
public class HeroAnimation {
    private long lastShotSequence;
    private double shotElapsedMillis = -1;

    public void reset() {
        lastShotSequence = 0;
        shotElapsedMillis = -1;
    }

    public void update(long shotSequence, float simulatedDelta, boolean hasShoot, long shootDuration) {
        if (shotSequence < lastShotSequence) {
            lastShotSequence = shotSequence;
            shotElapsedMillis = -1;
            return;
        }
        if (shotElapsedMillis >= 0) {
            shotElapsedMillis += Math.max(0, simulatedDelta) * 1000.0;
        }
        if (!hasShoot || shotElapsedMillis >= shootDuration) {
            shotElapsedMillis = -1;
        }
        if (shotSequence > lastShotSequence) {
            lastShotSequence = shotSequence;
            if (hasShoot && shotElapsedMillis < 0) {
                shotElapsedMillis = 0;
            }
        }
    }

    public String tag() {
        return shotElapsedMillis >= 0 ? "shoot" : "idle";
    }

    public long elapsedMillis(long idleElapsedMillis) {
        return shotElapsedMillis >= 0 ? (long) shotElapsedMillis : idleElapsedMillis;
    }
}
