package org.l0vpre.shelter.audio;

import com.badlogic.gdx.Preferences;

/** Stores audio preferences separately from the record store. */
public final class AudioSettingsStore {
    public static final String PREFERENCES_NAME = "shelter-prototype-audio";

    private static final String MUSIC_VOLUME = "musicVolume";
    private static final String SFX_VOLUME = "sfxVolume";
    private static final String MUTED = "muted";

    private final Preferences preferences;

    public AudioSettingsStore(Preferences preferences) {
        this.preferences = preferences;
    }

    public AudioSettings load() {
        AudioSettings settings = new AudioSettings();
        if (preferences == null) {
            return settings;
        }
        try {
            settings.setMusicVolume(preferences.getFloat(MUSIC_VOLUME, AudioSettings.DEFAULT_MUSIC_VOLUME));
            settings.setSfxVolume(preferences.getFloat(SFX_VOLUME, AudioSettings.DEFAULT_SFX_VOLUME));
            settings.setMuted(preferences.getBoolean(MUTED, false));
        } catch (RuntimeException exception) {
            return new AudioSettings();
        }
        return settings;
    }

    /** Call only after a confirmed user change; this performs the flush. */
    public void save(AudioSettings settings) {
        if (preferences == null || settings == null) {
            return;
        }
        try {
            preferences.putFloat(MUSIC_VOLUME, settings.getMusicVolume());
            preferences.putFloat(SFX_VOLUME, settings.getSfxVolume());
            preferences.putBoolean(MUTED, settings.isMuted());
            preferences.flush();
        } catch (RuntimeException ignored) {
            // Audio preferences must never stop the game.
        }
    }
}
