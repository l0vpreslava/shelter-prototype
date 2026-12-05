package org.l0vpre.shelter;

/** Temporary progression for testing; original-game wave values are not known. */
public final class PrototypeWaves {
    private PrototypeWaves() {
    }

    public static WaveDefinition forWave(int number) {
        if (number < 1 || number > PrototypeBalance.MAX_WAVE) {
            throw new IllegalArgumentException("Wave must be between 1 and " + PrototypeBalance.MAX_WAVE);
        }
        int growth = (number - 1) / 3;
        return new WaveDefinition(Math.min(24, 4 + (number - 1)),
                15 + growth, 12 + growth, Math.max(0.3f, 0.8f - 0.005f * (number - 1)), number >= 3);
    }
}
