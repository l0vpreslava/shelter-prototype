package org.l0vpre.shelter;

import org.junit.Test;
import static org.junit.Assert.*;

public class PassiveEdgeTest {
    private Inventory equipped(String id) {
        Inventory inventory = TestFixtures.inventory();
        ItemInstance pistol = inventory.getBackpack().itemAt(3, 3);
        assertTrue(inventory.leaveHere(pistol));
        inventory.discardFinds();
        for (int row = 0; row < Backpack.SIZE; row++) {
            for (int column = 0; column < Backpack.SIZE; column++) {
                inventory.getBackpack().openCell(row, column);
            }
        }
        ItemInstance item = new ItemInstance(PassiveItems.of(id), 1);
        assertTrue(inventory.addFind(item));
        assertTrue(inventory.toBackpack(item, 0, 0));
        return inventory;
    }

    @Test
    public void toolboxDoesNotReviveDestroyedBarricade() {
        Inventory inventory = equipped("toolbox");
        Barricade barricade = new Barricade(1000);
        Battle battle = new Battle(barricade, 270, 252, 368, null, TestFixtures.noCrit());
        battle.setWeapons(inventory.getBackpack());
        barricade.takeDamage(1000);
        battle.update(31);
        assertEquals(0, barricade.getHp());
        assertTrue(battle.isGameOver());
    }

    @Test
    public void reflectionKillPaysAndCountsExactlyOnce() {
        Inventory inventory = equipped("spiked-barricade");
        RunProgress progress = new RunProgress();
        Battle battle = new Battle(new Barricade(1000), 270, 252, 368, progress, TestFixtures.noCrit());
        battle.setWeapons(inventory.getBackpack());
        battle.addEnemy(new MeleeEnemy(270, 368, 2, 0));
        battle.update(1);
        assertEquals(1, battle.getKills());
        assertEquals(50, progress.getGold());
        assertEquals(10, progress.getXp(), 0);
        battle.update(5);
        assertEquals(1, battle.getKills());
        assertEquals(50, progress.getGold());
        assertEquals(10, progress.getXp(), 0);
    }
}
