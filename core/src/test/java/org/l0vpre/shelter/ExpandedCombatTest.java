package org.l0vpre.shelter;

import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.*;

public class ExpandedCombatTest {
    private Inventory openInventory() {
        Inventory inventory = new Inventory();
        for (int row = 0; row < 9; row++) {
            for (int column = 0; column < 9; column++) {
                inventory.getBackpack().openCell(row, column);
            }
        }
        return inventory;
    }

    private void place(Inventory inventory, ItemInstance item, int row, int column) {
        assertTrue(inventory.addFind(item));
        assertTrue(inventory.toBackpack(item, row, column));
    }

    @Test
    public void passivesMergeAndFollowActualBackpackWithoutFreeHealing() {
        Inventory inventory = openInventory();
        Barricade barricade = new Barricade(1000);
        Battle battle = new Battle(barricade, 270, 252, 368);
        battle.setBackpack(inventory.getBackpack());
        ItemInstance shield = new ItemInstance(PassiveItems.of("spiked-barricade"), 1);
        place(inventory, shield, 0, 0);
        battle.recalculateBarricade();
        assertEquals(1100, barricade.getMaxHp());
        assertEquals(1000, barricade.getHp());
        ItemInstance copy = new ItemInstance(PassiveItems.of("spiked-barricade"), 1);
        assertTrue(inventory.addFind(copy));
        assertTrue(inventory.merge(copy, shield));
        battle.recalculateBarricade();
        assertEquals(1200, barricade.getMaxHp());
        ItemInstance upgraded = inventory.getBackpack().itemAt(0, 0);
        assertTrue(inventory.leaveHere(upgraded));
        battle.recalculateBarricade();
        assertEquals(1000, barricade.getMaxHp());
        assertEquals(1000, barricade.getHp());
        assertTrue(inventory.toBackpack(upgraded, 0, 0));
        battle.recalculateBarricade();
        assertEquals(1000, barricade.getHp());
    }

    @Test
    public void seedableCriticalAndMultipleWeaponEffectsAreActualAttacks() {
        Inventory inventory = openInventory();
        ItemInstance first = inventory.getBackpack().itemAt(3, 3);
        ItemInstance second = new ItemInstance(Weapons.pistol(), 1);
        place(inventory, second, 4, 3);
        ItemInstance silencer = new ItemInstance(PassiveItems.of("silencer"), 4);
        place(inventory, silencer, 0, 0);
        Random alwaysCritical = new Random() {
            @Override
            public float nextFloat() {
                return 0;
            }
        };
        Battle battle = new Battle(new Barricade(1000), 270, 252, 368, null, alwaysCritical);
        battle.setWeapons(inventory.getBackpack());
        Enemy target = new MeleeEnemy(270, 400, 2000, 0);
        battle.addEnemy(target);
        battle.update(0.01f);
        assertEquals(2000 - Math.round(4 * battle.getDamage(first)), target.getHp());
        assertEquals(2, battle.getShotEffects().size());
        assertEquals("pistol", battle.getShotEffects().get(0).weaponId());
        assertThrows(UnsupportedOperationException.class, () -> battle.getShotEffects().clear());
        battle.update(0.9f);
        assertTrue(battle.getShotEffects().isEmpty());
    }

    @Test
    public void machinegunBurstContinuesBeforeReloadAndFlameTicks() {
        Inventory inventory = openInventory();
        assertTrue(inventory.leaveHere(inventory.getBackpack().itemAt(3, 3)));
        inventory.discardFinds();
        ItemInstance gun = new ItemInstance(Weapons.machinegun(), 1);
        place(inventory, gun, 3, 2);
        Battle battle = new Battle(new Barricade(1000), 270, 252, 368);
        battle.setWeapons(inventory.getBackpack());
        Enemy target = new MeleeEnemy(270, 400, 2000, 0);
        battle.addEnemy(target);
        battle.update(0.01f);
        battle.update(0.13f);
        assertEquals(2, battle.getShotSequence());
        assertTrue(battle.getCooldown(gun) > 0);
        assertTrue(target.getHp() <= 2000 - 2 * battle.getDamage(gun));

        Inventory fireInventory = openInventory();
        assertTrue(fireInventory.leaveHere(fireInventory.getBackpack().itemAt(3, 3)));
        fireInventory.discardFinds();
        place(fireInventory, new ItemInstance(Weapons.flamethrower(), 1), 3, 2);
        Battle flame = new Battle(new Barricade(1000), 270, 252, 368);
        flame.setWeapons(fireInventory.getBackpack());
        Enemy victim = new MeleeEnemy(270, 400, 1000, 0);
        flame.addEnemy(victim);
        flame.update(0.01f);
        int afterShot = victim.getHp();
        flame.update(0.51f);
        assertTrue(victim.getHp() < afterShot);
    }

