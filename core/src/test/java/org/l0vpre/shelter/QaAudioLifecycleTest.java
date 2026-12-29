package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.Test;
import org.l0vpre.shelter.audio.AudioBackend;
import org.l0vpre.shelter.audio.AudioCatalog;
import org.l0vpre.shelter.audio.AudioManager;
import org.l0vpre.shelter.audio.AudioSettings;
import org.l0vpre.shelter.audio.MusicHandle;
import org.l0vpre.shelter.audio.SoundHandle;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Pause/restart cleanliness, one-frame bursts, 3x equality and RNG invariance. */
public class QaAudioLifecycleTest {
    private static final class Recorder implements GameEventSink {
        final List<GameEvent> events = new ArrayList<>();

        @Override
        public void emit(GameEvent event) {
            events.add(event);
        }

        long count(GameEvent.Type type) {
            return events.stream().filter(event -> event.type() == type).count();
        }

        void clear() {
            events.clear();
        }
    }

    private static final class CountingRandom extends Random {
        int nextIntCalls;

        CountingRandom(long seed) {
            super(seed);
        }

        @Override
        public int nextInt(int bound) {
            nextIntCalls++;
            return super.nextInt(bound);
        }
    }

    private static final class CountingSound implements SoundHandle {
        int plays;

        @Override
        public long play(float volume, float pitch, float pan) {
            return ++plays;
        }

        @Override
        public void stop(long id) {
        }

        @Override
        public void dispose() {
        }
    }

    private static final class SilentMusic implements MusicHandle {
        @Override
        public void play(boolean looping) {
        }

        @Override
        public void stop() {
        }

        @Override
        public void pause() {
        }

        @Override
        public void resume() {
        }

        @Override
        public void setVolume(float volume) {
        }

        @Override
        public void setLooping(boolean looping) {
        }

        @Override
        public boolean isPlaying() {
            return false;
        }

        @Override
        public void dispose() {
        }
    }

    private static final class CountingBackend implements AudioBackend {
        final Map<String, CountingSound> sounds = new java.util.LinkedHashMap<>();
        final Map<String, SilentMusic> music = new java.util.LinkedHashMap<>();

        @Override
        public SoundHandle loadSound(String path) {
            return sounds.computeIfAbsent(path, ignored -> new CountingSound());
        }

        @Override
        public MusicHandle loadMusic(String path) {
            return music.computeIfAbsent(path, ignored -> new SilentMusic());
        }

        @Override
        public boolean isAvailable() {
            return true;
        }

        @Override
        public void dispose() {
        }

        int totalPlays() {
            return sounds.values().stream().mapToInt(sound -> sound.plays).sum();
        }
    }

    private static final class Scenario {
        final List<String> snapshot;
        final List<String> findsAfterRefresh;
        final List<String> offersBeforeConfirm;
        final int audioRandomCalls;
        final int playedVoices;

        Scenario(List<String> snapshot, List<String> findsAfterRefresh,
                List<String> offersBeforeConfirm, int audioRandomCalls, int playedVoices) {
            this.snapshot = snapshot;
            this.findsAfterRefresh = findsAfterRefresh;
            this.offersBeforeConfirm = offersBeforeConfirm;
            this.audioRandomCalls = audioRandomCalls;
            this.playedVoices = playedVoices;
        }
    }

