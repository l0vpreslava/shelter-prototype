package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.Test;
import org.l0vpre.shelter.audio.AudioBackend;
import org.l0vpre.shelter.audio.AudioCatalog;
import org.l0vpre.shelter.audio.AudioManager;
import org.l0vpre.shelter.audio.AudioSettings;
import org.l0vpre.shelter.audio.MusicCue;
import org.l0vpre.shelter.audio.MusicHandle;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Fake-backend checks: loading, voice IDs, caps, failures and dispose. */
public class QaAudioBackendTest {
    private static final class FakeSound implements org.l0vpre.shelter.audio.SoundHandle {
        final String path;
        final List<Long> playIds = new ArrayList<>();
        final List<Float> volumes = new ArrayList<>();
        final List<Float> pitches = new ArrayList<>();
        final List<Float> pans = new ArrayList<>();
        final List<Long> stops = new ArrayList<>();
        final Set<Long> active = new HashSet<>();
        int disposeCalls;
        long nextId = 1;
        boolean failPlay;

        FakeSound(String path) {
            this.path = path;
        }

        @Override
        public long play(float volume, float pitch, float pan) {
            volumes.add(volume);
            pitches.add(pitch);
            pans.add(pan);
            if (failPlay) {
                return -1;
            }
            long id = nextId++;
            playIds.add(id);
            active.add(id);
            return id;
        }

        @Override
        public void stop(long id) {
            stops.add(id);
            active.remove(id);
        }

        @Override
        public void dispose() {
            disposeCalls++;
        }
    }

    private static final class FakeMusic implements MusicHandle {
        final String path;
        final List<Boolean> loops = new ArrayList<>();
        final List<Float> volumes = new ArrayList<>();
        int playCalls;
        int stopCalls;
        int pauseCalls;
        int resumeCalls;
        boolean playing;
        boolean looping;
        int disposeCalls;

        FakeMusic(String path) {
            this.path = path;
        }

        @Override
        public void play(boolean looping) {
            playCalls++;
            this.looping = looping;
            playing = true;
            loops.add(looping);
        }

        @Override
        public void stop() {
            stopCalls++;
            playing = false;
        }

        @Override
        public void pause() {
            pauseCalls++;
            playing = false;
        }

        @Override
        public void resume() {
            resumeCalls++;
            playing = true;
        }

        @Override
        public void setVolume(float volume) {
            volumes.add(volume);
        }

        @Override
        public void setLooping(boolean looping) {
            this.looping = looping;
        }

        @Override
        public boolean isPlaying() {
            return playing;
        }

        @Override
        public void dispose() {
            disposeCalls++;
            playing = false;
        }
    }

    private static final class FakeBackend implements AudioBackend {
        final List<String> soundLoads = new ArrayList<>();
        final List<String> musicLoads = new ArrayList<>();
        final Map<String, FakeSound> sounds = new HashMap<>();
        final Map<String, FakeMusic> music = new HashMap<>();
        final Set<String> missing = new HashSet<>();
        final Set<String> throwing = new HashSet<>();
        boolean available = true;
        boolean failPlay;
        int disposeCalls;

        @Override
        public org.l0vpre.shelter.audio.SoundHandle loadSound(String path) {
            soundLoads.add(path);
            if (throwing.contains(path)) {
                throw new IllegalStateException("corrupt sound " + path);
            }
            if (missing.contains(path)) {
                return null;
            }
            FakeSound handle = sounds.computeIfAbsent(path, FakeSound::new);
            handle.failPlay = failPlay;
            return handle;
        }

        @Override
        public MusicHandle loadMusic(String path) {
            musicLoads.add(path);
            if (throwing.contains(path)) {
                throw new IllegalStateException("corrupt music " + path);
            }
            if (missing.contains(path)) {
                return null;
            }
            return music.computeIfAbsent(path, FakeMusic::new);
        }

        @Override
        public boolean isAvailable() {
            return available;
        }

        @Override
        public void dispose() {
            disposeCalls++;
        }

        int totalPlays() {
            return sounds.values().stream().mapToInt(sound -> sound.playIds.size()).sum();
        }

        int activeVoices() {
            return sounds.values().stream().mapToInt(sound -> sound.active.size()).sum();
        }
    }

    private static AudioSettings settings() {
        return new AudioSettings();
    }

    private static AudioManager manager(FakeBackend backend, AudioCatalog catalog) {
        return new AudioManager(backend, catalog, settings(), new Random(5));
    }