    @Test
    public void sniperReachesNearSpawnWhileGrenadeRangeRemainsIndependent() {
        GameSession session = new GameSession();
        session.start();
        ItemInstance sniper = new ItemInstance(Weapons.sniper(), 1);
        ItemInstance grenade = new ItemInstance(Weapons.grenade(), 1);
        for (int height : new int[]{960, 1200, 1400}) {
            float spawn = CombatLayout.spawnY(height);
            session.update(0, spawn);
            float targetY = spawn - (spawn - CombatLayout.STOP_Y) * 0.1f;
            assertTrue(session.getBattle().getRange(sniper) >= Math.hypot(150, targetY - CombatLayout.HERO_Y));
            assertEquals(PrototypeBalance.weaponRange("grenade"), session.getBattle().getRange(grenade), 0);
        }
    }
    @Test
    public void rewardAndToolboxEffectsUseEquippedItemsAndRealTime() {
        Inventory inventory = openInventory();
        ItemInstance coin = new ItemInstance(PassiveItems.of("coin"), 2);
        ItemInstance medal = new ItemInstance(PassiveItems.of("medal"), 2);
        ItemInstance toolbox = new ItemInstance(PassiveItems.of("toolbox"), 1);
        place(inventory, coin, 0, 0);
        place(inventory, medal, 0, 1);
        place(inventory, toolbox, 0, 3);
        Barricade barricade = new Barricade(1000);
        RunProgress progress = new RunProgress();
        Battle battle = new Battle(barricade, 270, 252, 368, progress);
        battle.setWeapons(inventory.getBackpack());
        barricade.takeDamage(300);
        battle.addEnemy(new MeleeEnemy(270, 400, 1, 0));
        battle.update(0.01f);
        assertEquals(Math.round(PrototypeBalance.GOLD_PER_KILL * 1.1f), progress.getGold());
        assertEquals(PrototypeBalance.XP_PER_KILL * 1.1, progress.getXp(), 0.001);
        battle.update(29.98f);
        assertEquals(700, barricade.getHp());
        battle.update(0.02f);
        assertEquals(800, barricade.getHp());
        assertTrue(inventory.leaveHere(toolbox));
        battle.update(30);
        assertEquals(800, barricade.getHp());
    }

    @Test
    public void spikedBarricadeReflectsOnlyWhenActuallyAttacked() {
        Inventory inventory = openInventory();
        assertTrue(inventory.leaveHere(inventory.getBackpack().itemAt(3, 3)));
        inventory.discardFinds();
        place(inventory, new ItemInstance(PassiveItems.of("spiked-barricade"), 1), 0, 0);
        Barricade barricade = new Barricade(1000);
        Battle battle = new Battle(barricade, 270, 252, 368);
        battle.setWeapons(inventory.getBackpack());
        Enemy enemy = new MeleeEnemy(270, 368, 100, 0);
        battle.addEnemy(enemy);
        battle.update(0.5f);
        assertEquals(100, enemy.getHp());
        battle.update(0.5f);
        assertEquals(980, barricade.getHp());
        assertEquals(98, enemy.getHp());
    }

    @Test
    public void grenadeAppliesTemporarySlowAndStunToLivingVictims() {
        Inventory inventory = openInventory();
        assertTrue(inventory.leaveHere(inventory.getBackpack().itemAt(3, 3)));
        inventory.discardFinds();
        place(inventory, new ItemInstance(Weapons.grenade(), 1), 3, 2);
        Random zero = new Random() {
            @Override
            public float nextFloat() {
                return 0;
            }
        };
        Battle battle = new Battle(new Barricade(1000), 270, 252, 368, null, zero);
        battle.setWeapons(inventory.getBackpack());
        Enemy victim = new MeleeEnemy(270, 430, 2000, 35);
        battle.addEnemy(victim);
        battle.update(0.01f);
        assertTrue(victim.isSlowed());
        assertTrue(victim.isStunned());
        float stopped = victim.getY();
        battle.update(0.2f);
        assertEquals(stopped, victim.getY(), 0.001f);
        battle.update(0.2f);
        assertFalse(victim.isStunned());
        assertTrue(victim.isSlowed());
        battle.update(2);
        assertFalse(victim.isSlowed());
    }

    @Test
    public void grenadeLauncherTemporarilyIncreasesSubsequentDamage() {
        Inventory inventory = openInventory();
        assertTrue(inventory.leaveHere(inventory.getBackpack().itemAt(3, 3)));
        inventory.discardFinds();
        place(inventory, new ItemInstance(Weapons.grenadeLauncher(), 1), 3, 2);
        Random noCritical = new Random() {
            @Override
            public float nextFloat() {
                return 0.99f;
            }
        };
        Battle battle = new Battle(new Barricade(1000), 270, 252, 368, null, noCritical);
        battle.setWeapons(inventory.getBackpack());
        Enemy victim = new MeleeEnemy(270, 430, 2000, 0);
        battle.addEnemy(victim);
        battle.update(0.01f);
        assertTrue(victim.isVulnerable());
        int before = victim.getHp();
        victim.takeDamage(100);
        assertEquals(before - 115, victim.getHp());
        battle.update(2.01f);
        assertFalse(victim.isVulnerable());
    }

    @Test
    public void customWeaponKeepsItsOwnDamageInsteadOfCatalogLookup() {
        ItemDefinition custom = new ItemDefinition("custom", "Custom", java.util.List.of(new Cell(0, 0)),
                7, 2, 400, new SingleAttack());
        Battle battle = new Battle(new Barricade(1000), 270, 252, 368);
        assertEquals(7, battle.getDamage(new ItemInstance(custom, 1)), 0);
        assertEquals(10.5f, battle.getDamage(new ItemInstance(custom, 2)), 0);
    }

}
