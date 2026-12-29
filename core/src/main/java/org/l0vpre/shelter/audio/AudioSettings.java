package org.l0vpre.shelter.audio;

/** Independent Music/SFX volumes and mute flag; invalid values fall back to defaults. */
public final class AudioSettings {
    public static final float DEFAULT_MUSIC_VOLUME = 0.7f;
    public static final float DEFAULT_SFX_VOLUME = 0.8f;

    private float musicVolume = DEFAULT_MUSIC_VOLUME;
    private float sfxVolume = DEFAULT_SFX_VOLUME;
    private boolean muted;

    public float getMusicVolume() {
        return musicVolume;
    }

    public void setMusicVolume(float value) {
        musicVolume = clamp(value, DEFAULT_MUSIC_VOLUME);
    }

    public float getSfxVolume() {
        return sfxVolume;
    }

    public void setSfxVolume(float value) {
        sfxVolume = clamp(value, DEFAULT_SFX_VOLUME);
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public boolean isMusicEnabled() {
        return !muted && musicVolume > 0;
    }

    public boolean isSfxEnabled() {
        return !muted && sfxVolume > 0;
    }

    /** NaN/Infinity and out-of-range values become a safe default. */
    private static float clamp(float value, float fallback) {
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return fallback;
        }
        return Math.max(0f, Math.min(1f, value));
    }
}
