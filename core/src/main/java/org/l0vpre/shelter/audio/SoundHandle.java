package org.l0vpre.shelter.audio;

/** Small abstraction over one loaded short sound; a handle may play several voices. */
public interface SoundHandle {
    /**
     * Starts one voice.
     *
     * @return non-negative voice id, or a negative value when playback failed
     */
    long play(float volume, float pitch, float pan);

    /** Stops one voice previously returned by {@link #play(float, float, float)}. */
    void stop(long id);

    void dispose();
}
