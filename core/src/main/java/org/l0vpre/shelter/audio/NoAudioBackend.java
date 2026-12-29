package org.l0vpre.shelter.audio;

/** Explicit silent backend for hidden or no-device runs. */
public final class NoAudioBackend implements AudioBackend {
    @Override
    public SoundHandle loadSound(String path) {
        return null;
    }

    @Override
    public MusicHandle loadMusic(String path) {
        return null;
    }

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public void dispose() {
    }
}
