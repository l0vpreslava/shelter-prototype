package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class ProgressTest {
    @Test
    public void rewardsFromBothAttacksAndPulseOnlyOnce() {
        RunProgress progress = new RunProgress();
        Inventory inventory = TestFixtures.inventory();
        ItemInstance grenade = new ItemInstance(Weapons.grenade(), 1);
        assertTrue(inventory.addFind(grenade));
        assertTrue(inventory.toBackpack(grenade, 4, 3));
        Battle battle = new Battle(new Barricade(100), 270, 210, 304, progress, TestFixtures.noCrit());
        battle.setWeapons(inventory.getBackpack());
        battle.addEnemy(new MeleeEnemy(270, 400, 6, 0));
        battle.addEnemy(new MeleeEnemy(290, 420, 9, 0));
        battle.update(0.1f);
        assertEquals(2, battle.getKills());
        assertEquals(1, progress.getLevel());
        assertEquals(100, progress.getGold());
        battle.addEnemy(new MeleeEnemy(900, 600, 15, 0));
        battle.pulse();
        battle.pulse();
        battle.update(0.1f);
        assertEquals(3, battle.getKills());
        assertEquals(150, progress.getGold());
        assertEquals(30, progress.getXp(), 0.0001);
    }

    @Test
    public void fractionalXpCarriesAndGoldContinuesAfterCap() {
        RunProgress progress = new RunProgress();
        progress.applyTrait(new TraitOffer(TraitType.XP_GAIN, TraitRarity.PURPLE));
        progress.rewardKill();
        assertEquals(10.7, progress.getXp(), 0.0001);
        for (int i = 0; i < 5; i++) {
            progress.rewardKill();
        }
        assertEquals(2, progress.getLevel());
        assertEquals(4.2, progress.getXp(), 0.0001);
        for (int i = 0; i < 800; i++) {
            progress.rewardKill();
        }
        assertEquals(30, progress.getLevel());
        int gold = progress.getGold();
        progress.rewardKill();
        assertEquals(gold + 50, progress.getGold());
        assertEquals(30, progress.getLevel());
    }

    @Test
    public void categoriesStackFromBaseIndependently() {
        RunProgress progress = new RunProgress();
        progress.applyTrait(new TraitOffer(TraitType.NORMAL_DAMAGE, TraitRarity.BLUE));
        progress.applyTrait(new TraitOffer(TraitType.NORMAL_DAMAGE, TraitRarity.BLUE));
        progress.applyTrait(new TraitOffer(TraitType.AREA_DAMAGE, TraitRarity.BLUE));
        assertEquals(1.1f, progress.damageMultiplier(AttackCategory.NORMAL), 0.0001f);
        assertEquals(1.05f, progress.damageMultiplier(AttackCategory.AREA), 0.0001f);
        assertEquals(160, Weapons.pistol().getDamage(), 0);
        assertEquals(150, Weapons.grenade().getDamage(), 0);
    }

    @Test
    public void traitsAffectActualWeaponDamageByCategory() {
        RunProgress progress = new RunProgress();
        progress.applyTrait(new TraitOffer(TraitType.NORMAL_DAMAGE, TraitRarity.BLUE));
        progress.applyTrait(new TraitOffer(TraitType.NORMAL_DAMAGE, TraitRarity.BLUE));
        progress.applyTrait(new TraitOffer(TraitType.AREA_DAMAGE, TraitRarity.BLUE));
        progress.applyTrait(new TraitOffer(TraitType.AREA_DAMAGE, TraitRarity.BLUE));

        Inventory pistolInventory = TestFixtures.inventory();
        Battle pistolBattle = new Battle(new Barricade(100), 270, 210, 304, progress, TestFixtures.noCrit());
        pistolBattle.setWeapons(pistolInventory.getBackpack());
        Enemy pistolTarget = new MeleeEnemy(270, 400, 2000, 0);
        pistolBattle.addEnemy(pistolTarget);
        pistolBattle.update(0.1f);
        pistolBattle.update(3.5f);
        pistolBattle.update(3.5f);
        assertEquals(1472, pistolTarget.getHp());

        Inventory grenadeInventory = TestFixtures.inventory();
        assertTrue(grenadeInventory.leaveHere(grenadeInventory.getBackpack().itemAt(3, 3)));
        ItemInstance grenade = new ItemInstance(Weapons.grenade(), 1);
        assertTrue(grenadeInventory.addFind(grenade));
        assertTrue(grenadeInventory.toBackpack(grenade, 3, 3));
        Battle grenadeBattle = new Battle(new Barricade(100), 270, 210, 304, progress, TestFixtures.noCrit());
        grenadeBattle.setWeapons(grenadeInventory.getBackpack());
        Enemy grenadeTarget = new MeleeEnemy(270, 400, 2000, 0);
        grenadeBattle.addEnemy(grenadeTarget);
        grenadeBattle.update(0.1f);
        grenadeBattle.update(4);
        assertEquals(1670, grenadeTarget.getHp());
    }

    @Test
    public void damageTraitsMultiplyQualityInsteadOfChangingDefinition() {
        RunProgress progress = new RunProgress();
        progress.applyTrait(new TraitOffer(TraitType.NORMAL_DAMAGE, TraitRarity.BLUE));
        progress.applyTrait(new TraitOffer(TraitType.NORMAL_DAMAGE, TraitRarity.BLUE));
        progress.applyTrait(new TraitOffer(TraitType.AREA_DAMAGE, TraitRarity.BLUE));
        progress.applyTrait(new TraitOffer(TraitType.AREA_DAMAGE, TraitRarity.BLUE));
        for (int type = 0; type < 2; type++) {
            Inventory inventory = TestFixtures.inventory();
            assertTrue(inventory.leaveHere(inventory.getBackpack().itemAt(3, 3)));
            ItemDefinition definition = type == 0 ? Weapons.pistol() : Weapons.grenade();
            ItemInstance item = new ItemInstance(definition, 2);
            assertTrue(inventory.addFind(item));
            assertTrue(inventory.toBackpack(item, 3, 3));
            Battle battle = new Battle(new Barricade(100), 270, 210, 304, progress, TestFixtures.noCrit());
            battle.setWeapons(inventory.getBackpack());
            Enemy enemy = new MeleeEnemy(270, 400, 2000, 0);
            battle.addEnemy(enemy);
            battle.update(0.1f);
            battle.update(definition.getInterval());
            assertEquals(type == 0 ? 1538 : 1615, enemy.getHp());
            assertEquals(type == 0 ? 160 : 150, definition.getDamage(), 0);
        }
    }

    @Test
    public void choicesReturnToLiveBattleAndFreezeTimers() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        session.update(0.1f, 864);
        session.getBattle().addEnemy(new MeleeEnemy(900, 600, 15, 0));
        session.getBattle().addEnemy(new MeleeEnemy(901, 600, 15, 0));
        for (int i = 0; i < 4; i++) {
            session.getProgress().rewardKill();
        }
        assertTrue(session.useAbility());
        assertEquals(GameSession.State.CHOOSING_TRAIT, session.getState());
        int remaining = session.getWave().getRemainingSpawns();
        double cooldown = session.getAbilityCooldown();
        session.update(20, 864);
        assertEquals(remaining, session.getWave().getRemainingSpawns());
        assertEquals(cooldown, session.getAbilityCooldown(), 0);
        assertTrue(session.selectTrait(0));
        assertTrue(session.confirmTrait());
        assertEquals(GameSession.State.PLAYING, session.getState());
    }

    @Test
    public void defeatHasPriorityOverAbilityAndChoices() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        session.getBattle().addEnemy(new MeleeEnemy(900, 600, 15, 0));
        session.getBarricade().takeDamage(1000);
        assertFalse(session.useAbility());
        assertEquals(GameSession.State.GAME_OVER, session.getState());
        assertEquals(0, session.getBattle().getKills());
        assertEquals(0, session.getProgress().getGold());
        assertFalse(session.selectTrait(0));
    }

    @Test
    public void multipleLevelsShowEachTraitBeforeAutomaticSupply() {
        GameSession session = new GameSession();
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        session.update(2.5f, 864);
        for (int i = 0; i < 4; i++) {
            session.getBattle().addEnemy(new MeleeEnemy(900 + i, 700, 15, 0));
        }
        for (int i = 0; i < 20; i++) {
            session.getProgress().rewardKill();
        }
        assertTrue(session.useAbility());
        assertEquals(8, session.getBattle().getKills());
        assertEquals(4, session.getProgress().getLevel());
        assertEquals(1, session.getCompletedWaves());
        for (int level = 2; level <= 4; level++) {
            assertEquals(GameSession.State.CHOOSING_TRAIT, session.getState());
            assertEquals(level, session.getTraitLevel());
            assertFalse(session.confirmTrait());
            assertFalse(session.startWave());
            assertFalse(session.useAbility());
            assertFalse(session.resume());
            assertEquals(GameSession.State.CHOOSING_TRAIT, session.getState());
            assertTrue(session.selectTrait(2));
            assertTrue(session.confirmTrait());
        }
        assertEquals(GameSession.State.PREPARING, session.getState());
        assertEquals(1, session.getCompletedWaves());
        assertEquals(3, session.getProgress().getTraitCount(TraitType.NORMAL_DAMAGE)
                + session.getProgress().getTraitCount(TraitType.AREA_DAMAGE)
                + session.getProgress().getTraitCount(TraitType.XP_GAIN)
                + session.getProgress().getTraitCount(TraitType.RELOAD)
                + session.getProgress().getTraitCount(TraitType.AREA_RELOAD)
                + session.getProgress().getTraitCount(TraitType.PIERCE_DAMAGE)
                + session.getProgress().getTraitCount(TraitType.PIERCE_RELOAD));
        session.start();
        assertEquals(1, session.getProgress().getLevel());
        assertEquals(0, session.getProgress().getGold());
        assertEquals(0, session.getProgress().getTraitCount(TraitType.XP_GAIN));
    }
}
