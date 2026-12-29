package org.l0vpre.shelter.audio;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.l0vpre.shelter.Battle;
import org.l0vpre.shelter.BossEnemy;
import org.l0vpre.shelter.Enemy;
import org.l0vpre.shelter.GameEvent;
import org.l0vpre.shelter.GameEventSink;
import org.l0vpre.shelter.GameSession;

/** Small SFX/music layer; the model only knows GameEvent and GameEventSink. */
public final class AudioManager implements GameEventSink {
    public static final int MAX_VOICES = 12;

    private static final float CROSSFADE_SECONDS = 0.6f;
    private static final float DUCK_PAUSED = 0.35f;
    private static final float DUCK_TRAIT = 0.50f;
    private static final float SILENCE = 0.01f;

    private final AudioBackend backend;
    private final AudioCatalog catalog;
    private final AudioSettings settings;
    private final Random audioRandom;

    private final Map<String, SoundHandle> sounds = new LinkedHashMap<>();
    private final Map<MusicCue, MusicHandle> music = new EnumMap<>(MusicCue.class);
    private final Set<String> missingPaths = new HashSet<>();
    private final List<Voice> voices = new ArrayList<>();
    private final Map<String, Float> lastFamilyPlay = new HashMap<>();
    private final MusicPlayer[] players = new MusicPlayer[2];

    private float clock;
    private boolean available;
    private boolean disposed;
    private boolean appPaused;
    private boolean gamePaused;
    private MusicCue targetCue = MusicCue.NONE;
    private MusicCue phaseCue = MusicCue.MENU;
    private boolean resultCuePlayed;
    private boolean resultPending;
    private float resultDelay;

    public AudioManager(AudioBackend backend, AudioCatalog catalog, AudioSettings settings) {
        this(backend, catalog, settings, new Random());
    }

    public AudioManager(AudioBackend backend, AudioCatalog catalog, AudioSettings settings, Random audioRandom) {
        this.backend = backend;
        this.catalog = catalog == null ? AudioCatalog.bundled() : catalog;
        this.settings = settings == null ? new AudioSettings() : settings;
        this.audioRandom = audioRandom == null ? new Random() : audioRandom;
        this.available = backend != null && backend.isAvailable();
        if (available) {
            preload();
        }
    }

    private void preload() {
        for (String path : catalog.allSoundPaths()) {
            try {
                SoundHandle handle = backend.loadSound(path);
                if (handle == null) {
                    missingPaths.add(path);
                } else {
                    sounds.put(path, handle);
                }
            } catch (RuntimeException exception) {
                missingPaths.add(path);
            }
        }
        for (Map.Entry<MusicCue, String> entry : catalog.allMusicPaths().entrySet()) {
            try {
                MusicHandle handle = backend.loadMusic(entry.getValue());
                if (handle != null) {
                    music.put(entry.getKey(), handle);
                }
            } catch (RuntimeException ignored) {
                // A missing track must not stop the game.
            }
        }
    }

    @Override
    public void emit(GameEvent event) {
        if (event == null || disposed) {
            return;
        }
        try {
            handleEvent(event);
        } catch (RuntimeException ignored) {
            // The sink must never break the model.
        }
    }

    private void handleEvent(GameEvent event) {
        if (appPaused) {
            return;
        }
        GameEvent.Type type = event.type();
        if (type == GameEvent.Type.RUN_START) {
            stopAllSounds();
            resultCuePlayed = false;
            resultPending = false;
            resultDelay = 0f;
            gamePaused = false;
            phaseCue = MusicCue.PREPARATION;
            return;
        }
        if (type == GameEvent.Type.RUN_END) {
            // Give the destruction/wave accent a short head start, then start the
            // short non-looping result cue exactly once.
            resultCuePlayed = false;
            resultPending = true;
            resultDelay = event.value() == 0 ? 0.70f : 0.25f;
            return;
        }
        boolean ui = isUi(type);
        if (gamePaused && !ui) {
            return;
        }
        if (!available || !settings.isSfxEnabled()) {
            return;
        }
        if (type == GameEvent.Type.WAVE_COMPLETE && playedRecently("progress-level-up", 0.20f)) {
            return;
        }
        for (String family : catalog.familiesFor(event)) {
            playFamily(family, event);
        }
    }

