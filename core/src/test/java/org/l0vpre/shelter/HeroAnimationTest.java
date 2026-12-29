package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class HeroAnimationTest {
    @Test
    public void shootsOncePerEventAndFreezesWithoutSimulatedTime() {
        HeroAnimation animation = new HeroAnimation();
        animation.update(1, 0.1f, true, 300);
        assertEquals("shoot", animation.tag());
        animation.update(1, 0.1f, true, 300);
        assertEquals(100, animation.elapsedMillis(999));
        animation.update(1, 0, true, 300);
        assertEquals(100, animation.elapsedMillis(999));
        animation.update(2, 0.1f, true, 300);
        assertEquals(200, animation.elapsedMillis(999));
        animation.update(3, 0.1f, true, 300);
        assertEquals("shoot", animation.tag());
        assertEquals(0, animation.elapsedMillis(999));
        animation.update(3, 0.3f, true, 300);
        assertEquals("idle", animation.tag());
        assertEquals(999, animation.elapsedMillis(999));
    }

    @Test
    public void missingShootTagNeverStartsAndResetClearsPreviousRun() {
        HeroAnimation animation = new HeroAnimation();
        animation.update(4, 0.1f, false, 100);
        assertEquals("idle", animation.tag());
        animation.reset();
        animation.update(1, 0.1f, true, 100);
        assertEquals("shoot", animation.tag());
    }

    @Test
    public void resetCounterDoesNotCreateShotAndDenseEventsDoNotFreezeFirstFrame() {
        HeroAnimation animation = new HeroAnimation();
        animation.update(12, 0.1f, true, 300);
        animation.update(0, 0, true, 300);
        assertEquals("idle", animation.tag());
        animation.update(1, 0.01f, true, 300);
        animation.update(2, 0.1f, true, 300);
        animation.update(3, 0.1f, true, 300);
        assertEquals(200, animation.elapsedMillis(999));
        animation.update(3, 0.1f, true, 300);
        assertEquals("idle", animation.tag());
    }

    @Test
    public void battleSignalsConsecutiveActualShotsEvenWhileEffectRemainsVisible() {
        Inventory inventory = TestFixtures.inventory();
        Battle battle = new Battle(new Barricade(100), 270, 210, 304, null, TestFixtures.noCrit());
        assertTrue(inventory.leaveHere(inventory.getBackpack().itemAt(3, 3)));
        ItemDefinition rapid = new ItemDefinition("rapid", "Rapid",
                java.util.List.of(new Cell(0, 0)), 1, 0.1f, 450, new SingleAttack());
        ItemInstance weapon = new ItemInstance(rapid, 1);
        assertTrue(inventory.addFind(weapon));
        assertTrue(inventory.toBackpack(weapon, 3, 3));
        battle.setWeapons(inventory.getBackpack());
        battle.addEnemy(new MeleeEnemy(270, 400, 100, 0));
        battle.update(0.01f);
        assertEquals(1, battle.getShotSequence());
        assertTrue(battle.isShotVisible());
        battle.update(0.1f);
        assertEquals(2, battle.getShotSequence());
        assertTrue(battle.isShotVisible());
    }
}