    private static Inventory openInventory() {
        Inventory inventory = new Inventory();
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                inventory.getBackpack().openCell(row, column);
            }
        }
        return inventory;
    }

    private static GameSession session(Recorder recorder) {
        GameSession session = new GameSession(new Random(1), new Random(2), new Random(3));
        if (recorder != null) {
            session.setEventSink(recorder);
        }
        session.start();
        TestFixtures.confirmExpansion(session);
        return session;
    }

    @Test
    public void pauseProducesNoEventsAndResumeDoesNotReplayOldOnes() {
        Recorder recorder = new Recorder();
        GameSession session = session(recorder);
        assertTrue(session.startWave());
        session.getBattle().addEnemy(new MeleeEnemy(270, 500, 100000, 0));
        session.update(0.1f, 864);
        recorder.clear();

        session.pause();
        assertTrue("pause itself is silent", recorder.events.isEmpty());
        session.update(10f, 864);
        assertTrue("no combat events while paused", recorder.events.isEmpty());

        session.resume();
        assertTrue("resume does not replay the past", recorder.events.isEmpty());
        session.update(0.1f, 864);
    }

    @Test
    public void restartClearsOldCombatSequence() {
        Recorder recorder = new Recorder();
        GameSession session = session(recorder);
        assertTrue(session.startWave());
        session.getBarricade().takeDamage(10000);
        session.update(0.1f, 864);
        assertEquals(GameSession.State.GAME_OVER, session.getState());
        assertTrue(recorder.count(GameEvent.Type.RUN_END) >= 1);

        recorder.clear();
        session.start();

        assertEquals(1, recorder.count(GameEvent.Type.RUN_START));
        assertEquals(0, recorder.count(GameEvent.Type.RUN_END));
        assertEquals(0, recorder.count(GameEvent.Type.WEAPON_FIRE));
        assertEquals(0, recorder.count(GameEvent.Type.ENEMY_DEATH));
    }

    @Test
    public void sixteenWeaponsFireInOneUpdateOnlyOnce() {
        Inventory inventory = openInventory();
        ItemInstance starting = inventory.getBackpack().itemAt(3, 3);
        assertNotNull(starting);
        assertTrue(inventory.getBackpack().remove(starting));
        for (int i = 0; i < Inventory.MAX_WEAPONS; i++) {
            ItemInstance pistol = new ItemInstance(Weapons.pistol(), 1);
            boolean placed = false;
            for (int row = 0; row < Backpack.SIZE && !placed; row++) {
                for (int column = 0; column < Backpack.SIZE && !placed; column++) {
                    if (inventory.getBackpack().canPlace(pistol, row, column)) {
                        placed = inventory.getBackpack().place(pistol, row, column);
                    }
                }
            }
            assertTrue("fixture must place weapon " + i, placed);
        }

        Battle battle = new Battle(new Barricade(1000), CombatLayout.HERO_X,
                CombatLayout.HERO_Y, CombatLayout.STOP_Y, null, TestFixtures.noCrit());
        battle.setSpawnY(864);
        battle.setWeapons(inventory.getBackpack());
        assertEquals(16, battle.getActiveWeapons().size());
        battle.addEnemy(new MeleeEnemy(270, 500, 1_000_000, 0));
        Recorder recorder = new Recorder();
        battle.setEventSink(recorder);

        battle.update(0.01f);

        assertEquals("all weapons in the same frame are separate events", 16,
                recorder.count(GameEvent.Type.WEAPON_FIRE));
        battle.update(0.01f);
        assertEquals(16, recorder.count(GameEvent.Type.WEAPON_FIRE));
    }

    private static Recorder runSpeed(int speed, int frames) {
        Recorder recorder = new Recorder();
        GameSession session = new GameSession(new Random(4), new Random(5), new Random(6));
        session.setEventSink(recorder);
        session.start();
        TestFixtures.confirmExpansion(session);
        for (int i = 1; i < speed; i++) {
            session.cycleSpeed();
        }
        assertTrue(session.startWave());
        session.getBattle().addEnemy(new MeleeEnemy(270, 100, 1_000_000, 0));
        for (int i = 0; i < frames; i++) {
            session.update(1f / 60f, 864);
        }
        return recorder;
    }

    @Test
    public void threeTimesSpeedProducesTheSameEventCountsAsOneTime() {
        Recorder one = runSpeed(1, 360);
        Recorder two = runSpeed(2, 180);
        Recorder three = runSpeed(3, 120);

        for (GameEvent.Type type : new GameEvent.Type[]{GameEvent.Type.WEAPON_FIRE,
                GameEvent.Type.ENEMY_HIT, GameEvent.Type.ENEMY_DEATH,
                GameEvent.Type.BARRICADE_HIT, GameEvent.Type.WAVE_START}) {
            assertEquals("event count differs at 2x: " + type, one.count(type), two.count(type));
            assertEquals("event count differs at 3x: " + type, one.count(type), three.count(type));
        }
    }

    private static List<String> runForSnapshot(boolean recording, boolean failingSink) {
        Recorder recorder = recording ? new Recorder() : null;
        GameSession session = new GameSession(new Random(7), new Random(8), new Random(9));
        if (failingSink) {
            session.setEventSink(GameEventSink.safe(event -> {
                throw new RuntimeException("consumer failure");
            }));
        } else if (recorder != null) {
            session.setEventSink(recorder);
        } else {
            session.setEventSink(GameEventSink.NONE);
        }
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue("consume supply RNG before the fight", session.refreshFinds());
        assertTrue(session.startWave());
        session.update(2.5f, 864);
        session.getBattle().addEnemy(new MeleeEnemy(270, 100, 1_000_000, 0));
        assertTrue(session.useAbility());
        for (int i = 0; i < 12; i++) {
            session.getProgress().rewardKill();
        }
        for (int i = 0; i < 900; i++) {
            session.update(1f / 60f, 864);
            if (session.getState() == GameSession.State.CHOOSING_TRAIT) {
                session.selectTrait(0);
                session.confirmTrait();
            }
            if (session.getState() == GameSession.State.EXPANDING) {
                break;
            }
        }
        return snapshot(session);
    }

    private static List<String> snapshot(GameSession session) {
        List<String> values = new ArrayList<>();
        values.add("state=" + session.getState());
        values.add("wave=" + session.getCurrentWave());
        values.add("completed=" + session.getCompletedWaves());
        values.add("speed=" + session.getSpeed());
        values.add("hp=" + session.getBarricade().getHp());
        values.add("maxHp=" + session.getBarricade().getMaxHp());
        values.add("kills=" + session.getBattle().getKills());
        values.add("gold=" + session.getProgress().getGold());
        values.add("earned=" + session.getProgress().getGoldEarned());
        values.add("spent=" + session.getProgress().getGoldSpent());
        values.add("xp=" + session.getProgress().getXp());
        values.add("level=" + session.getProgress().getLevel());
        values.add("weapons=" + session.getBattle().getActiveWeapons().size());
        values.add("shotSequence=" + session.getBattle().getShotSequence());
        for (Enemy enemy : session.getBattle().getEnemies()) {
            values.add("enemy=" + enemy.getSpriteName() + ":" + enemy.getX() + ":"
                    + enemy.getY() + ":" + enemy.getHp());
        }
        for (ItemInstance weapon : session.getBattle().getActiveWeapons()) {
            values.add("cooldown=" + weapon.getDefinition().getId() + ":"
                    + session.getBattle().getCooldown(weapon));
        }
        if (session.getResult() != null) {
            values.add("result=" + session.getResult());
        }
        for (TraitOffer offer : session.getTraitOffers()) {
            values.add("offer=" + offer);
        }
        for (ObtainedTrait obtained : session.getProgress().getObtainedTraits()) {
            values.add("obtained=" + obtained);
        }
        for (ItemInstance item : session.getInventory().getFinds()) {
            values.add("find=" + item.getDefinition().getId() + ":" + item.getQuality());
        }
        return values;
    }

    private static List<String> runForTraitSnapshot(boolean recording) {
        GameSession session = new GameSession(new Random(17), new Random(18), new Random(19));
        if (recording) {
            session.setEventSink(new Recorder());
        } else {
            session.setEventSink(GameEventSink.NONE);
        }
        session.start();
        TestFixtures.confirmExpansion(session);
        for (int i = 0; i < 6; i++) {
            session.getProgress().rewardKill();
        }
        assertTrue(session.startWave());
        session.update(2.5f, 864);
        for (Enemy enemy : new ArrayList<>(session.getBattle().getEnemies())) {
            enemy.takeDamage(enemy.getHp() + 1);
        }
        session.update(0.1f, 864);
        assertEquals(GameSession.State.CHOOSING_TRAIT, session.getState());
        return snapshot(session);
    }

    private static Scenario runWithRealAudioManager(boolean audio, CountingRandom audioRandom) {
        CountingBackend backend = audio ? new CountingBackend() : null;
        AudioManager manager = audio
                ? new AudioManager(backend, AudioCatalog.bundled(), new AudioSettings(), audioRandom)
                : null;
        GameSession session = new GameSession(new Random(31), new Random(32), new Random(33));
        session.setEventSink(manager == null ? GameEventSink.NONE : manager);
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.refreshFinds());
        List<String> finds = new ArrayList<>();
        for (ItemInstance item : session.getInventory().getFinds()) {
            finds.add(item.getDefinition().getId() + ":" + item.getQuality());
        }
        for (int i = 0; i < 6; i++) {
            session.getProgress().rewardKill();
        }
        assertTrue(session.startWave());
        session.getBattle().addEnemy(new MeleeEnemy(270, 100, 1_000_000, 0));
        assertTrue(session.useAbility());
        for (int i = 0; i < 360; i++) {
            session.update(1f / 60f, 864);
            if (manager != null) {
                manager.update(1f / 60f, session);
            }
        }
        for (Enemy enemy : new ArrayList<>(session.getBattle().getEnemies())) {
            enemy.takeDamage(enemy.getHp() + 1);
        }
        session.update(0.1f, 864);
        if (manager != null) {
            manager.update(0.1f, session);
        }
        assertEquals(GameSession.State.CHOOSING_TRAIT, session.getState());
        List<String> offers = new ArrayList<>();
        for (TraitOffer offer : session.getTraitOffers()) {
            offers.add(offer.toString());
        }
        assertTrue(session.selectTrait(0));
        assertTrue(session.confirmTrait());
        if (manager != null) {
            manager.update(0.1f, session);
        }
        return new Scenario(snapshot(session), finds, offers,
                audioRandom == null ? 0 : audioRandom.nextIntCalls,
                backend == null ? 0 : backend.totalPlays());
    }

    @Test
    public void realAudioManagerAndSeparateAudioRandomDoNotChangeModel() {
        Scenario none = runWithRealAudioManager(false, null);
        Scenario first = runWithRealAudioManager(true, new CountingRandom(1001));
        Scenario second = runWithRealAudioManager(true, new CountingRandom(2002));

        assertTrue("audio variant RNG must actually be used", first.audioRandomCalls > 0);
        assertTrue("audio backend must actually play voices", first.playedVoices > 0);
        assertEquals(none.snapshot, first.snapshot);
        assertEquals(none.snapshot, second.snapshot);
        assertEquals(none.findsAfterRefresh, first.findsAfterRefresh);
        assertEquals(none.findsAfterRefresh, second.findsAfterRefresh);
        assertEquals(none.offersBeforeConfirm, first.offersBeforeConfirm);
        assertEquals(none.offersBeforeConfirm, second.offersBeforeConfirm);
    }

    @Test
    public void recordingSinkDoesNotChangeSimulation() {
        assertEquals(runForSnapshot(false, false), runForSnapshot(true, false));
    }

    @Test
    public void traitOffersAreIdenticalWithRecordingSink() {
        assertEquals(runForTraitSnapshot(false), runForTraitSnapshot(true));
    }

    @Test
    public void failingSinkDoesNotChangeSimulation() {
        assertEquals(runForSnapshot(false, false), runForSnapshot(false, true));
    }

    @Test
    public void sinkDoesNotConsumeCriticalOrTraitRandomness() {
        List<String> without = runForSnapshot(false, false);
        List<String> with = runForSnapshot(true, false);
        assertEquals("same seeds must produce same crits/traits with audio enabled", without, with);
        assertFalse(with.isEmpty());
    }
}
