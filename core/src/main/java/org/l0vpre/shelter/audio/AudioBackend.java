package org.l0vpre.shelter.audio;

/**
 * Audio device abstraction. Load methods return null for a missing, unreadable or
 * unsupported resource. The backend never owns loaded handles: AudioManager disposes
 * each successfully loaded handle exactly once and then calls {@link #dispose()}.
 */
public interface AudioBackend {
    SoundHandle loadSound(String path);

    MusicHandle loadMusic(String path);

    boolean isAvailable();

    void dispose();
}