    @Test
    public void constructorPreloadsCatalogOutsideUpdate() {
        FakeBackend backend = new FakeBackend();
        AudioCatalog catalog = AudioCatalog.bundled();
        AudioManager manager = manager(backend, catalog);

        assertTrue(manager.isAvailable());
        assertEquals(catalog.allSoundPaths().size(), backend.soundLoads.size());
        assertEquals(new HashSet<>(catalog.allSoundPaths()), new HashSet<>(backend.soundLoads));
        assertEquals(catalog.allMusicPaths().size(), backend.musicLoads.size());
        assertEquals(new HashSet<>(catalog.allMusicPaths().values()),
                new HashSet<>(backend.musicLoads));

        int loads = backend.soundLoads.size();
        manager.update(0.016f, new GameSession());
        assertEquals("update must not reload resources", loads, backend.soundLoads.size());
    }

    @Test
    public void catalogMapsMandatoryFamiliesAndMusicStates() {
        AudioCatalog catalog = AudioCatalog.bundled();
        assertTrue(catalog.allSoundPaths().size() >= 95);
        assertEquals(7, catalog.allMusicPaths().size());

        for (String weapon : new String[]{"pistol", "machinegun", "bow", "grenade", "shotgun",
                "assault-rifle", "grenade-launcher", "flamethrower", "sniper", "laser"}) {
            assertFalse("missing weapon family " + weapon,
                    catalog.soundPaths(GameEvent.of(GameEvent.Type.WEAPON_FIRE, weapon, 1)).isEmpty());
        }
        for (int quality : new int[]{2, 3, 4}) {
            assertFalse("missing merge family for quality " + quality,
                    catalog.soundPaths(GameEvent.of(GameEvent.Type.ITEM_MERGE, "pistol", quality))
                            .isEmpty());
        }
        assertTrue(catalog.soundPaths(GameEvent.of(GameEvent.Type.WEAPON_FIRE, "unknown", 1))
                .isEmpty());
        assertTrue(catalog.soundPaths(GameEvent.of(GameEvent.Type.RUN_START)).isEmpty());

        for (MusicCue cue : new MusicCue[]{MusicCue.MENU, MusicCue.PREPARATION,
                MusicCue.BATTLE, MusicCue.VICTORY, MusicCue.DEFEAT}) {
            String path = catalog.musicPath(cue);
            assertNotNull("missing music cue " + cue, path);
            assertTrue(path.endsWith(".ogg"));
        }
        assertNull(catalog.musicPath(MusicCue.NONE));
    }

    @Test
    public void weaponFireUsesCatalogPathAndFixedPitch() {
        FakeBackend backend = new FakeBackend();
        AudioCatalog catalog = AudioCatalog.bundled();
        AudioManager manager = manager(backend, catalog);
        GameEvent event = GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 1);
        List<String> paths = catalog.soundPaths(event);
        assertFalse(paths.isEmpty());

        manager.emit(event);

