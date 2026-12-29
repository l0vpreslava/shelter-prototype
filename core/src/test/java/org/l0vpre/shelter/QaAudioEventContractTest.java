package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** Independent checks for the frozen GameEvent/GameEventSink contract. */
public class QaAudioEventContractTest {
    private static final class Recorder implements GameEventSink {
        final List<GameEvent> events = new ArrayList<>();

        @Override
        public void emit(GameEvent event) {
            events.add(event);
        }

        long count(GameEvent.Type type) {
            return events.stream().filter(event -> event.type() == type).count();
        }

        List<GameEvent> of(GameEvent.Type type) {
            return events.stream().filter(event -> event.type() == type).toList();
        }
    }

    private static GameSession readySession(Recorder recorder) {
        GameSession session = new GameSession();
        if (recorder != null) {
            session.setEventSink(recorder);
        }
        session.start();
        TestFixtures.confirmExpansion(session);
        return session;
    }

    @Test
    public void factoriesNormalizeSubjectAndKeepCoordinates() {
        GameEvent bare = GameEvent.of(GameEvent.Type.WEAPON_FIRE);
        assertEquals("", bare.subject());
        assertEquals(0, bare.value());
        assertEquals(0f, bare.x(), 0f);
        assertEquals(0f, bare.y(), 0f);

        GameEvent withSubject = GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 2);
        assertEquals("pistol", withSubject.subject());
        assertEquals(2, withSubject.value());
        assertEquals(0f, withSubject.x(), 0f);

        GameEvent positioned = GameEvent.at(GameEvent.Type.EXPLOSION, "grenade", 3, 270.5f, 410.25f);
        assertEquals("grenade", positioned.subject());
        assertEquals(3, positioned.value());
        assertEquals(270.5f, positioned.x(), 0f);
        assertEquals(410.25f, positioned.y(), 0f);
    }

    @Test
    public void nullSubjectIsNormalizedToEmptyString() {
        GameEvent event = GameEvent.of(GameEvent.Type.RUN_END, null, 1);
        assertEquals("", event.subject());
        assertEquals(1, event.value());
    }

    @Test
    public void noneSinkAcceptsEventsWithoutSideEffects() {
        GameEventSink.NONE.emit(GameEvent.of(GameEvent.Type.UI_CLICK));
        GameEventSink.NONE.emit(GameEvent.at(GameEvent.Type.EXPLOSION, "grenade", 1, 1f, 2f));
    }

    @Test
    public void safeSinkCatchesConsumerRuntimeException() {
        GameEventSink safe = GameEventSink.safe(event -> {
            throw new RuntimeException("consumer failure");
        });
        safe.emit(GameEvent.of(GameEvent.Type.WEAPON_FIRE, "pistol", 1));

        GameEventSink fromNull = GameEventSink.safe(null);
        fromNull.emit(GameEvent.of(GameEvent.Type.RUN_START));

        Barricade barricade = new Barricade(100);
        barricade.setEventSink(safe);
        barricade.takeDamage(10);
        assertEquals(90, barricade.getHp());
    }

    @Test
    public void standaloneModelsAreSilentAndDoNotThrow() {
        Barricade barricade = new Barricade(100);
        barricade.takeDamage(10);
        barricade.heal(5);

        Battle battle = new Battle(barricade, CombatLayout.HERO_X, CombatLayout.HERO_Y,
                CombatLayout.STOP_Y);
        battle.addEnemy(new MeleeEnemy(270, 500, 100, 0));
        battle.update(0.1f);
        battle.pulse();

        Inventory inventory = new Inventory();
        ItemInstance pistol = inventory.getBackpack().itemAt(3, 3);
        assertNotNull(pistol);
        assertTrue(inventory.leaveHere(pistol));
        assertTrue(inventory.toBackpack(pistol, 4, 3));

        ExpansionController expansion = new ExpansionController(inventory.getBackpack(), 1);
        assertTrue(expansion.toggle(7, 0));
        expansion.reset();

        RunProgress progress = new RunProgress();
        progress.rewardKill();

        Enemy enemy = new MeleeEnemy(270, 500, 10, 0);
        enemy.takeDamage(5);
        enemy.takeDamage(5);
    }

    @Test
    public void setEventSinkDoesNotReplayPastEvents() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);

        Recorder recorder = new Recorder();
        session.setEventSink(recorder);
        assertTrue("setEventSink must not replay RUN_START/EXPAND events", recorder.events.isEmpty());

        assertTrue(session.refreshFinds());
        assertEquals(1, recorder.count(GameEvent.Type.REFRESH));

        Recorder replacement = new Recorder();
        session.setEventSink(replacement);
        assertTrue(replacement.events.isEmpty());
        assertTrue(session.refreshFinds());
        assertEquals(1, replacement.count(GameEvent.Type.REFRESH));
        assertEquals(1, recorder.count(GameEvent.Type.REFRESH));
    }

    @Test
    public void sessionSinkReachesBattleAndInventory() {
        Recorder recorder = new Recorder();
        GameSession session = readySession(recorder);
        recorder.events.clear();

        assertTrue(session.startWave());
        recorder.events.clear();
        session.getBattle().addEnemy(new MeleeEnemy(270, 500, 5000, 0));
        session.update(0.1f, 864);

        assertTrue("Battle must receive the session sink",
                recorder.count(GameEvent.Type.WEAPON_FIRE) >= 1);
        assertSame(GameEvent.Type.WEAPON_FIRE, recorder.events.get(0).type());
    }

    @Test
    public void sessionSinkReachesRunProgress() {
        Recorder recorder = new Recorder();
        GameSession session = new GameSession(new java.util.Random(1), new java.util.Random(2),
                new java.util.Random(3));
        session.setEventSink(recorder);
        session.start();
        recorder.events.clear();

        for (int i = 0; i < 6; i++) {
            session.getProgress().rewardKill();
        }

        assertEquals(1, recorder.count(GameEvent.Type.LEVEL_UP));
        assertEquals(2, recorder.of(GameEvent.Type.LEVEL_UP).get(0).value());
    }

    @Test
    public void safeSinkLeavesModelStateIntact() {
        Recorder recorder = new Recorder();
        GameSession session = readySession(recorder);
        session.setEventSink(GameEventSink.safe(event -> {
            throw new RuntimeException("consumer failure");
        }));

        assertTrue(session.startWave());
        session.getBattle().addEnemy(new MeleeEnemy(270, 500, 5000, 0));
        session.update(0.1f, 864);

        assertEquals(GameSession.State.PLAYING, session.getState());
        assertFalse(session.getBattle().getEnemies().isEmpty());
    }
}
