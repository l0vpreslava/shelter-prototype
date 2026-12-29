package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class ReloadTraitTest {
    @Test
    public void traitRescalesRemainingFractionAndOnlyAoeGetsAoeBonus() {
        RunProgress progress = new RunProgress();
        Inventory inventory = TestFixtures.inventory();
        ItemInstance pistol = inventory.getBackpack().itemAt(3, 3);
        ItemInstance grenade = new ItemInstance(Weapons.grenade(), 2);
        assertTrue(inventory.addFind(grenade));
        assertTrue(inventory.toBackpack(grenade, 4, 3));
        Battle battle = new Battle(new Barricade(100), 270, 210, 304, progress, TestFixtures.noCrit());
        battle.setWeapons(inventory.getBackpack());
        battle.addEnemy(new MeleeEnemy(270, 400, 1000, 0));
        battle.update(0.1f);
        battle.update(0.4f);
        battle.applyTrait(new TraitOffer(TraitType.RELOAD, TraitRarity.BLUE));
        assertEquals(3.36f, battle.getReloadInterval(pistol), 0.0001f);
        assertEquals(2.976f, battle.getCooldown(pistol), 0.0001f);
        assertEquals(3.456f, battle.getCooldown(grenade), 0.0001f);
        battle.applyTrait(new TraitOffer(TraitType.AREA_RELOAD, TraitRarity.BLUE));
        assertEquals(2.976f, battle.getCooldown(pistol), 0.0001f);
        assertEquals(3.348f, battle.getCooldown(grenade), 0.0001f);
        assertEquals(3.72f, battle.getReloadInterval(grenade), 0.0001f);
    }

    @Test
    public void bonusesAreFromBaseAndHaveMinimumInterval() {
        RunProgress progress = new RunProgress();
        for (int i = 0; i < 20; i++) {
            progress.applyTrait(new TraitOffer(TraitType.RELOAD, TraitRarity.GOLD));
        }
        assertEquals(0.2f, progress.reloadMultiplier(AttackCategory.NORMAL), 0.0001f);
        assertEquals(0.2f, progress.reloadMultiplier(AttackCategory.AREA), 0.0001f);
        assertEquals(3.5f, Weapons.pistol().getInterval(), 0);
    }

    @Test
    public void reducedIntervalChangesActualCadence() {
        RunProgress progress = new RunProgress();
        Inventory inventory = TestFixtures.inventory();
        ItemInstance pistol = inventory.getBackpack().itemAt(3, 3);
        Battle battle = new Battle(new Barricade(100), 270, 210, 304, progress, TestFixtures.noCrit());
        battle.setWeapons(inventory.getBackpack());
        battle.applyTrait(new TraitOffer(TraitType.RELOAD, TraitRarity.GOLD));
        Enemy target = new MeleeEnemy(270, 400, 1000, 0);
        battle.addEnemy(target);
        battle.update(0.01f);
        assertEquals(840, target.getHp());
        assertEquals(3.08f, battle.getCooldown(pistol), 0.0001f);
        battle.update(3.07f);
        assertEquals(840, target.getHp());
        battle.update(0.02f);
        assertEquals(680, target.getHp());
    }
}
