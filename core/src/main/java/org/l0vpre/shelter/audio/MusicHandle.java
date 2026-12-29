package org.l0vpre.shelter.audio;

/** Small abstraction over one loaded music stream. */
public interface MusicHandle {
    void play(boolean looping);

    void stop();

    void pause();

    void resume();

    void setVolume(float volume);

    void setLooping(boolean looping);

    boolean isPlaying();

    void dispose();
}
