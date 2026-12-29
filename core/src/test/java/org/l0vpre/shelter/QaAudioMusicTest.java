package org.l0vpre.shelter;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.Test;
import org.l0vpre.shelter.audio.AudioBackend;
import org.l0vpre.shelter.audio.AudioCatalog;
import org.l0vpre.shelter.audio.AudioManager;
import org.l0vpre.shelter.audio.AudioSettings;
import org.l0vpre.shelter.audio.MusicCue;
import org.l0vpre.shelter.audio.MusicHandle;
import org.l0vpre.shelter.audio.SoundHandle;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Music state machine, looping, transitions and pause/resume with a fake backend. */
public class QaAudioMusicTest {
    private static final class FakeSound implements SoundHandle {
        int plays;
        int disposeCalls;

        @Override
        public long play(float volume, float pitch, float pan) {
            return ++plays;
        }

        @Override
        public void stop(long id) {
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

        void finishNaturally() {
            playing = false;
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
        final Map<String, FakeSound> sounds = new HashMap<>();
        final Map<String, FakeMusic> music = new HashMap<>();
        final List<String> missingMusic = new ArrayList<>();
        int disposeCalls;

        @Override
        public SoundHandle loadSound(String path) {
            return sounds.computeIfAbsent(path, ignored -> new FakeSound());
        }

        @Override
        public MusicHandle loadMusic(String path) {
            if (missingMusic.contains(path)) {
                return null;
            }
            return music.computeIfAbsent(path, FakeMusic::new);
        }

        @Override
        public boolean isAvailable() {
            return true;
        }

        @Override
        public void dispose() {
            disposeCalls++;
        }

        int soundPlays() {
            return sounds.values().stream().mapToInt(sound -> sound.plays).sum();
        }

        int playingMusic() {
            return (int) music.values().stream().filter(music -> music.playing).count();
        }
    }

    private static GameSession menuSession() {
        return new GameSession(new Random(1), new Random(2), new Random(3));
    }

    private static GameSession preparingSession() {
        GameSession session = menuSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        return session;
    }

    private static GameSession playingSession() {
        GameSession session = preparingSession();
        assertTrue(session.startWave());
        return session;
    }

    private static GameSession choosingTraitSession() {
        GameSession session = playingSession();
        for (int i = 0; i < 6; i++) {
            session.getProgress().rewardKill();
        }
        session.update(2.5f, 864);
        for (Enemy enemy : new ArrayList<>(session.getBattle().getEnemies())) {
            enemy.takeDamage(enemy.getHp() + 1);
        }
        session.update(0.1f, 864);
        assertEquals(GameSession.State.CHOOSING_TRAIT, session.getState());
        return session;
    }

    private static GameSession gameOverSession() {
        GameSession session = playingSession();
        session.getBarricade().takeDamage(10000);
        session.update(0.1f, 864);
        assertEquals(GameSession.State.GAME_OVER, session.getState());
        return session;
    }

    private static GameSession victorySession() throws Exception {
        GameSession session = playingSession();
        setField(session, "state", GameSession.State.VICTORY);
        setField(session, "result", new RunResult(true, 99, 99, 2166, 50000));
        return session;
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static AudioManager manager(FakeBackend backend) {
        return new AudioManager(backend, AudioCatalog.bundled(), new AudioSettings(),
                new Random(11));
    }

    private static FakeMusic musicFor(FakeBackend backend, MusicCue cue) {
        String path = AudioCatalog.bundled().musicPath(cue);
        assertNotNull("catalog must provide " + cue, path);
        FakeMusic music = backend.music.get(path);
        assertNotNull("manager must preload " + path, music);
        return music;
    }

    @Test
    public void menuMusicStartsOnceAndLoops() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend);
        GameSession session = menuSession();

        manager.update(0.016f, session);
        FakeMusic menu = musicFor(backend, MusicCue.MENU);
        assertEquals(1, menu.playCalls);
        assertTrue(menu.loops.get(0));
        assertEquals(MusicCue.MENU, manager.getCurrentMusicCue());

        for (int i = 0; i < 10; i++) {
            manager.update(0.016f, session);
        }
        assertEquals("stable state must not restart the track", 1, menu.playCalls);
        assertEquals(1, backend.playingMusic());
    }