    private boolean playedRecently(String family, float seconds) {
        Float last = lastFamilyPlay.get(family);
        return last != null && clock - last < seconds;
    }

    private void playFamily(String family, GameEvent event) {
        if (family == null || family.isEmpty()) {
            return;
        }

        List<AudioCatalog.SoundSpec> variants = catalog.variants(family);
        if (variants.isEmpty()) {
            return;
        }

        AudioCatalog.SoundSpec spec = pickAvailable(variants);
        if (spec == null) {
            return;
        }

        Float lastValue = lastFamilyPlay.get(family);
        float last = lastValue == null ? -1000f : lastValue;
        if (clock - last < cooldownFor(spec)) {
            return;
        }

        if (voices.size() >= MAX_VOICES) {
            int victimIndex = lowestPriorityIndex();
            if (victimIndex < 0 || voices.get(victimIndex).priority >= spec.priority()) {
                return;
            }
            stopVoice(voices.remove(victimIndex));
        }

        SoundHandle handle = sounds.get(spec.path());
        if (handle == null) {
            return;
        }

        float volume = clamp(spec.gain() * settings.getSfxVolume());
        long id = handle.play(volume, 1f, panFor(event));
        if (id < 0) {
            return;
        }

        lastFamilyPlay.put(family, clock);
        voices.add(new Voice(handle, id, clock + Math.max(0.05f, spec.durationSeconds()),
                spec.priority(), isUi(event.type())));
    }

    private AudioCatalog.SoundSpec pickAvailable(List<AudioCatalog.SoundSpec> variants) {
        int start = audioRandom.nextInt(variants.size());
        for (int i = 0; i < variants.size(); i++) {
            AudioCatalog.SoundSpec spec = variants.get((start + i) % variants.size());
            if (!missingPaths.contains(spec.path()) && sounds.containsKey(spec.path())) {
                return spec;
            }
        }
        return null;
    }

    private int lowestPriorityIndex() {
        int index = -1;
        int priority = Integer.MAX_VALUE;
        for (int i = 0; i < voices.size(); i++) {
            if (voices.get(i).priority < priority) {
                priority = voices.get(i).priority;
                index = i;
            }
        }
        return index;
    }

    private void stopVoice(Voice voice) {
        try {
            voice.handle.stop(voice.id);
        } catch (RuntimeException ignored) {
            // Audio failure must not affect gameplay.
        }
    }

    private void stopAllSounds() {
        for (Voice voice : voices) {
            stopVoice(voice);
        }
        voices.clear();
        lastFamilyPlay.clear();
    }

    private void stopAllMusic() {
        for (int i = 0; i < players.length; i++) {
            MusicPlayer player = players[i];
            if (player == null) {
                continue;
            }
            if (player.handle != null) {
                try {
                    player.handle.setVolume(0f);
                } catch (RuntimeException ignored) {
                    // Audio failure must not affect gameplay.
                }
            }
            stopPlayer(player);
            players[i] = null;
        }
        targetCue = MusicCue.NONE;
    }

    private void stopCombatSounds() {
        for (int i = voices.size() - 1; i >= 0; i--) {
            Voice voice = voices.get(i);
            if (!voice.ui) {
                stopVoice(voice);
                voices.remove(i);
            }
        }
    }

    /** presentation-only threshold (intense from wave 50); it does not change simulation or balance. */
    private MusicCue battleCue(GameSession session) {
        Battle battle = session.getBattle();
        if (battle != null) {
            for (Enemy enemy : battle.getEnemies()) {
                if (enemy instanceof BossEnemy && enemy.getHp() > 0) {
                    return MusicCue.BOSS;
                }
            }
        }
        if (session.getCurrentWave() >= 50) {
            return MusicCue.BATTLE_INTENSE;
        }
        return MusicCue.BATTLE;
    }

    private MusicCue desiredCue(GameSession session) {
        switch (session.getState()) {
            case MENU:
                return MusicCue.MENU;
            case EXPANDING:
            case PREPARING:
                return MusicCue.PREPARATION;
            case PLAYING:
                return battleCue(session);
            case PAUSED:
                return phaseCue;
            case CHOOSING_TRAIT:
                return battleCue(session);
            case GAME_OVER:
                return MusicCue.DEFEAT;
            case VICTORY:
                return MusicCue.VICTORY;
            default:
                return MusicCue.NONE;
        }
    }

