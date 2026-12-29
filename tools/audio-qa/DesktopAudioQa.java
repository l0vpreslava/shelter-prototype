package org.l0vpre.shelter;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.badlogic.gdx.utils.ScreenUtils;
import org.l0vpre.shelter.audio.AudioSettingsStore;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Real-GL/real-audio smoke harness. It uses the production ShelterPrototype,
 * the real LWJGL/OpenAL backend, real input callbacks for menu/pause/audio/restart,
 * and prepared fixtures. Fixture lines are explicitly labelled: they are not a
 * normal playthrough or a listening test.
 *
 * Run with a private user.home so QA preferences do not overwrite the player's:
 *   mkdir -p /tmp/opencode/audio-qa-home
 *   java -Duser.home=/tmp/opencode/audio-qa-home \
 *     -cp "lwjgl3/build/install/lwjgl3/lib/*:tools/audio-qa/classes" \
 *     org.l0vpre.shelter.DesktopAudioQa
 */
public final class DesktopAudioQa {
    private static final Path RESULT = Path.of("tools/audio-qa/results/desktop-qa.txt");
    private static final List<String> LINES = new ArrayList<>();
    private static final String QA_PREFS_DIR = System.getProperty("shelter.qa.prefs",
            "/tmp/opencode/audio-qa-prefs-" + System.currentTimeMillis());
    // Final top-left band: 140x52 at y=worldHeight-68 (892..944 at 960).
    private static final float AUDIO_BUTTON_Y = 892f;
    private static final float AUDIO_BUTTON_HEIGHT = 52f;
    private static final float AUDIO_BUTTON_WIDTH = 140f;
    private static final float MUSIC_X = 16f + AUDIO_BUTTON_WIDTH / 2f;   // center 86
    private static final float SFX_X = 164f + AUDIO_BUTTON_WIDTH / 2f;    // center 234

    private final ShelterPrototype game = new ShelterPrototype();
    private final List<Step> steps = new ArrayList<>();
    private GameSession session;
    private double elapsed;
    private int nextStep;
    private int status;
    private boolean finished;
    private long baselineBestScore = -1;

    private static final class Step {
        final double at;
        final String name;
        final Runnable action;

        Step(double at, String name, Runnable action) {
            this.at = at;
            this.name = name;
            this.action = action;
        }
    }

    private DesktopAudioQa() {
        steps.add(new Step(0.20, "menu-capture", () -> {
            capture("menu");
            expectCue("MENU", "menu");
        }));
        steps.add(new Step(0.45, "menu-input", this::menuInputs));
        steps.add(new Step(0.65, "expand-select", this::selectInitialExpansion));
        steps.add(new Step(0.85, "expand-capture", () -> {
            capture("expand");
            expectCue("PREPARATION", "expand");
        }));
        steps.add(new Step(0.95, "expand-confirm", this::confirmExpansion));
        steps.add(new Step(1.10, "shop-capture", () -> {
            capture("shop");
            expectCue("PREPARATION", "shop");
        }));
        steps.add(new Step(1.30, "combat-start", this::startCombat));
        steps.add(new Step(1.75, "combat-capture", () -> {
            capture("combat");
            expectCue("BATTLE", "combat");
        }));
        steps.add(new Step(1.95, "pause-input", this::pauseAndCheckAudio));
        steps.add(new Step(2.05, "pause-capture", () -> {
            capture("paused");
            expectCue("BATTLE", "paused");
        }));
        steps.add(new Step(2.15, "resume-input", this::resumeFromPause));
        steps.add(new Step(2.30, "trait-setup", this::openTraitChoice));
        steps.add(new Step(2.95, "trait-capture", () -> {
            capture("trait");
            expectState(GameSession.State.CHOOSING_TRAIT, "trait");
            expectCue("BATTLE", "trait");
        }));
        steps.add(new Step(3.05, "trait-confirm", this::confirmTrait));
        steps.add(new Step(3.25, "result-setup", this::makeResult));
        steps.add(new Step(4.25, "result-capture", () -> {
            capture("result");
            expectState(GameSession.State.GAME_OVER, "result");
            expectCue("DEFEAT", "result");
        }));
        steps.add(new Step(4.40, "restart-input", this::restartFromResult));
        steps.add(new Step(4.65, "restart-capture", () -> {
            capture("Restart");
            expectState(GameSession.State.EXPANDING, "Restart");
            expectCue("PREPARATION", "Restart");
        }));
        steps.add(new Step(4.85, "16weapons-setup", this::setupSixteenWeapons));
        steps.add(new Step(5.95, "16weapons-capture", () -> {
            capture("16weapons3x");
            expectState(GameSession.State.PLAYING, "16weapons3x");
            expect(session.getSpeed() == 3, "16weapons3x speed must be 3");
            expect(session.getBattle().getActiveWeapons().size() == 16,
                    "16weapons3x must have 16 weapons");
            expectCue("BATTLE", "16weapons3x");
        }));
        steps.add(new Step(6.10, "lifecycle-pause", this::lifecyclePause));
        steps.add(new Step(6.35, "lifecycle-capture", () -> capture("lifecycle")));
        steps.add(new Step(6.50, "lifecycle-resume", this::lifecycleResume));
        steps.add(new Step(6.90, "finish", this::finish));
    }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Shelter audio QA");
        config.setWindowedMode(540, 960);
        config.setForegroundFPS(60);
        config.useVsync(false);
        // The harness drives lifecycle explicitly; do not let terminal focus changes
        // pause the fixture run in the middle of it.
        config.setPauseWhenLostFocus(false);
        try {
            Files.createDirectories(Path.of(QA_PREFS_DIR));
        } catch (Exception exception) {
            System.err.println("cannot create QA preferences dir: " + exception);
            System.exit(3);
        }
        // Mandatory isolation: never touch the player's standard preferences/records.
        config.setPreferencesConfig(QA_PREFS_DIR, com.badlogic.gdx.Files.FileType.Absolute);
        // Audio is deliberately enabled: this is the real backend/device check.

