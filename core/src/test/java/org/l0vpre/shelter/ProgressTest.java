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
        Battle battle = new Battle(new Barricade(100), 270, 210, 304, progress);
        battle.setWeapons(inventory.getBackpack());
        battle.addEnemy(new MeleeEnemy(270, 400, 6, 0));
        battle.addEnemy(new MeleeEnemy(290, 420, 9, 0));
        battle.update(0.1f);
        assertEquals(2, battle.getKills());
        assertEquals(2, progress.getLevel());
        assertEquals(10, progress.getGold());
        battle.addEnemy(new MeleeEnemy(900, 600, 15, 0));
        battle.pulse();
        battle.pulse();
        battle.update(0.1f);
        assertEquals(3, battle.getKills());
        assertEquals(15, progress.getGold());
        assertEquals(10, progress.getXp(), 0.0001);
    }

    @Test
    public void fractionalXpCarriesAndGoldContinuesAfterCap() {
        RunProgress progress = new RunProgress();
        progress.applyTrait(new TraitOffer(TraitType.XP_GAIN, TraitRarity.PURPLE));
        progress.rewardKill();
        assertEquals(10.7, progress.getXp(), 0.0001);
        progress.rewardKill();
        assertEquals(2, progress.getLevel());
        assertEquals(1.4, progress.getXp(), 0.0001);
        for (int i = 0; i < 100; i++) {
            progress.rewardKill();
        }
        assertEquals(30, progress.getLevel());
        int gold = progress.getGold();
        progress.rewardKill();
        assertEquals(gold + 5, progress.getGold());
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
        assertEquals(6, Weapons.pistol().getDamage(), 0);
        assertEquals(9, Weapons.grenade().getDamage(), 0);
    }

    @Test
    public void traitsAffectActualWeaponDamageByCategory() {
        RunProgress progress = new RunProgress();
        progress.applyTrait(new TraitOffer(TraitType.NORMAL_DAMAGE, TraitRarity.BLUE));
        progress.applyTrait(new TraitOffer(TraitType.NORMAL_DAMAGE, TraitRarity.BLUE));
        progress.applyTrait(new TraitOffer(TraitType.AREA_DAMAGE, TraitRarity.BLUE));
        progress.applyTrait(new TraitOffer(TraitType.AREA_DAMAGE, TraitRarity.BLUE));

        Inventory pistolInventory = TestFixtures.inventory();
        Battle pistolBattle = new Battle(new Barricade(100), 270, 210, 304, progress);
        pistolBattle.setWeapons(pistolInventory.getBackpack());
        Enemy pistolTarget = new MeleeEnemy(270, 400, 100, 0);
        pistolBattle.addEnemy(pistolTarget);
        pistolBattle.update(0.1f);
        pistolBattle.update(1);
        pistolBattle.update(1);
        assertEquals(81, pistolTarget.getHp());

        Inventory grenadeInventory = TestFixtures.inventory();
        assertTrue(grenadeInventory.leaveHere(grenadeInventory.getBackpack().itemAt(3, 3)));
        ItemInstance grenade = new ItemInstance(Weapons.grenade(), 1);
        assertTrue(grenadeInventory.addFind(grenade));
        assertTrue(grenadeInventory.toBackpack(grenade, 3, 3));
        Battle grenadeBattle = new Battle(new Barricade(100), 270, 210, 304, progress);
        grenadeBattle.setWeapons(grenadeInventory.getBackpack());
        Enemy grenadeTarget = new MeleeEnemy(270, 400, 100, 0);
        grenadeBattle.addEnemy(grenadeTarget);
        grenadeBattle.update(0.1f);
        grenadeBattle.update(3);
        assertEquals(81, grenadeTarget.getHp());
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
            Battle battle = new Battle(new Barricade(100), 270, 210, 304, progress);
            battle.setWeapons(inventory.getBackpack());
            Enemy enemy = new MeleeEnemy(270, 400, 100, 0);
            battle.addEnemy(enemy);
            battle.update(0.1f);
            battle.update(definition.getInterval());
            assertEquals(type == 0 ? 81 : 71, enemy.getHp());
            assertEquals(type == 0 ? 6 : 9, definition.getDamage(), 0);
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
        session.getBarricade().takeDamage(100);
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
        assertTrue(session.useAbility());
        assertEquals(8, session.getBattle().getKills());
        assertEquals(5, session.getProgress().getLevel());
        assertEquals(1, session.getCompletedWaves());
        for (int level = 2; level <= 5; level++) {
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
        assertEquals(4, session.getProgress().getTraitCount(TraitType.NORMAL_DAMAGE)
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
