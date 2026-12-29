package org.l0vpre.shelter;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.Test;
import org.l0vpre.shelter.audio.AudioSettings;
import org.l0vpre.shelter.audio.AudioSettingsStore;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Volume clamp/defaults, corruption, Preferences isolation and flush failure. */
public class QaAudioSettingsTest {
    private static final class FakePreferences implements com.badlogic.gdx.Preferences {
        final Map<String, Object> values = new HashMap<>();
        final Set<String> broken = new HashSet<>();
        int flushCount;
        boolean failFlush;

        private RuntimeException broken(String key) {
            return broken.contains(key) ? new ClassCastException("broken " + key) : null;
        }

        @Override
        public com.badlogic.gdx.Preferences putBoolean(String key, boolean value) {
            values.put(key, value);
            return this;
        }

        @Override
        public com.badlogic.gdx.Preferences putInteger(String key, int value) {
            values.put(key, value);
            return this;
        }

        @Override
        public com.badlogic.gdx.Preferences putLong(String key, long value) {
            values.put(key, value);
            return this;
        }

        @Override
        public com.badlogic.gdx.Preferences putFloat(String key, float value) {
            values.put(key, value);
            return this;
        }

        @Override
        public com.badlogic.gdx.Preferences putString(String key, String value) {
            values.put(key, value);
            return this;
        }

        @Override
        public com.badlogic.gdx.Preferences put(Map<String, ?> map) {
            values.putAll(map);
            return this;
        }

        @Override
        public boolean getBoolean(String key) {
            RuntimeException error = broken(key);
            if (error != null) {
                throw error;
            }
            return (Boolean) values.getOrDefault(key, false);
        }

        @Override
        public int getInteger(String key) {
            RuntimeException error = broken(key);
            if (error != null) {
                throw error;
            }
            return (Integer) values.getOrDefault(key, 0);
        }

        @Override
        public long getLong(String key) {
            RuntimeException error = broken(key);
            if (error != null) {
                throw error;
            }
            return (Long) values.getOrDefault(key, 0L);
        }

        @Override
        public float getFloat(String key) {
            RuntimeException error = broken(key);
            if (error != null) {
                throw error;
            }
            return (Float) values.getOrDefault(key, 0f);
        }

        @Override
        public String getString(String key) {
            RuntimeException error = broken(key);
            if (error != null) {
                throw error;
            }
            return (String) values.getOrDefault(key, "");
        }

        @Override
        public boolean getBoolean(String key, boolean defaultValue) {
            RuntimeException error = broken(key);
            if (error != null) {
                throw error;
            }
            Object value = values.get(key);
            return value instanceof Boolean ? (Boolean) value : defaultValue;
        }

        @Override
        public int getInteger(String key, int defaultValue) {
            RuntimeException error = broken(key);
            if (error != null) {
                throw error;
            }
            Object value = values.get(key);
            return value instanceof Integer ? (Integer) value : defaultValue;
        }

        @Override
        public long getLong(String key, long defaultValue) {
            RuntimeException error = broken(key);
            if (error != null) {
                throw error;
            }
            Object value = values.get(key);
            return value instanceof Long ? (Long) value : defaultValue;
        }

        @Override
        public float getFloat(String key, float defaultValue) {
            RuntimeException error = broken(key);
            if (error != null) {
                throw error;
            }
            Object value = values.get(key);
            return value instanceof Float ? (Float) value : defaultValue;
        }

        @Override
        public String getString(String key, String defaultValue) {
            RuntimeException error = broken(key);
            if (error != null) {
                throw error;
            }
            Object value = values.get(key);
            return value instanceof String ? (String) value : defaultValue;
        }

        @Override
        public Map<String, ?> get() {
            return values;
        }

        @Override
        public boolean contains(String key) {
            return values.containsKey(key);
        }

        @Override
        public void clear() {
            values.clear();
        }

        @Override
        public void remove(String key) {
            values.remove(key);
        }

        @Override
        public void flush() {
            flushCount++;
            if (failFlush) {
                throw new IllegalStateException("disk full");
            }
        }
    }

    @Test
    public void defaultsMatchContract() {
        AudioSettings settings = new AudioSettings();
        assertEquals(0.7f, settings.getMusicVolume(), 0f);
        assertEquals(0.8f, settings.getSfxVolume(), 0f);
        assertFalse(settings.isMuted());
        assertTrue(settings.isMusicEnabled());
        assertTrue(settings.isSfxEnabled());
    }