    @Test
    public void preparationAndBattleSwitchOnce() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend);
        GameSession session = menuSession();
        manager.update(0.016f, session);

        session.start();
        TestFixtures.confirmExpansion(session);
        manager.update(0.016f, session);
        assertEquals(MusicCue.PREPARATION, manager.getCurrentMusicCue());
        assertEquals(1, musicFor(backend, MusicCue.PREPARATION).playCalls);

        assertTrue(session.startWave());
        manager.update(0.016f, session);
        manager.update(0.5f, session);
        assertEquals(MusicCue.BATTLE, manager.getCurrentMusicCue());
        assertEquals(1, musicFor(backend, MusicCue.BATTLE).playCalls);
        assertTrue(musicFor(backend, MusicCue.BATTLE).loops.get(0));
    }

    @Test
    public void transitionUsesAtMostTwoMusicVoicesAndSettlesToOne() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend);
        GameSession session = menuSession();
        manager.update(0.016f, session);

        session.start();
        TestFixtures.confirmExpansion(session);
        manager.update(0.016f, session);
        assertTrue("crossfade may use at most two tracks", backend.playingMusic() <= 2);

        for (int i = 0; i < 12; i++) {
            manager.update(0.1f, session);
        }
        assertEquals("one stable track after the transition", 1, backend.playingMusic());
    }

    @Test
    public void traitChoiceDoesNotRestartBattleMusic() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend);
        GameSession session = choosingTraitSession();
        manager.update(0.016f, session);
        manager.update(0.5f, session);
        FakeMusic battle = musicFor(backend, MusicCue.BATTLE);
        int plays = battle.playCalls;
        assertTrue(plays >= 1);

        manager.update(0.5f, session);
        assertEquals("trait selection must not restart the loop", plays, battle.playCalls);
        assertEquals(MusicCue.BATTLE, manager.getCurrentMusicCue());
    }

    @Test
    public void missingMusicIsSilentAndDoesNotStopTheGame() {
        FakeBackend backend = new FakeBackend();
        backend.missingMusic.add(AudioCatalog.bundled().musicPath(MusicCue.MENU));
        AudioManager manager = manager(backend);

        manager.update(0.016f, menuSession());
        manager.update(0.016f, menuSession());

        assertEquals(0, backend.playingMusic());
        assertEquals(MusicCue.MENU, manager.getCurrentMusicCue());
        assertTrue(manager.isAvailable());
    }

    @Test
    public void defeatTrackIsOneShot() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend);
        GameSession session = gameOverSession();

        for (int i = 0; i < 10; i++) {
            manager.update(0.1f, session);
        }
        FakeMusic defeat = musicFor(backend, MusicCue.DEFEAT);
        assertEquals(1, defeat.playCalls);
        assertFalse("defeat must not loop", defeat.loops.get(0));
        assertEquals(MusicCue.DEFEAT, manager.getCurrentMusicCue());

        for (int i = 0; i < 20; i++) {
            manager.update(0.5f, session);
        }
        assertEquals(1, defeat.playCalls);
    }

    @Test
    public void victoryTrackIsOneShot() throws Exception {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend);
        GameSession session = victorySession();

        for (int i = 0; i < 5; i++) {
            manager.update(0.1f, session);
        }
        FakeMusic victory = musicFor(backend, MusicCue.VICTORY);
        assertEquals(1, victory.playCalls);
        assertFalse("victory must not loop", victory.loops.get(0));
        assertEquals(MusicCue.VICTORY, manager.getCurrentMusicCue());

        manager.update(10f, session);
        assertEquals(1, victory.playCalls);
    }

    @Test
    public void bossPresenceSelectsBossCue() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend);
        GameSession session = playingSession();
        session.getBattle().addEnemy(new BossEnemy(270, 500, 1000, 0));

        manager.update(0.016f, session);
        manager.update(0.5f, session);

        assertEquals(MusicCue.BOSS, manager.getCurrentMusicCue());
        assertTrue(musicFor(backend, MusicCue.BOSS).playCalls >= 1);
    }

    @Test
    public void pauseStopsCombatSfxAndResumeDoesNotReplayThem() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend);
        GameSession session = playingSession();
        manager.update(0.016f, session);
        int before = backend.soundPlays();

        manager.pause();
        assertTrue(musicFor(backend, MusicCue.BATTLE).pauseCalls >= 1);
        manager.emit(GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 1));
        manager.emit(GameEvent.of(GameEvent.Type.ENEMY_DEATH, "enemy-melee", 0));
        assertEquals("pause must not queue combat sounds", before, backend.soundPlays());

        manager.resume();
        assertTrue(musicFor(backend, MusicCue.BATTLE).resumeCalls >= 1);
        manager.update(0.016f, session);
        assertEquals(before, backend.soundPlays());
        assertEquals(MusicCue.BATTLE, manager.getCurrentMusicCue());
    }

    @Test
    public void disposeStopsMusicAndIsIdempotent() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend);
        GameSession session = menuSession();
        manager.update(0.016f, session);
        FakeMusic menu = musicFor(backend, MusicCue.MENU);

        manager.dispose();
        assertEquals(1, menu.disposeCalls);
        assertEquals(1, backend.disposeCalls);
        manager.dispose();
        assertEquals(1, backend.disposeCalls);
    }

    @Test
    public void missingBossTrackFallsBackToMainBattle() {
        FakeBackend backend = new FakeBackend();
        backend.missingMusic.add(AudioCatalog.bundled().musicPath(MusicCue.BOSS));
        AudioManager manager = manager(backend);
        GameSession session = playingSession();
        session.getBattle().addEnemy(new BossEnemy(270, 500, 1000, 0));

        manager.update(0.1f, session);

        assertEquals("missing optional boss track must fall back to battle",
                MusicCue.BATTLE, manager.getCurrentMusicCue());
        assertTrue(musicFor(backend, MusicCue.BATTLE).playCalls >= 1);
    }

    @Test
    public void missingIntenseTrackFallsBackToMainBattle() throws Exception {
        FakeBackend backend = new FakeBackend();
        backend.missingMusic.add(AudioCatalog.bundled().musicPath(MusicCue.BATTLE_INTENSE));
        AudioManager manager = manager(backend);
        GameSession session = playingSession();
        setField(session, "currentWave", 50);

        manager.update(0.1f, session);

        assertEquals("missing optional intense track must fall back to battle",
                MusicCue.BATTLE, manager.getCurrentMusicCue());
        assertTrue(musicFor(backend, MusicCue.BATTLE).playCalls >= 1);
    }

    @Test
    public void longStableStateDoesNotRepeatPlay() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend);
        GameSession session = menuSession();
        manager.update(0.016f, session);
        FakeMusic menu = musicFor(backend, MusicCue.MENU);

        for (int i = 0; i < 300; i++) {
            manager.update(0.1f, session);
        }

        assertEquals("one loop start for a long stable state", 1, menu.playCalls);
        assertTrue(menu.playing);
    }

    @Test
    public void finishedResultFanfareIsNotRestartedOrResumed() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend);
        GameSession session = gameOverSession();
        for (int i = 0; i < 10 && musicFor(backend, MusicCue.DEFEAT).playCalls == 0; i++) {
            manager.update(0.1f, session);
        }
        FakeMusic defeat = musicFor(backend, MusicCue.DEFEAT);
        assertEquals(1, defeat.playCalls);

        defeat.finishNaturally();
        assertFalse(defeat.isPlaying());
        for (int i = 0; i < 20; i++) {
            manager.update(0.1f, session);
        }
        assertEquals("natural end must not restart the one-shot", 1, defeat.playCalls);

        int resumesBefore = defeat.resumeCalls;
        manager.pause();
        manager.resume();
        for (int i = 0; i < 5; i++) {
            manager.update(0.1f, session);
        }
        assertEquals("finished fanfare must not resume", resumesBefore,
                defeat.resumeCalls);
        assertEquals(1, defeat.playCalls);
    }

    @Test
    public void rapidCueChangesNeverExceedTwoVoicesAndSettleToOne() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend);
        GameSession menu = menuSession();
        GameSession preparing = preparingSession();
        GameSession battle = playingSession();
        GameSession boss = playingSession();
        boss.getBattle().addEnemy(new BossEnemy(270, 500, 1000, 0));

        manager.update(0.05f, menu);
        assertTrue(backend.playingMusic() <= 2);
        manager.update(0.05f, preparing);
        assertTrue(backend.playingMusic() <= 2);
        manager.update(0.05f, battle);
        assertTrue(backend.playingMusic() <= 2);
        manager.update(0.05f, boss);
        assertTrue(backend.playingMusic() <= 2);
        assertEquals(MusicCue.BOSS, manager.getCurrentMusicCue());
        manager.update(0.05f, menu);
        assertTrue(backend.playingMusic() <= 2);

        for (int i = 0; i < 20; i++) {
            manager.update(0.1f, menu);
        }
        assertEquals("one stable track after rapid transitions", 1, backend.playingMusic());
        assertEquals(MusicCue.MENU, manager.getCurrentMusicCue());
    }

    @Test
    public void normalEnemiesDoNotSelectBossAndBossDeathReturnsToBattle() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend);
        GameSession session = playingSession();
        Enemy normal = new MeleeEnemy(270, 500, 1000, 0);
        session.getBattle().addEnemy(normal);

        manager.update(0.016f, session);
        assertEquals(MusicCue.BATTLE, manager.getCurrentMusicCue());

        BossEnemy boss = new BossEnemy(280, 500, 1000, 0);
        session.getBattle().addEnemy(boss);
        manager.update(0.016f, session);
        assertEquals(MusicCue.BOSS, manager.getCurrentMusicCue());

        boss.takeDamage(boss.getHp() + 1);
        session.getBattle().update(0.01f);
        manager.update(0.016f, session);
        assertEquals("boss death must not leave the boss loop on", MusicCue.BATTLE,
                manager.getCurrentMusicCue());
        assertFalse(normal.getHp() <= 0);
    }

    @Test
    public void mutingAnAlreadyPlayingTrackSilencesItAndBackgroundKeepsItSilent() {
        FakeBackend backend = new FakeBackend();
        AudioSettings settings = new AudioSettings();
        AudioManager manager = new AudioManager(backend, AudioCatalog.bundled(), settings,
                new Random(14));
        GameSession menu = menuSession();
        manager.update(0.016f, menu);
        manager.update(0.1f, menu);
        FakeMusic menuMusic = musicFor(backend, MusicCue.MENU);
        assertTrue("test needs audible music before mute",
                menuMusic.volumes.get(menuMusic.volumes.size() - 1) > 0f);

        settings.setMuted(true);
        manager.update(0.1f, menu);
        assertEquals(0f, menuMusic.volumes.get(menuMusic.volumes.size() - 1), 0f);

        manager.pause();
        manager.resume();
        manager.update(0.1f, menu);
        assertEquals(0f, menuMusic.volumes.get(menuMusic.volumes.size() - 1), 0f);

        settings.setMuted(false);
        manager.update(0.2f, menu);
        assertTrue("unmute restores the current track",
                menuMusic.volumes.get(menuMusic.volumes.size() - 1) > 0f);
    }

    @Test
    public void mutedSettingsStaySilentThroughPauseResumeAndNewRun() {
        FakeBackend backend = new FakeBackend();
        AudioSettings settings = new AudioSettings();
        settings.setMuted(true);
        AudioManager manager = new AudioManager(backend, AudioCatalog.bundled(), settings,
                new Random(13));
        GameSession menu = menuSession();
        manager.update(0.016f, menu);
        FakeMusic menuMusic = musicFor(backend, MusicCue.MENU);
        assertTrue("muted menu must not become audible",
                menuMusic.volumes.stream().allMatch(volume -> volume == 0f));
        assertEquals(0, backend.soundPlays());

        manager.pause();
        manager.resume();
        manager.update(0.1f, menu);
        assertTrue(menuMusic.volumes.stream().allMatch(volume -> volume == 0f));

        GameSession playing = playingSession();
        manager.update(0.1f, playing);
        FakeMusic battle = musicFor(backend, MusicCue.BATTLE);
        assertTrue("muted battle must stay silent",
                battle.volumes.stream().allMatch(volume -> volume == 0f));
        manager.emit(GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 1));
        assertEquals("muted SFX must not play", 0, backend.soundPlays());

        GameSession restarted = menuSession();
        restarted.start();
        manager.update(0.1f, restarted);
        assertTrue("muted new run must stay silent",
                backend.music.values().stream()
                        .flatMap(music -> music.volumes.stream())
                        .allMatch(volume -> volume == 0f));
    }

    @Test
    public void musicOffOnInPauseKeepsBattlePhaseCue() {
        FakeBackend backend = new FakeBackend();
        AudioSettings settings = new AudioSettings();
        AudioManager manager = new AudioManager(backend, AudioCatalog.bundled(), settings,
                new Random(21));
        GameSession session = playingSession();
        manager.update(0.1f, session);
        assertEquals(MusicCue.BATTLE, manager.getCurrentMusicCue());

        session.pause();
        manager.update(0.1f, session);
        settings.setMusicVolume(0f);
        manager.update(0.1f, session);
        settings.setMusicVolume(0.5f);
        manager.update(0.1f, session);

        assertEquals("battle phase must survive music off/on in pause",
                MusicCue.BATTLE, manager.getCurrentMusicCue());
    }

    @Test
    public void musicOffOnInPauseKeepsPreparationPhaseCue() {
        FakeBackend backend = new FakeBackend();
        AudioSettings settings = new AudioSettings();
        AudioManager manager = new AudioManager(backend, AudioCatalog.bundled(), settings,
                new Random(22));
        GameSession session = preparingSession();
        manager.update(0.1f, session);
        assertEquals(MusicCue.PREPARATION, manager.getCurrentMusicCue());

        session.pause();
        manager.update(0.1f, session);
        settings.setMusicVolume(0f);
        manager.update(0.1f, session);
        settings.setMusicVolume(0.5f);
        manager.update(0.1f, session);

        assertEquals("preparation phase must survive music off/on in pause",
                MusicCue.PREPARATION, manager.getCurrentMusicCue());
    }

    @Test
    public void mutedRunStartedInPauseRestoresItsPhaseAfterUnmute() {
        FakeBackend backend = new FakeBackend();
        AudioSettings settings = new AudioSettings();
        settings.setMusicVolume(0f);
        AudioManager manager = new AudioManager(backend, AudioCatalog.bundled(), settings,
                new Random(23));
        GameSession session = preparingSession();
        manager.update(0.1f, session);
        session.pause();
        manager.update(0.1f, session);
        settings.setMusicVolume(0.5f);
        manager.update(0.1f, session);

        assertEquals(MusicCue.PREPARATION, manager.getCurrentMusicCue());
    }

    @Test
    public void speedDoesNotRestartOrPitchMusic() {
        FakeBackend backend = new FakeBackend();
        AudioManager manager = manager(backend);
        GameSession session = playingSession();
        manager.update(0.016f, session);
        FakeMusic battle = musicFor(backend, MusicCue.BATTLE);
        int plays = battle.playCalls;

        session.cycleSpeed();
        session.cycleSpeed();
        assertEquals(3, session.getSpeed());
        manager.update(0.5f, session);

        assertEquals(plays, battle.playCalls);
        assertEquals(MusicCue.BATTLE, manager.getCurrentMusicCue());
    }
}