        int plays = paths.stream().mapToInt(path -> backend.sounds.get(path).playIds.size()).sum();
        assertTrue(plays >= 1);
        for (String path : paths) {
            FakeSound sound = backend.sounds.get(path);
            if (sound != null && !sound.pitches.isEmpty()) {
                for (float pitch : sound.pitches) {
                    assertEquals("pitch must stay at 1x", 1f, pitch, 0f);
                }
            }
        }
        assertTrue(manager.getActiveVoiceCount() >= 1);
    }

    @Test
    public void machinegunFourBulletsProduceFourVoices() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend, AudioCatalog.bundled());
        GameEvent fire = GameEvent.of(GameEvent.Type.WEAPON_FIRE, "machinegun", 1);

        for (int i = 0; i < 4; i++) {
            manager.emit(fire);
            // Real bullets are 0.12 s apart; the manager's anti-machinegun
            // suppression window must not merge them.
            manager.update(0.12f, null);
        }

        assertEquals(4, backend.totalPlays());
    }

    @Test
    public void voiceCapNeverExceedsTwelve() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend, AudioCatalog.bundled());
        GameEvent[] distinct = {
            GameEvent.of(GameEvent.Type.WEAPON_FIRE, "sniper", 1),
            GameEvent.of(GameEvent.Type.WEAPON_FIRE, "shotgun", 1),
            GameEvent.of(GameEvent.Type.EXPLOSION, "grenade", 1),
            GameEvent.of(GameEvent.Type.EXPLOSION, "grenade-launcher", 1),
            GameEvent.of(GameEvent.Type.BOSS_ARRIVE),
            GameEvent.of(GameEvent.Type.ENEMY_ATTACK, "boss", 0),
            GameEvent.of(GameEvent.Type.ENEMY_HIT, "boss", 0),
            GameEvent.of(GameEvent.Type.ENEMY_DEATH, "boss", 0),
            GameEvent.of(GameEvent.Type.BARRICADE_DESTROY),
            GameEvent.of(GameEvent.Type.PULSE_CAST),
            GameEvent.of(GameEvent.Type.ITEM_MERGE, "pistol", 4),
            GameEvent.of(GameEvent.Type.ITEM_MERGE, "pistol", 3),
            GameEvent.of(GameEvent.Type.ITEM_MERGE, "pistol", 2),
            GameEvent.of(GameEvent.Type.WAVE_START),
            GameEvent.of(GameEvent.Type.LEVEL_UP),
        };

        for (GameEvent event : distinct) {
            manager.emit(event);
            manager.update(0.03f, null);
            assertTrue(manager.getActiveVoiceCount() <= AudioManager.MAX_VOICES);
            assertTrue(backend.activeVoices() <= AudioManager.MAX_VOICES);
        }
        assertEquals(12, AudioManager.MAX_VOICES);

        long stops = backend.sounds.values().stream().mapToLong(sound -> sound.stops.size()).sum();
        assertTrue("a thirteenth voice must stop a lower-priority exact id", stops >= 1);
    }

    @Test
    public void negativePlayIdIsNotCountedAsVoice() {
        FakeBackend backend = new FakeBackend();
        backend.failPlay = true;
        AudioManager manager = manager(backend, AudioCatalog.bundled());

        manager.emit(GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 1));

        assertEquals(0, manager.getActiveVoiceCount());
        assertTrue(backend.totalPlays() == 0);
    }

    @Test
    public void missingSoundDoesNotStopOtherSounds() {
        AudioCatalog catalog = AudioCatalog.bundled();
        GameEvent click = GameEvent.of(GameEvent.Type.UI_CLICK);
        List<String> clickPaths = catalog.soundPaths(click);
        assertFalse(clickPaths.isEmpty());

        FakeBackend backend = new FakeBackend();
        backend.missing.add(clickPaths.get(0));
        AudioManager manager = manager(backend, catalog);

        manager.playUi(GameEvent.Type.UI_CLICK);
        assertFalse("missing handle must stay silent",
                backend.sounds.containsKey(clickPaths.get(0))
                        && !backend.sounds.get(clickPaths.get(0)).playIds.isEmpty());

        GameEvent pistol = GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 1);
        manager.emit(pistol);
        assertTrue(backend.totalPlays() >= 1);
    }

    @Test
    public void loadExceptionIsCaughtPerResource() {
        AudioCatalog catalog = AudioCatalog.bundled();
        FakeBackend backend = new FakeBackend();
        backend.throwing.add(catalog.allSoundPaths().get(0));

        AudioManager manager = manager(backend, catalog);

        assertNotNull(manager);
        manager.emit(GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 1));
        manager.update(0.016f, new GameSession());
        assertTrue(manager.isAvailable());
    }

    @Test
    public void nullDependenciesUseSafeDefaults() {
        AudioManager manager = new AudioManager(null, null, null, new Random(3));

        assertFalse(manager.isAvailable());
        manager.emit(GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 1));
        manager.playUi(GameEvent.Type.UI_CLICK);
        manager.playDenied(null);
        manager.update(0.016f, new GameSession());
        manager.dispose();
    }

    @Test
    public void unavailableBackendIsSilentAndSafe() {
        FakeBackend backend = new FakeBackend();
        backend.available = false;
        AudioManager manager = manager(backend, AudioCatalog.bundled());

        manager.emit(GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 1));
        manager.playUi(GameEvent.Type.UI_CLICK);
        manager.playDenied("gold");
        manager.update(1f, new GameSession());

        assertFalse(manager.isAvailable());
        assertEquals(0, manager.getActiveVoiceCount());
        assertEquals(0, backend.totalPlays());
    }

    @Test
    public void uiEntryPointRejectsNonUiTypes() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend, AudioCatalog.bundled());

        manager.playUi(GameEvent.Type.UI_CLICK);
        assertTrue(backend.totalPlays() >= 1);
        int afterClick = backend.totalPlays();

        manager.playUi(GameEvent.Type.WEAPON_FIRE);
        manager.playUi(null);
        assertEquals(afterClick, backend.totalPlays());

        manager.playUi(GameEvent.Type.UI_BACK);
        manager.playUi(GameEvent.Type.UI_SELECT);
        manager.playUi(GameEvent.Type.ITEM_PICKUP);
        assertEquals(afterClick + 3, backend.totalPlays());
    }

    @Test
    public void deniedPlaysDeniedSound() {
        FakeBackend backend = new FakeBackend();
        AudioCatalog catalog = AudioCatalog.bundled();
        AudioManager manager = manager(backend, catalog);

        manager.playDenied("gold");

        int plays = backend.sounds.entrySet().stream()
                .filter(entry -> entry.getKey().contains("ui-denied"))
                .mapToInt(entry -> entry.getValue().playIds.size()).sum();
        assertEquals(1, plays);
    }

    @Test
    public void stoppingAVoiceUsesItsExactPlayedId() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend, AudioCatalog.bundled());
        manager.emit(GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 1));

        FakeSound played = backend.sounds.values().stream()
                .filter(sound -> !sound.playIds.isEmpty()).findFirst().orElseThrow();
        long id = played.playIds.get(0);

        manager.pause();

        assertTrue("manager must stop the exact voice id", played.stops.contains(id));
        assertTrue("stop id must be the positive id returned by play", id > 0);
        assertEquals(0, manager.getActiveVoiceCount());
    }

    @Test
    public void disposeOwnsAndReleasesHandlesOnce() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend, AudioCatalog.bundled());

        manager.dispose();

        assertEquals(1, backend.disposeCalls);
        for (FakeSound sound : backend.sounds.values()) {
            assertEquals("each loaded sound is disposed exactly once", 1, sound.disposeCalls);
        }
        for (FakeMusic music : backend.music.values()) {
            assertEquals("each loaded music is disposed exactly once", 1, music.disposeCalls);
        }

        int plays = backend.totalPlays();
        manager.emit(GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 1));
        manager.update(1f, new GameSession());
        manager.dispose();
        assertEquals("methods are no-op after dispose", plays, backend.totalPlays());
        assertEquals(1, backend.disposeCalls);
        for (FakeSound sound : backend.sounds.values()) {
            assertEquals(1, sound.disposeCalls);
        }
        for (FakeMusic music : backend.music.values()) {
            assertEquals(1, music.disposeCalls);
        }
    }

    @Test
    public void panUsesFullStereoRange() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend, AudioCatalog.bundled());

        manager.emit(GameEvent.at(GameEvent.Type.ENEMY_HIT, "enemy-melee", 0, 10f, 500f));
        manager.emit(GameEvent.at(GameEvent.Type.ENEMY_ATTACK, "enemy-melee", 0, 530f, 500f));

        Float left = null;
        Float right = null;
        for (FakeSound sound : backend.sounds.values()) {
            for (float pan : sound.pans) {
                if (pan < 0 && left == null) {
                    left = pan;
                }
                if (pan > 0 && right == null) {
                    right = pan;
                }
            }
        }
        assertNotNull("left event must have a negative pan", left);
        assertNotNull("right event must have a positive pan", right);
        assertTrue("left pan should be clearly negative: " + left, left < -0.5f);
        assertTrue("right pan should be clearly positive: " + right, right > 0.5f);
    }

    @Test
    public void mutingStopsActiveSfxAndUnmuteRestoresNewOnes() {
        FakeBackend backend = new FakeBackend();
        AudioSettings settings = settings();
        AudioManager manager = new AudioManager(backend, AudioCatalog.bundled(), settings,
                new Random(9));
        manager.emit(GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 1));
        assertTrue(manager.getActiveVoiceCount() > 0);

        settings.setMuted(true);
        manager.update(0.1f, null);
        assertEquals("mute must silence voices already playing", 0,
                manager.getActiveVoiceCount());

        settings.setMuted(false);
        manager.emit(GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 1));
        assertTrue("unmute must allow new SFX", manager.getActiveVoiceCount() > 0);
    }

    @Test
    public void durationExpiryStopsTheExactVoiceBeforeForgettingIt() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend, AudioCatalog.bundled());
        manager.emit(GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 1));
        FakeSound played = backend.sounds.values().stream()
                .filter(sound -> !sound.playIds.isEmpty()).findFirst().orElseThrow();
        long id = played.playIds.get(0);

        for (int i = 0; i < 3; i++) {
            manager.update(0.1f, null);
        }

        assertTrue("expired voice must be stopped by id", played.stops.contains(id));
        assertEquals(0, manager.getActiveVoiceCount());
    }

    @Test
    public void muteSuppressesSfxWithoutDisposing() {
        FakeBackend backend = new FakeBackend();
        AudioSettings settings = settings();
        AudioManager manager = new AudioManager(backend, AudioCatalog.bundled(), settings,
                new Random(9));

        settings.setMuted(true);
        manager.emit(GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 1));
        manager.playUi(GameEvent.Type.UI_CLICK);
        assertEquals(0, backend.totalPlays());

        settings.setMuted(false);
        manager.emit(GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 1));
        assertTrue(backend.totalPlays() >= 1);
    }

    @Test
    public void lowerSfxVolumeNeverIncreasesPlayVolume() {
        FakeBackend backend = new FakeBackend();
        AudioSettings settings = settings();
        settings.setSfxVolume(0.2f);
        AudioManager manager = new AudioManager(backend, AudioCatalog.bundled(), settings,
                new Random(9));
        manager.emit(GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 1));

        boolean played = false;
        for (FakeSound sound : backend.sounds.values()) {
            for (float volume : sound.volumes) {
                played = true;
                assertTrue(volume >= 0f && volume <= 0.2f + 0.0001f);
            }
        }
        assertTrue(played);
    }
}
