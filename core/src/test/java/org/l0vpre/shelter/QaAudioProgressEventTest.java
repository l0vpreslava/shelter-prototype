package org.l0vpre.shelter;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Inventory, shop, trait, expansion, wave and run event semantics. */
public class QaAudioProgressEventTest {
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

        void clear() {
            events.clear();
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

    private static GameSession readySession(Recorder recorder) {
        GameSession session = new GameSession(new java.util.Random(1), new java.util.Random(2),
                new java.util.Random(3));
        if (recorder != null) {
            session.setEventSink(recorder);
        }
        session.start();
        TestFixtures.confirmExpansion(session);
        return session;
    }

    private static void killWave(GameSession session) {
        session.update(2.5f, 864);
        for (Enemy enemy : new ArrayList<>(session.getBattle().getEnemies())) {
            enemy.takeDamage(enemy.getHp() + 1);
        }
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    @Test
    public void inventoryPlaceIsSilentUntilStateChanges() {
        Inventory inventory = openInventory();
        Recorder recorder = new Recorder();
        inventory.setEventSink(recorder);
        ItemInstance pistol = inventory.getBackpack().itemAt(3, 3);
        assertNotNull(pistol);

        assertTrue(inventory.leaveHere(pistol));
        assertEquals(1, recorder.count(GameEvent.Type.ITEM_PLACE));

        assertTrue(inventory.toBackpack(pistol, 4, 3));
        assertEquals(2, recorder.count(GameEvent.Type.ITEM_PLACE));

        assertTrue(inventory.toBackpack(pistol, 4, 3));
        assertEquals("a no-op move must stay silent", 2,
                recorder.count(GameEvent.Type.ITEM_PLACE));

        assertFalse(inventory.toBackpack(pistol, -1, -1));
        assertEquals(2, recorder.count(GameEvent.Type.ITEM_PLACE));
    }

    @Test
    public void mergeChainCarriesFinalQuality() {
        Inventory inventory = openInventory();
        Recorder recorder = new Recorder();
        inventory.setEventSink(recorder);
        ItemInstance target = inventory.getBackpack().itemAt(3, 3);

        for (int quality = 1; quality <= 3; quality++) {
            ItemInstance source = new ItemInstance(Weapons.pistol(), quality);
            assertTrue(inventory.addFind(source));
            assertTrue(inventory.merge(source, target));
            target = inventory.getBackpack().itemAt(3, 3);
        }

        List<GameEvent> merges = recorder.of(GameEvent.Type.ITEM_MERGE);
        assertEquals(3, merges.size());
        assertEquals(2, merges.get(0).value());
        assertEquals(3, merges.get(1).value());
        assertEquals(4, merges.get(2).value());
        assertEquals(0, recorder.count(GameEvent.Type.ITEM_PLACE));
    }

    @Test
    public void mergingTwoFindsIsOnlyOneMerge() {
        Inventory inventory = openInventory();
        ItemInstance first = new ItemInstance(Weapons.pistol(), 1);
        ItemInstance second = new ItemInstance(Weapons.pistol(), 1);
        assertTrue(inventory.addFind(first));
        assertTrue(inventory.addFind(second));
        Recorder recorder = new Recorder();
        inventory.setEventSink(recorder);

        assertTrue(inventory.merge(first, second));

        assertEquals(1, recorder.count(GameEvent.Type.ITEM_MERGE));
        assertEquals(0, recorder.count(GameEvent.Type.ITEM_PLACE));
    }

    @Test
    public void takeFindMergeDoesNotDuplicatePlace() {
        Inventory inventory = openInventory();
        ItemInstance target = inventory.getBackpack().itemAt(3, 3);
        ItemInstance source = new ItemInstance(Weapons.pistol(), 1);
        assertTrue(inventory.addFind(source));
        Recorder recorder = new Recorder();
        inventory.setEventSink(recorder);

        assertTrue(inventory.takeFind(source));

        assertEquals(1, recorder.count(GameEvent.Type.ITEM_MERGE));
        assertEquals(0, recorder.count(GameEvent.Type.ITEM_PLACE));
        assertEquals(2, inventory.getBackpack().itemAt(3, 3).getQuality());
        assertNotNull(target);
    }

    @Test
    public void autoPlaceIsOnePlaceEvent() {
        Inventory inventory = openInventory();
        ItemDefinition single = new ItemDefinition("Single",
                java.util.Collections.singletonList(new Cell(0, 0)));
        ItemInstance item = new ItemInstance(single, 1);
        assertTrue(inventory.addFind(item));
        Recorder recorder = new Recorder();
        inventory.setEventSink(recorder);

        assertTrue(inventory.takeFind(item));

        assertEquals(1, recorder.count(GameEvent.Type.ITEM_PLACE));
        assertEquals(0, recorder.count(GameEvent.Type.ITEM_MERGE));
    }

    @Test
    public void displacingSeveralItemsIsOnePlaceEvent() {
        Inventory inventory = openInventory();
        ItemDefinition single = new ItemDefinition("Single",
                java.util.Collections.singletonList(new Cell(0, 0)));
        ItemInstance firstTarget = new ItemInstance(single, 1);
        ItemInstance secondTarget = new ItemInstance(single, 1);
        assertTrue(inventory.getBackpack().place(firstTarget, 4, 3));
        assertTrue(inventory.getBackpack().place(secondTarget, 4, 4));
        ItemInstance incoming = new ItemInstance(Weapons.pistol(), 1);
        assertTrue(inventory.addFind(incoming));
        Recorder recorder = new Recorder();
        inventory.setEventSink(recorder);

        assertTrue(inventory.drop(incoming, 4, 3));

        assertEquals(1, recorder.count(GameEvent.Type.ITEM_PLACE));
        assertEquals(0, recorder.count(GameEvent.Type.ITEM_MERGE));
    }

    @Test
    public void freeAndPaidRefreshCarrySpentGold() {
        Recorder recorder = new Recorder();
        GameSession session = readySession(recorder);
        recorder.clear();

        for (int i = 0; i < 3; i++) {
            assertTrue(session.refreshFinds());
        }
        assertEquals(3, recorder.count(GameEvent.Type.REFRESH));
        for (int i = 0; i < 3; i++) {
            assertEquals(0, recorder.of(GameEvent.Type.REFRESH).get(i).value());
        }

        assertFalse(session.refreshFinds());
        assertEquals("failed free refresh is not a success event", 3,
                recorder.count(GameEvent.Type.REFRESH));
        assertEquals("model does not own ACTION_DENIED", 0,
                recorder.count(GameEvent.Type.ACTION_DENIED));

        for (int i = 0; i < 52; i++) {
            session.getProgress().rewardKill();
        }
        int before = session.getProgress().getGold();
        assertTrue(session.refreshFinds());
        assertEquals(4, recorder.count(GameEvent.Type.REFRESH));
        assertEquals(1000, recorder.of(GameEvent.Type.REFRESH).get(3).value());
        assertTrue(session.getProgress().getGold() < before);
    }

    @Test
    public void refreshWithoutGoldHasNoSuccessEvent() {
        Recorder recorder = new Recorder();
        GameSession session = readySession(recorder);
        recorder.clear();
        for (int i = 0; i < 3; i++) {
            assertTrue(session.refreshFinds());
        }
        assertEquals(0, session.getProgress().getGold());

        assertFalse(session.refreshFinds());

        assertEquals(3, recorder.count(GameEvent.Type.REFRESH));
        assertEquals(0, recorder.count(GameEvent.Type.ACTION_DENIED));
    }

    @Test
    public void levelUpComesFromRunProgressWithNewLevel() {
        Recorder recorder = new Recorder();
        RunProgress progress = new RunProgress();
        progress.setEventSink(recorder);

        for (int i = 0; i < 6; i++) {
            progress.rewardKill();
        }
        assertEquals(2, progress.getLevel());
        assertEquals(1, recorder.count(GameEvent.Type.LEVEL_UP));
        assertEquals(2, recorder.of(GameEvent.Type.LEVEL_UP).get(0).value());

        for (int i = 0; i < 8; i++) {
            progress.rewardKill();
        }
        assertEquals(3, progress.getLevel());
        assertEquals(2, recorder.count(GameEvent.Type.LEVEL_UP));
        assertEquals(3, recorder.of(GameEvent.Type.LEVEL_UP).get(1).value());
    }

    @Test
    public void traitSelectIsNotRepeatedForSameIndex() {
        Recorder recorder = new Recorder();
        GameSession session = readySession(recorder);
        for (int i = 0; i < 6; i++) {
            session.getProgress().rewardKill();
        }
        assertTrue(session.startWave());
        killWave(session);
        session.update(0.1f, 864);
        assertEquals(GameSession.State.CHOOSING_TRAIT, session.getState());
        recorder.clear();

        assertTrue(session.selectTrait(0));
        assertEquals(1, recorder.count(GameEvent.Type.TRAIT_SELECT));
        assertEquals(session.getTraitOffers().get(0).title(),
                recorder.of(GameEvent.Type.TRAIT_SELECT).get(0).subject());

        assertTrue(session.selectTrait(0));
        assertEquals("same selection is mute", 1,
                recorder.count(GameEvent.Type.TRAIT_SELECT));

        assertTrue(session.selectTrait(1));
        assertEquals(2, recorder.count(GameEvent.Type.TRAIT_SELECT));
        assertTrue(session.confirmTrait());
        assertEquals(1, recorder.count(GameEvent.Type.TRAIT_CONFIRM));
    }

    @Test
    public void expansionReportsOnlyRealPreviewChanges() {
        Backpack backpack = new Backpack();
        ExpansionController expansion = new ExpansionController(backpack, 6);
        Recorder recorder = new Recorder();
        expansion.setEventSink(recorder);

        assertTrue(expansion.toggle(7, 0));
        assertEquals(1, recorder.count(GameEvent.Type.EXPAND_ON));
        assertTrue(expansion.toggle(7, 0));
        assertEquals(1, recorder.count(GameEvent.Type.EXPAND_OFF));

        expansion.reset();
        assertEquals("on->off leaves nothing to reset; reset is silent", 0,
                recorder.count(GameEvent.Type.EXPAND_RESET));

        assertTrue(expansion.toggle(7, 0));
        expansion.reset();
        assertEquals("reset with a real preview", 1,
                recorder.count(GameEvent.Type.EXPAND_RESET));
        expansion.reset();
        assertEquals("repeated empty reset stays silent", 1,
                recorder.count(GameEvent.Type.EXPAND_RESET));
        assertEquals(expansion.getRemaining(), 6);

        for (int column = 0; column < 6; column++) {
            assertTrue(expansion.toggle(7, column));
        }
        assertTrue(expansion.confirm());
        assertEquals(1, recorder.count(GameEvent.Type.EXPAND_CONFIRM));
        assertFalse(expansion.toggle(8, 0));
        assertEquals("rejected toggle after confirm is silent", 1,
                recorder.count(GameEvent.Type.EXPAND_CONFIRM));
    }

    @Test
    public void sessionDoesNotDuplicateExpansionConfirm() {
        Recorder recorder = new Recorder();
        GameSession session = new GameSession(new java.util.Random(1), new java.util.Random(2),
                new java.util.Random(3));
        session.setEventSink(recorder);
        session.start();
        recorder.clear();

        TestFixtures.confirmExpansion(session);

        assertEquals(1, recorder.count(GameEvent.Type.EXPAND_CONFIRM));
        assertEquals(12, recorder.count(GameEvent.Type.EXPAND_ON));
    }

    @Test
    public void waveStartAndCompleteAreSingleAndNotRunEnd() {
        Recorder recorder = new Recorder();
        GameSession session = readySession(recorder);
        recorder.clear();

        assertTrue(session.startWave());
        assertEquals(1, recorder.count(GameEvent.Type.WAVE_START));
        killWave(session);
        session.update(0.1f, 864);

        assertEquals(1, recorder.count(GameEvent.Type.WAVE_COMPLETE));
        assertEquals(0, recorder.count(GameEvent.Type.RUN_END));
        assertEquals(GameSession.State.PREPARING, session.getState());
        session.update(10f, 864);
        assertEquals(1, recorder.count(GameEvent.Type.WAVE_COMPLETE));
    }

    @Test
    public void runStartAndDefeatEndAreOnce() {
        Recorder recorder = new Recorder();
        GameSession session = readySession(recorder);
        assertEquals(1, recorder.count(GameEvent.Type.RUN_START));
        assertTrue(session.startWave());

        session.getBarricade().takeDamage(10000);
        session.update(0.1f, 864);

        assertEquals(GameSession.State.GAME_OVER, session.getState());
        assertEquals(1, recorder.count(GameEvent.Type.RUN_END));
        assertEquals(0, recorder.of(GameEvent.Type.RUN_END).get(0).value());
        session.update(10f, 864);
        assertEquals(1, recorder.count(GameEvent.Type.RUN_END));

        session.start();
        assertEquals(2, recorder.count(GameEvent.Type.RUN_START));
        assertEquals("restart must not repeat the old result", 1,
                recorder.count(GameEvent.Type.RUN_END));
    }

    @Test
    public void victoryRunEndCarriesOne() throws Exception {
        // Fixture: reflection only reaches wave 99 quickly; not a normal playthrough.
        Recorder recorder = new Recorder();
        GameSession session = readySession(recorder);
        assertTrue(session.startWave());
        setField(session, "completedWaves", PrototypeBalance.MAX_WAVE - 1);
        setField(session, "currentWave", PrototypeBalance.MAX_WAVE);
        setField(session, "wave", new WaveController(session.getBattle(), 1));
        recorder.clear();

        killWave(session);
        session.update(0.1f, 864);

        assertEquals(GameSession.State.VICTORY, session.getState());
        assertEquals(1, recorder.count(GameEvent.Type.RUN_END));
        assertEquals(1, recorder.of(GameEvent.Type.RUN_END).get(0).value());
        session.update(10f, 864);
        assertEquals(1, recorder.count(GameEvent.Type.RUN_END));
    }

    @Test
    public void modelFalseActionsDoNotCreateDeniedEvents() {
        GameSession session = new GameSession();
        Recorder recorder = new Recorder();
        session.setEventSink(recorder);

        assertFalse(session.refreshFinds());
        assertFalse(session.selectTrait(0));
        assertFalse(session.confirmTrait());
        assertFalse(session.startWave());
        assertEquals(0, recorder.count(GameEvent.Type.ACTION_DENIED));
    }
}
