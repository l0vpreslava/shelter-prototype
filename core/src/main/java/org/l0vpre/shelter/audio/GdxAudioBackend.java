package org.l0vpre.shelter.audio;

import java.util.HashSet;
import java.util.Set;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;

/** libGDX implementation used by desktop and Android launchers. */
public final class GdxAudioBackend implements AudioBackend {
    private static final String TAG = "ShelterPrototype";

    private final Set<String> reportedFailures = new HashSet<>();
    private boolean available;
    private boolean disposed;

    public GdxAudioBackend() {
        try {
            available = Gdx.audio != null && Gdx.files != null;
            if (!available) {
                reportOnce("unavailable", new IllegalStateException("Gdx.audio unavailable"));
            }
            // Availability means the backend facade exists, not that sound was
            // heard. Never gate all audio on one optional resource's health.
            // The desktop QA probe separately verifies the real output device.
        } catch (RuntimeException exception) {
            available = false;
            reportOnce("unavailable", exception);
        }
    }

    @Override
    public SoundHandle loadSound(String path) {
        if (!isAvailable() || path == null) {
            return null;
        }
        try {
            Sound sound = Gdx.audio.newSound(Gdx.files.internal(path));
            return sound == null ? null : new GdxSound(this, path, sound);
        } catch (RuntimeException exception) {
            reportOnce("load-sound:" + path, exception);
            return null;
        }
    }

    @Override
    public MusicHandle loadMusic(String path) {
        if (!isAvailable() || path == null) {
            return null;
        }
        try {
            Music music = Gdx.audio.newMusic(Gdx.files.internal(path));
            return music == null ? null : new GdxMusic(this, path, music);
        } catch (RuntimeException exception) {
            reportOnce("load-music:" + path, exception);
            return null;
        }
    }

    @Override
    public boolean isAvailable() {
        return !disposed && available;
    }

    @Override
    public void dispose() {
        // AudioManager owns and disposes successfully loaded handles.
        disposed = true;
        available = false;
    }

    private void reportOnce(String key, RuntimeException exception) {
        if (!reportedFailures.add(key)) {
            return;
        }
        if (Gdx.app != null) {
            Gdx.app.log(TAG, "audio error: " + key + ": " + exception.getMessage());
        }
    }

    private static final class GdxSound implements SoundHandle {
        private final GdxAudioBackend owner;
        private final String path;
        private final Sound sound;
        private boolean disposed;

        private GdxSound(GdxAudioBackend owner, String path, Sound sound) {
            this.owner = owner;
            this.path = path;
            this.sound = sound;
        }

        @Override
        public long play(float volume, float pitch, float pan) {
            if (disposed) {
                return -1;
            }
            try {
                return sound.play(volume, pitch, pan);
            } catch (RuntimeException exception) {
                owner.reportOnce("sound-play:" + path, exception);
                return -1;
            }
        }

        @Override
        public void stop(long id) {
            if (disposed || id < 0) {
                return;
            }
            try {
                sound.stop(id);
            } catch (RuntimeException exception) {
                owner.reportOnce("sound-stop:" + path, exception);
            }
        }

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
            try {
                sound.dispose();
            } catch (RuntimeException exception) {
                owner.reportOnce("sound-dispose:" + path, exception);
            }
        }
    }

    private static final class GdxMusic implements MusicHandle {
        private final GdxAudioBackend owner;
        private final String path;
        private final Music music;
        private boolean disposed;

        private GdxMusic(GdxAudioBackend owner, String path, Music music) {
            this.owner = owner;
            this.path = path;
            this.music = music;
        }

        @Override
        public void play(boolean looping) {
            if (disposed) {
                return;
            }
            try {
                music.setLooping(looping);
                music.play();
            } catch (RuntimeException exception) {
                owner.reportOnce("music-play:" + path, exception);
            }
        }

        @Override
        public void stop() {
            if (disposed) {
                return;
            }
            try {
                music.stop();
            } catch (RuntimeException exception) {
                owner.reportOnce("music-stop:" + path, exception);
            }
        }

        @Override
        public void pause() {
            if (disposed) {
                return;
            }
            try {
                music.pause();
            } catch (RuntimeException exception) {
                owner.reportOnce("music-pause:" + path, exception);
            }
        }

        @Override
        public void resume() {
            if (disposed) {
                return;
            }
            try {
                music.play();
            } catch (RuntimeException exception) {
                owner.reportOnce("music-resume:" + path, exception);
            }
        }

        @Override
        public void setVolume(float volume) {
            if (disposed) {
                return;
            }
            try {
                music.setVolume(volume);
            } catch (RuntimeException exception) {
                owner.reportOnce("music-volume:" + path, exception);
            }
        }

        @Override
        public void setLooping(boolean looping) {
            if (disposed) {
                return;
            }
            try {
                music.setLooping(looping);
            } catch (RuntimeException exception) {
                owner.reportOnce("music-loop:" + path, exception);
            }
        }

        @Override
        public boolean isPlaying() {
            if (disposed) {
                return false;
            }
            try {
                return music.isPlaying();
            } catch (RuntimeException exception) {
                owner.reportOnce("music-playing:" + path, exception);
                return false;
            }
        }

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
            try {
                music.dispose();
            } catch (RuntimeException exception) {
                owner.reportOnce("music-dispose:" + path, exception);
            }
        }
    }
}