    public void update(float delta, GameSession session) {
        if (disposed || appPaused) {
            return;
        }
        float step = Float.isNaN(delta) || Float.isInfinite(delta) || delta <= 0
                ? 0f : Math.min(delta, 0.1f);
        clock += step;
        if (!settings.isSfxEnabled()) {
            stopAllSounds();
        }
        for (int i = voices.size() - 1; i >= 0; i--) {
            if (clock >= voices.get(i).endTime) {
                stopVoice(voices.remove(i));
            }
        }

        if (!settings.isMusicEnabled()) {
            stopAllMusic();
        }

        if (session == null) {
            gamePaused = false;
            if (!settings.isMusicEnabled()) {
                return;
            }
            try {
                switchMusic(MusicCue.NONE);
                updateMusic(step, null);
            } catch (RuntimeException ignored) {
                // Audio failure must not affect gameplay.
            }
            return;
        }

        boolean pausedNow = session.getState() == GameSession.State.PAUSED;
        if (pausedNow && !gamePaused) {
            stopCombatSounds();
        }
        gamePaused = pausedNow;

        MusicCue cue = desiredCue(session);
        if (!pausedNow) {
            // Keep the phase even while muted: unmuting on pause must not
            // replace the interrupted battle/preparation track with menu music.
            phaseCue = cue;
        }

        if (!settings.isMusicEnabled()) {
            return;
        }

        if (session.getState() != GameSession.State.GAME_OVER
                && session.getState() != GameSession.State.VICTORY) {
            resultCuePlayed = false;
        }

        if (resultPending) {
            if (session.getState() == GameSession.State.GAME_OVER
                    || session.getState() == GameSession.State.VICTORY) {
                resultDelay -= step;
                if (resultDelay > 0f) {
                    cue = MusicCue.NONE;
                } else {
                    resultPending = false;
                }
            } else {
                resultPending = false;
            }
        }
        try {
            switchMusic(cue);
            updateMusic(step, session.getState());
        } catch (RuntimeException ignored) {
            // Audio failure must not affect gameplay.
        }
    }

    private MusicCue resolveAvailableCue(MusicCue cue) {
        if (cue == MusicCue.BOSS || cue == MusicCue.BATTLE_INTENSE) {
            if (!hasMusic(cue)) {
                return hasMusic(MusicCue.BATTLE) ? MusicCue.BATTLE : MusicCue.NONE;
            }
        }
        return cue;
    }

    private boolean hasMusic(MusicCue cue) {
        return cue != null && cue != MusicCue.NONE
                && music.get(cue) != null
                && catalog.musicSpec(cue) != null;
    }

    private void switchMusic(MusicCue cue) {
        if (cue == null) {
            cue = MusicCue.NONE;
        }
        cue = resolveAvailableCue(cue);
        if (cue == targetCue) {
            return;
        }
        targetCue = cue;

        if (cue == MusicCue.NONE) {
            fadeOutAll();
            return;
        }

        AudioCatalog.MusicSpec spec = catalog.musicSpec(cue);
        MusicHandle handle = music.get(cue);
        if (spec == null || handle == null || !available) {
            fadeOutAll();
            return;
        }

        boolean oneShot = !spec.looping();
        if (oneShot && resultCuePlayed) {
            fadeOutAll();
            return;
        }

        MusicPlayer existing = playerFor(cue);
        if (existing != null) {
            existing.fadingOut = false;
            for (MusicPlayer player : players) {
                if (player != null && player != existing) {
                    player.fadingOut = true;
                }
            }
            return;
        }

        MusicPlayer slot = freeSlot();
        if (slot == null) {
            slot = lowestMusicVolumeSlot();
            stopPlayer(slot);
        }

        slot.cue = cue;
        slot.handle = handle;
        slot.gain = spec.gain();
        slot.volume = 0f;
        slot.fadingOut = false;
        handle.setLooping(spec.looping());
        handle.setVolume(0f);
        handle.play(spec.looping());
        if (oneShot) {
            resultCuePlayed = true;
        }

        for (MusicPlayer player : players) {
            if (player != null && player != slot) {
                player.fadingOut = true;
            }
        }
    }