        DesktopAudioQa qa = new DesktopAudioQa();
        new Lwjgl3Application(new com.badlogic.gdx.ApplicationAdapter() {
            @Override
            public void create() {
                qa.game.create();
                qa.onCreated();
            }

            @Override
            public void render() {
                qa.game.render();
                qa.onFrame();
            }

            @Override
            public void resize(int width, int height) {
                qa.game.resize(width, height);
            }

            @Override
            public void pause() {
                qa.game.pause();
            }

            @Override
            public void resume() {
                qa.game.resume();
            }

            @Override
            public void dispose() {
                qa.game.dispose();
                qa.writeResult();
            }
        }, config);
        System.exit(qa.status);
    }

    private void onCreated() {
        try {
            Field field = ShelterPrototype.class.getDeclaredField("session");
            field.setAccessible(true);
            session = (GameSession) field.get(game);
        } catch (ReflectiveOperationException exception) {
            fail("cannot read ShelterPrototype.session: " + exception);
            return;
        }
        log("SCREEN " + Gdx.graphics.getWidth() + "x" + Gdx.graphics.getHeight()
                + " backbuffer=" + Gdx.graphics.getBackBufferWidth() + "x"
                + Gdx.graphics.getBackBufferHeight());
        log("BACKEND gdxAudio=" + Gdx.audio.getClass().getName());
        log("BACKEND manager=" + audioManagerDescription());
        log("QA_PREFS " + QA_PREFS_DIR);
        baselineBestScore = Gdx.app.getPreferences("shelter-prototype-records")
                .getLong("bestScore", 0L);
        log("QA_BASELINE bestScore=" + baselineBestScore);
        log("PREFERENCES " + Gdx.app.getPreferences(AudioSettingsStore.PREFERENCES_NAME).get());
        if (Gdx.audio == null || Gdx.audio.getClass().getName().contains("Mock")) {
            fail("real GL run got a mock/absent audio backend");
            return;
        }
        if (!audioAvailable()) {
            fail("production AudioManager reports unavailable");
            return;
        }
        if (!verifyRealDevice()) {
            return;
        }
        log("FIXTURE menu state=" + session.getState());
    }

    private boolean verifyRealDevice() {
        try {
            Field noDevice = Gdx.audio.getClass().getDeclaredField("noDevice");
            noDevice.setAccessible(true);
            if (Boolean.TRUE.equals(noDevice.get(Gdx.audio))) {
                fail("OpenAL reports noDevice=true");
                return false;
            }
            log("DEVICE noDevice=false");
        } catch (NoSuchFieldException ignored) {
            log("DEVICE noDevice field not exposed; probing with a real Sound");
        } catch (ReflectiveOperationException exception) {
            fail("cannot read OpenAL noDevice: " + exception);
            return false;
        }
        Sound probe = null;
        try {
            probe = Gdx.audio.newSound(Gdx.files.internal("audio/sfx/ui-click.wav"));
            long id = probe.play(0.001f, 1f, 0f);
            if (id < 0) {
                fail("real device probe returned negative voice id");
                return false;
            }
            probe.stop(id);
            log("DEVICE probeVoiceId=" + id);
            return true;
        } catch (RuntimeException exception) {
            fail("real device probe failed: " + exception);
            return false;
        } finally {
            if (probe != null) {
                probe.dispose();
            }
        }
    }

    private void onFrame() {
        if (status != 0 || finished) {
            return;
        }
        elapsed += Math.max(0.0, Gdx.graphics.getDeltaTime());
        try {
            while (nextStep < steps.size() && elapsed >= steps.get(nextStep).at) {
                Step step = steps.get(nextStep++);
                log("STEP " + step.name + " at=" + String.format("%.2f", elapsed));
                step.action.run();
                if (status != 0) {
                    return;
                }
            }
        } catch (RuntimeException exception) {
            fail("frame failure in " + (nextStep > 0 ? steps.get(nextStep - 1).name : "?")
                    + ": " + exception);
        }
    }

    private void menuInputs() {
        expectState(GameSession.State.MENU, "menu");
        expect(164f + AUDIO_BUTTON_WIDTH <= 310f,
                "audio controls overlap the paused speed area");
        expect(AUDIO_BUTTON_Y + AUDIO_BUTTON_HEIGHT <= 960f,
                "audio controls leave the top band");
        float musicBefore = audioSetting("getMusicVolume");
        float sfxBefore = audioSetting("getSfxVolume");
        cycleChannelOffAndBack(MUSIC_X, true);
        cycleChannelOffAndBack(SFX_X, false);
        float musicAfter = audioSetting("getMusicVolume");
        float sfxAfter = audioSetting("getSfxVolume");
        // A full off/back cycle may legitimately return to the starting step
        // when the persisted value was already 0.25; persistence is the real check.
        checkPersisted("musicVolume", musicAfter);
        checkPersisted("sfxVolume", sfxAfter);
        log("INPUT music " + musicBefore + "->" + musicAfter
                + " sfx " + sfxBefore + "->" + sfxAfter);
        touch(270, 512);
        expectState(GameSession.State.EXPANDING, "Play input");
    }

    private void cycleChannelOffAndBack(float worldX, boolean music) {
        for (int i = 0; i < 6; i++) {
            if (audioSetting(music ? "getMusicVolume" : "getSfxVolume") <= 0.001f) {
                break;
            }
            touch(worldX, AUDIO_BUTTON_Y + AUDIO_BUTTON_HEIGHT / 2f);
        }
        expect(audioSetting(music ? "getMusicVolume" : "getSfxVolume") <= 0.001f,
                (music ? "Music" : "SFX") + " did not reach off");
        touch(worldX, AUDIO_BUTTON_Y + AUDIO_BUTTON_HEIGHT / 2f);
        expect(audioSetting(music ? "getMusicVolume" : "getSfxVolume") > 0.001f,
                (music ? "Music" : "SFX") + " did not come back from off");
    }

    private void selectInitialExpansion() {
        expectState(GameSession.State.EXPANDING, "expand");
        ExpansionController expansion = session.getExpansion();
        int selected = 0;
        for (int row = 0; row < Backpack.SIZE && selected < 12; row++) {
            for (int column = 0; column < Backpack.SIZE && selected < 12; column++) {
                if (expansion.toggle(row, column)) {
                    selected++;
                }
            }
        }
        expect(selected == 12, "expand selected " + selected + " instead of 12");
    }

    private void confirmExpansion() {
        expect(session.confirmExpansion(), "confirmExpansion failed");
        expectState(GameSession.State.PREPARING, "expand-confirm");
    }

    private void startCombat() {
        expect(session.startWave(), "startWave failed");
        session.update(2.5f, 864);
        expectState(GameSession.State.PLAYING, "combat");
        expect(!session.getBattle().getEnemies().isEmpty(), "combat has no enemies");
        checkVoices("combat");
    }

    private void pauseAndCheckAudio() {
        expectState(GameSession.State.PLAYING, "pause");
        key(Input.Keys.ESCAPE);
        expectState(GameSession.State.PAUSED, "pause ESC");
        String cue = audioCue();
        cyclePausedChannelOffAndBack(MUSIC_X, true);
        cyclePausedChannelOffAndBack(SFX_X, false);
        log("FIXTURE paused audioCue=" + cue + " voices=" + activeVoices());
        checkVoices("paused");
    }

    private void cyclePausedChannelOffAndBack(float worldX, boolean music) {
        String getter = music ? "getMusicVolume" : "getSfxVolume";
        for (int i = 0; i < 6; i++) {
            if (audioSetting(getter) <= 0.001f) {
                break;
            }
            touch(worldX, AUDIO_BUTTON_Y + AUDIO_BUTTON_HEIGHT / 2f);
        }
        expect(audioSetting(getter) <= 0.001f, "paused channel did not reach off");
        touch(worldX, AUDIO_BUTTON_Y + AUDIO_BUTTON_HEIGHT / 2f);
        expect(audioSetting(getter) > 0.001f, "paused channel did not come back");
    }

    private void resumeFromPause() {
        key(Input.Keys.ESCAPE);
        expectState(GameSession.State.PLAYING, "resume ESC");
    }

    private void openTraitChoice() {
        expectState(GameSession.State.PLAYING, "trait");
        for (int i = 0; i < 6; i++) {
            session.getProgress().rewardKill();
        }
        session.update(2.5f, 864);
        for (Enemy enemy : new ArrayList<>(session.getBattle().getEnemies())) {
            enemy.takeDamage(enemy.getHp() + 1);
        }
        session.update(0.1f, 864);
        expectState(GameSession.State.CHOOSING_TRAIT, "trait");
        expect(!session.getTraitOffers().isEmpty(), "trait offers are empty");
    }

    private void confirmTrait() {
        expectState(GameSession.State.CHOOSING_TRAIT, "trait-confirm");
        expect(session.selectTrait(0), "selectTrait failed");
        expect(session.confirmTrait(), "confirmTrait failed");
        // A level-up may be offered mid-wave; after confirm the run is either
        // back in PLAYING or, if the wave was already complete, in PREPARING.
        expect(session.getState() == GameSession.State.PLAYING
                        || session.getState() == GameSession.State.PREPARING,
                "trait-confirm unexpected state " + session.getState());
    }

    private void makeResult() {
        if (session.getState() == GameSession.State.PREPARING) {
            expect(session.startWave(), "result startWave failed");
        }
        expect(session.getState() == GameSession.State.PLAYING, "result needs a live wave");
        session.getBarricade().takeDamage(10000);
        session.update(0.1f, 864);
        expectState(GameSession.State.GAME_OVER, "result");
        expect(session.getResult() != null, "result is null after defeat");
    }

    private void restartFromResult() {
        expectState(GameSession.State.GAME_OVER, "Restart");
        touch(388, 280);
        expectState(GameSession.State.EXPANDING, "Restart input");
    }

    private void setupSixteenWeapons() {
        expectState(GameSession.State.EXPANDING, "16weapons3x");
        ExpansionController expansion = session.getExpansion();
        int selected = 0;
        for (int row = 0; row < Backpack.SIZE && selected < 12; row++) {
            for (int column = 0; column < Backpack.SIZE && selected < 12; column++) {
                if (expansion.toggle(row, column)) {
                    selected++;
                }
            }
        }
        expect(selected == 12, "16weapons expansion selected " + selected);
        expect(session.confirmExpansion(), "16weapons expansion confirm failed");
        Backpack backpack = session.getBackpack();
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                backpack.openCell(row, column);
            }
        }
        ItemInstance starting = backpack.itemAt(3, 3);
        if (starting != null) {
            backpack.remove(starting);
        }
        int placed = 0;
        for (int i = 0; i < Inventory.MAX_WEAPONS; i++) {
            ItemInstance pistol = new ItemInstance(Weapons.pistol(), 1);
            boolean done = false;
            for (int row = 0; row < Backpack.SIZE && !done; row++) {
                for (int column = 0; column < Backpack.SIZE && !done; column++) {
                    if (backpack.canPlace(pistol, row, column)) {
                        done = backpack.place(pistol, row, column);
                    }
                }
            }
            if (done) {
                placed++;
            }
        }
        expect(placed == Inventory.MAX_WEAPONS,
                "16weapons placed " + placed + " instead of " + Inventory.MAX_WEAPONS);
        expect(session.startWave(), "16weapons startWave failed");
        session.getBattle().addEnemy(new MeleeEnemy(270, 100, 1_000_000, 0));
        session.cycleSpeed();
        session.cycleSpeed();
        session.update(3f, 864);
        checkVoices("16weapons3x");
    }

    private void lifecyclePause() {
        game.pause();
        log("FIXTURE lifecycle phase=paused cue=" + audioCue());
    }

    private void lifecycleResume() {
        game.resume();
        log("FIXTURE lifecycle phase=resumed cue=" + audioCue());
    }

    private void finish() {
        finished = true;
        checkVoices("finish");
        expect(audioAvailable(), "AudioManager became unavailable at finish");
        long finalBestScore = Gdx.app.getPreferences("shelter-prototype-records")
                .getLong("bestScore", 0L);
        log("QA_FINAL bestScore=" + finalBestScore + " baseline=" + baselineBestScore
                + " prefs=" + QA_PREFS_DIR);
        expect(finalBestScore >= baselineBestScore,
                "record write went below the isolated QA baseline");
        log("RESULT audioAvailable=" + audioAvailable()
                + " backend=" + Gdx.audio.getClass().getSimpleName()
                + " cue=" + audioCue()
                + " elapsed=" + String.format("%.2f", elapsed));
        Gdx.app.exit();
    }

    private void capture(String name) {
        screenshot(name);
        record(name);
    }

    private void record(String name) {
        Barricade barricade = session.getBarricade();
        RunProgress progress = session.getProgress();
        int hp = barricade == null ? -1 : barricade.getHp();
        int gold = progress == null ? -1 : progress.getGold();
        log("RECORD fixture=" + name + " state=" + session.getState()
                + " wave=" + session.getCurrentWave()
                + " hp=" + hp
                + " gold=" + gold
                + " cue=" + audioCue()
                + " voices=" + activeVoices());
    }

    private void expectState(GameSession.State expected, String fixture) {
        expect(session.getState() == expected,
                fixture + " expected state " + expected + " but was " + session.getState());
    }

    private void expectCue(String expected, String fixture) {
        String actual = audioCue();
        expect(expected.equals(actual),
                fixture + " expected cue " + expected + " but was " + actual);
    }

    private void checkVoices(String fixture) {
        int voices = activeVoices();
        expect(voices >= 0 && voices <= 12,
                fixture + " voice count outside 0..12: " + voices);
    }

    private void checkPersisted(String key, float expected) {
        Preferences preferences = Gdx.app.getPreferences(AudioSettingsStore.PREFERENCES_NAME);
        float actual = preferences.getFloat(key, -999f);
        expect(Math.abs(actual - expected) < 0.001f,
                "persisted " + key + " expected " + expected + " but was " + actual);
    }

    private float audioSetting(String getter) {
        try {
            Field field = ShelterPrototype.class.getDeclaredField("audioSettings");
            field.setAccessible(true);
            Object settings = field.get(game);
            Method method = settings.getClass().getMethod(getter);
            return ((Number) method.invoke(settings)).floatValue();
        } catch (ReflectiveOperationException exception) {
            fail("cannot read audio setting " + getter + ": " + exception);
            return -1f;
        }
    }

    private void touch(float worldX, float worldY) {
        InputProcessor processor = Gdx.input.getInputProcessor();
        Vector2 point = new Vector2(worldX, worldY);
        try {
            Field field = ShelterPrototype.class.getDeclaredField("viewport");
            field.setAccessible(true);
            Viewport viewport = (Viewport) field.get(game);
            viewport.project(point);
        } catch (ReflectiveOperationException exception) {
            fail("cannot project viewport point: " + exception);
            return;
        }
        // Camera.project returns screen coordinates with y-up; libGDX input uses y-down.
        int screenX = Math.round(point.x);
        int screenY = Gdx.graphics.getHeight() - Math.round(point.y);
        log("TOUCH world=" + worldX + "," + worldY + " screen=" + screenX + "," + screenY);
        processor.touchDown(screenX, screenY, 0, 0);
        processor.touchUp(screenX, screenY, 0, 0);
    }

    private void key(int keycode) {
        InputProcessor processor = Gdx.input.getInputProcessor();
        processor.keyDown(keycode);
        processor.keyUp(keycode);
    }

    private Object audioManager() {
        try {
            Field field = ShelterPrototype.class.getDeclaredField("audio");
            field.setAccessible(true);
            return field.get(game);
        } catch (ReflectiveOperationException exception) {
            return null;
        }
    }

    private boolean audioAvailable() {
        Object manager = audioManager();
        if (manager == null) {
            return false;
        }
        try {
            Method method = manager.getClass().getMethod("isAvailable");
            return Boolean.TRUE.equals(method.invoke(manager));
        } catch (ReflectiveOperationException exception) {
            return false;
        }
    }

    private String audioCue() {
        Object manager = audioManager();
        if (manager == null) {
            return "none";
        }
        try {
            Method method = manager.getClass().getMethod("getCurrentMusicCue");
            return String.valueOf(method.invoke(manager));
        } catch (ReflectiveOperationException exception) {
            return "unknown";
        }
    }

    private String audioManagerDescription() {
        Object manager = audioManager();
        return manager == null ? "none" : manager.getClass().getName();
    }

    private int activeVoices() {
        Object manager = audioManager();
        if (manager == null) {
            return -1;
        }
        try {
            Method method = manager.getClass().getMethod("getActiveVoiceCount");
            return ((Number) method.invoke(manager)).intValue();
        } catch (ReflectiveOperationException exception) {
            return -1;
        }
    }

    private void screenshot(String name) {
        try {
            Pixmap raw = ScreenUtils.getFrameBufferPixmap(0, 0,
                    Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
            // GL framebuffer is bottom-up; PNG screenshots must be top-down.
            int width = raw.getWidth();
            int height = raw.getHeight();
            int bytesPerPixel = raw.getFormat() == Pixmap.Format.RGBA8888 ? 4 : 3;
            int rowBytes = width * bytesPerPixel;
            Pixmap pixmap = new Pixmap(width, height, raw.getFormat());
            java.nio.ByteBuffer src = raw.getPixels();
            java.nio.ByteBuffer dst = pixmap.getPixels();
            byte[] row = new byte[rowBytes];
            for (int y = 0; y < height; y++) {
                src.position((height - 1 - y) * rowBytes);
                src.get(row);
                dst.position(y * rowBytes);
                dst.put(row);
            }
            Path path = Path.of("tools/audio-qa/results").resolve("desktop-" + name + ".png");
            Files.createDirectories(path.getParent());
            PixmapIO.writePNG(Gdx.files.absolute(path.toAbsolutePath().toString()), pixmap);
            pixmap.dispose();
            raw.dispose();
            log("SCREENSHOT " + path);
        } catch (Exception exception) {
            fail("screenshot " + name + " failed: " + exception);
        }
    }

    private void expect(boolean condition, String message) {
        if (!condition) {
            fail(message);
        }
    }

    private void fail(String message) {
        log("HARNESS FAILURE: " + message);
        if (status == 0) {
            status = 4;
        }
        Gdx.app.exit();
    }

    private static void log(String line) {
        String stamped = "[" + LocalDateTime.now() + "] " + line;
        System.out.println(stamped);
        LINES.add(stamped);
    }

    private void writeResult() {
        try {
            Files.createDirectories(RESULT.getParent());
            Files.write(RESULT, LINES);
        } catch (Exception exception) {
            System.out.println("HARNESS could not write " + RESULT + ": " + exception);
        }
    }
}