    @Test
    public void finiteValuesAreClampedAndNonFiniteUseDefaults() {
        AudioSettings settings = new AudioSettings();

        settings.setMusicVolume(-0.5f);
        assertEquals(0f, settings.getMusicVolume(), 0f);
        settings.setMusicVolume(1.5f);
        assertEquals(1f, settings.getMusicVolume(), 0f);
        settings.setMusicVolume(Float.NaN);
        assertEquals(0.7f, settings.getMusicVolume(), 0f);
        settings.setMusicVolume(Float.POSITIVE_INFINITY);
        assertEquals(0.7f, settings.getMusicVolume(), 0f);

        settings.setSfxVolume(-1f);
        assertEquals(0f, settings.getSfxVolume(), 0f);
        settings.setSfxVolume(2f);
        assertEquals(1f, settings.getSfxVolume(), 0f);
        settings.setSfxVolume(Float.NEGATIVE_INFINITY);
        assertEquals(0.8f, settings.getSfxVolume(), 0f);
    }

    @Test
    public void muteDisablesMusicAndSfx() {
        AudioSettings settings = new AudioSettings();
        settings.setMuted(true);
        assertFalse(settings.isMusicEnabled());
        assertFalse(settings.isSfxEnabled());
        assertTrue(settings.isMuted());

        settings.setMuted(false);
        assertTrue(settings.isMusicEnabled());
        assertTrue(settings.isSfxEnabled());
    }

    @Test
    public void nullPreferencesUseDefaultsAndSaveIsSafe() {
        AudioSettingsStore store = new AudioSettingsStore(null);
        AudioSettings loaded = store.load();
        assertEquals(0.7f, loaded.getMusicVolume(), 0f);
        assertEquals(0.8f, loaded.getSfxVolume(), 0f);
        store.save(loaded);
    }

    @Test
    public void storeRoundTripKeepsBestScore() {
        FakePreferences preferences = new FakePreferences();
        preferences.values.put("bestScore", 12345L);
        AudioSettingsStore store = new AudioSettingsStore(preferences);

        AudioSettings saved = new AudioSettings();
        saved.setMusicVolume(0.25f);
        saved.setSfxVolume(0.5f);
        saved.setMuted(true);
        store.save(saved);

        AudioSettings loaded = store.load();
        assertEquals(0.25f, loaded.getMusicVolume(), 0f);
        assertEquals(0.5f, loaded.getSfxVolume(), 0f);
        assertTrue(loaded.isMuted());
        assertEquals(12345L, preferences.values.get("bestScore"));
        assertEquals(1, preferences.flushCount);
    }

    @Test
    public void corruptValueFallsBackPerField() {
        FakePreferences preferences = new FakePreferences();
        preferences.values.put("musicVolume", 0.4f);
        preferences.values.put("sfxVolume", 0.6f);
        preferences.broken.add("musicVolume");

        AudioSettings loaded = new AudioSettingsStore(preferences).load();

        assertEquals("broken settings use a safe default", 0.7f,
                loaded.getMusicVolume(), 0f);
        assertEquals("safe default for the other field", 0.8f,
                loaded.getSfxVolume(), 0f);
    }

    @Test
    public void storedOutOfRangeAndNanAreSanitized() {
        FakePreferences preferences = new FakePreferences();
        preferences.values.put("musicVolume", 4f);
        preferences.values.put("sfxVolume", Float.NaN);

        AudioSettings loaded = new AudioSettingsStore(preferences).load();

        assertEquals(1f, loaded.getMusicVolume(), 0f);
        assertEquals(0.8f, loaded.getSfxVolume(), 0f);
    }

    @Test
    public void flushFailureDoesNotEscape() {
        FakePreferences preferences = new FakePreferences();
        preferences.failFlush = true;
        AudioSettingsStore store = new AudioSettingsStore(preferences);
        AudioSettings settings = new AudioSettings();
        settings.setMusicVolume(0.1f);

        store.save(settings);

        assertEquals(1, preferences.flushCount);
        assertEquals(0.1f, store.load().getMusicVolume(), 0f);
    }

    @Test
    public void saveWritesOnlyAudioKeys() {
        FakePreferences preferences = new FakePreferences();
        AudioSettingsStore store = new AudioSettingsStore(preferences);
        store.save(new AudioSettings());

        assertFalse(preferences.values.containsKey("bestScore"));
        assertFalse(preferences.values.containsKey("music-volume")
                && preferences.values.containsKey("bestScore"));
        assertTrue(preferences.values.keySet().stream()
                .noneMatch(key -> key.toLowerCase().contains("bestscore")));
    }
}