    private MusicPlayer playerFor(MusicCue cue) {
        for (MusicPlayer player : players) {
            if (player != null && player.cue == cue) {
                return player;
            }
        }
        return null;
    }

    private MusicPlayer freeSlot() {
        for (int i = 0; i < players.length; i++) {
            if (players[i] == null) {
                players[i] = new MusicPlayer();
                return players[i];
            }
            if (players[i].fadingOut && players[i].volume <= SILENCE) {
                stopPlayer(players[i]);
                players[i] = new MusicPlayer();
                return players[i];
            }
        }
        return null;
    }

    private MusicPlayer lowestMusicVolumeSlot() {
        MusicPlayer result = players[0];
        for (MusicPlayer player : players) {
            if (player != null && (result == null || player.volume < result.volume)) {
                result = player;
            }
        }
        if (result == null) {
            result = new MusicPlayer();
            players[0] = result;
        }
        return result;
    }

    private void fadeOutAll() {
        for (MusicPlayer player : players) {
            if (player != null) {
                player.fadingOut = true;
            }
        }
    }

    private void updateMusic(float delta, GameSession.State state) {
        float duck = 1f;
        if (appPaused) {
            duck = 0f;
        } else if (state == GameSession.State.PAUSED) {
            duck = DUCK_PAUSED;
        } else if (state == GameSession.State.CHOOSING_TRAIT) {
            duck = DUCK_TRAIT;
        }
        float volume = settings.isMusicEnabled() ? settings.getMusicVolume() : 0f;
        float step = CROSSFADE_SECONDS <= 0 ? 1f : delta / CROSSFADE_SECONDS;

        for (int i = 0; i < players.length; i++) {
            MusicPlayer player = players[i];
            if (player == null || player.handle == null) {
                continue;
            }
            if (appPaused) {
                player.handle.setVolume(0f);
                continue;
            }

            float desired = player.fadingOut ? 0f : player.gain * volume * duck;
            player.volume = approach(player.volume, desired, Math.max(0.0001f, step));
            player.handle.setVolume(clamp(player.volume));

            if (player.fadingOut && player.volume <= SILENCE) {
                stopPlayer(player);
                players[i] = null;
            }
        }
    }

    private static float approach(float value, float target, float step) {
        if (value < target) {
            return Math.min(target, value + step);
        }
        return Math.max(target, value - step);
    }

    private void stopPlayer(MusicPlayer player) {
        if (player == null) {
            return;
        }
        if (player.handle != null) {
            try {
                player.handle.stop();
            } catch (RuntimeException ignored) {
                // Audio failure must not affect gameplay.
            }
        }
        player.handle = null;
        player.cue = MusicCue.NONE;
        player.volume = 0f;
        player.fadingOut = false;
        player.pausedWhilePlaying = false;
    }

    public void playUi(GameEvent.Type type) {
        if (type == null) {
            return;
        }
        switch (type) {
            case UI_CLICK:
            case UI_BACK:
            case UI_SELECT:
            case ITEM_PICKUP:
                emit(new GameEvent(type, "", 0, 0f, 0f));
                break;
            default:
                break;
        }
    }

    public void playDenied(String reason) {
        emit(new GameEvent(GameEvent.Type.ACTION_DENIED, reason == null ? "" : reason, 0, 0f, 0f));
    }

    public void pause() {
        if (disposed || appPaused) {
            return;
        }
        appPaused = true;
        stopAllSounds();
        for (MusicPlayer player : players) {
            if (player == null || player.handle == null) {
                continue;
            }
            boolean playing = false;
            try {
                playing = player.handle.isPlaying();
            } catch (RuntimeException ignored) {
                // Audio failure must not affect gameplay.
            }
            player.pausedWhilePlaying = playing && !player.fadingOut && player.cue == targetCue;
            try {
                player.handle.pause();
            } catch (RuntimeException ignored) {
                // Audio failure must not affect gameplay.
            }
        }
    }

