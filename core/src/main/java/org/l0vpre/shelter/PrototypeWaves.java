package org.l0vpre.shelter;

/** Temporary progression for testing; original-game wave values are not known. */
public final class PrototypeWaves {
    private PrototypeWaves() {
    }

    public static WaveDefinition forWave(int number) {
        if (number < 1 || number > PrototypeBalance.MAX_WAVE) {
            throw new IllegalArgumentException("Wave must be between 1 and " + PrototypeBalance.MAX_WAVE);
        }
        // Original enemy HP and wave composition are unknown. This curve puts
        // enemy HP on the same rough scale as the observed weapon ATK cards.
        int growth = number - 1;
        int meleeHp = (int) Math.round(120 + 20 * growth + 0.30 * growth * growth);
        int rangedHp = (int) Math.round(meleeHp * 0.8);
        return new WaveDefinition(Math.min(24, 4 + growth), meleeHp, rangedHp,
                Math.max(0.3f, 0.8f - 0.005f * growth), number >= 3);
    }
    /** Temporary boss schedule and health; not known original values. */
    public static boolean isBossWave(int number) {
        if (number < 1 || number > PrototypeBalance.MAX_WAVE) {
            throw new IllegalArgumentException("Invalid wave: " + number);
        }
        return number % 10 == 0 || number == PrototypeBalance.MAX_WAVE;
    }

    public static int bossHp(int number) {
        return forWave(number).meleeHp() * 3;
    }
}