    public void resume() {
        if (disposed || !appPaused) {
            return;
        }
        appPaused = false;
        boolean musicAllowed = settings.isMusicEnabled();
        if (!musicAllowed) {
            stopAllMusic();
            return;
        }
        for (MusicPlayer player : players) {
            if (player == null || player.handle == null) {
                continue;
            }
            boolean wasPlaying = player.pausedWhilePlaying;
            player.pausedWhilePlaying = false;
            if (!wasPlaying || player.fadingOut || player.cue != targetCue) {
                continue;
            }
            try {
                // Avoid a one-frame blip of the old volume before updateMusic applies
                // the current mute/volume limits.
                player.handle.setVolume(0f);
                player.handle.resume();
            } catch (RuntimeException ignored) {
                // Audio failure must not affect gameplay.
            }
        }
    }

    public boolean isAvailable() {
        return !disposed && available;
    }

    public MusicCue getCurrentMusicCue() {
        return disposed ? MusicCue.NONE : targetCue;
    }

    public int getActiveVoiceCount() {
        return disposed ? 0 : voices.size();
    }

    public void dispose() {
        if (disposed) {
            return;
        }
        stopAllSounds();
        for (MusicPlayer player : players) {
            if (player != null) {
                stopPlayer(player);
            }
        }
        for (MusicHandle handle : music.values()) {
            try {
                handle.dispose();
            } catch (RuntimeException ignored) {
                // Audio failure must not affect gameplay.
            }
        }
        music.clear();
        for (SoundHandle handle : sounds.values()) {
            try {
                handle.dispose();
            } catch (RuntimeException ignored) {
                // Audio failure must not affect gameplay.
            }
        }
        sounds.clear();
        missingPaths.clear();
        if (backend != null) {
            try {
                backend.dispose();
            } catch (RuntimeException ignored) {
                // Audio failure must not affect gameplay.
            }
        }
        available = false;
        disposed = true;
        targetCue = MusicCue.NONE;
        resultCuePlayed = false;
    }

    private static boolean isUi(GameEvent.Type type) {
        return type == GameEvent.Type.UI_CLICK
                || type == GameEvent.Type.UI_BACK
                || type == GameEvent.Type.UI_SELECT
                || type == GameEvent.Type.ITEM_PICKUP
                || type == GameEvent.Type.ACTION_DENIED;
    }

    private static float cooldownFor(AudioCatalog.SoundSpec spec) {
        String family = spec.family();
        if (family.equals("progress-level-up")) {
            return 0.25f;
        }
        if (family.equals("wave-complete")) {
            return 0.15f;
        }
        if (family.equals("boss-hurt")) {
            return 0.35f;
        }
        if (family.equals("enemy-hurt")) {
            return 0.30f;
        }
        if (family.startsWith("weapon-")) {
            return 0.025f;
        }
        if (family.startsWith("impact-")) {
            return 0.045f;
        }
        if (family.startsWith("enemy-hurt")) {
            return 0.090f;
        }
        if (family.startsWith("ui-")) {
            return 0.030f;
        }
        if (spec.priority() >= 90) {
            return 0.020f;
        }
        if (spec.priority() >= 70) {
            return 0.040f;
        }
        if (spec.priority() >= 50) {
            return 0.060f;
        }
        return 0.100f;
    }

    private static float panFor(GameEvent event) {
        float x = event.x();
        if (Float.isNaN(x) || Float.isInfinite(x) || (x == 0f && event.y() == 0f)) {
            return 0f;
        }
        return Math.max(-1f, Math.min(1f, x / 270f - 1f));
    }

    private static float clamp(float value) {
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return 0f;
        }
        return Math.max(0f, Math.min(1f, value));
    }

    private static final class Voice {
        final SoundHandle handle;
        final long id;
        final float endTime;
        final int priority;
        final boolean ui;

        Voice(SoundHandle handle, long id, float endTime, int priority, boolean ui) {
            this.handle = handle;
            this.id = id;
            this.endTime = endTime;
            this.priority = priority;
            this.ui = ui;
        }
    }

    private static final class MusicPlayer {
        MusicCue cue = MusicCue.NONE;
        MusicHandle handle;
        float gain;
        float volume;
        boolean fadingOut;
        boolean pausedWhilePlaying;
    }
}
