package org.l0vpre.shelter;

import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class BattleDamageTest {
    @Test
    public void displayedDamageMatchesRealAttackForEveryQualityAndCategory() {
        for (boolean withProgress : new boolean[] {false, true}) {
            for (int type = 0; type < 2; type++) {
                for (int quality = 1; quality <= 4; quality++) {
                    RunProgress progress = withProgress ? new RunProgress() : null;
                    if (progress != null) {
                        progress.applyTrait(new TraitOffer(TraitType.NORMAL_DAMAGE, TraitRarity.PURPLE));
                        progress.applyTrait(new TraitOffer(TraitType.AREA_DAMAGE, TraitRarity.GOLD));
                    }
                    Inventory inventory = TestFixtures.inventory();
                    assertTrue(inventory.leaveHere(inventory.getBackpack().itemAt(3, 3)));
                    ItemInstance weapon = new ItemInstance(type == 0 ? Weapons.pistol() : Weapons.grenade(), quality);
                    assertTrue(inventory.addFind(weapon));
                    assertTrue(inventory.toBackpack(weapon, 3, 3));
                    Battle battle = new Battle(new Barricade(100), 270, 210, 304, progress, TestFixtures.noCrit());
                    battle.setWeapons(inventory.getBackpack());
                    Enemy target = new MeleeEnemy(270, 400, 1000, 0);
                    battle.addEnemy(target);
                    float damage = battle.getDamage(weapon);
                    battle.update(0.1f);
                    // Enemy exposes whole HP rounded upward; compare the matching rounded result.
                    assertEquals((int) Math.ceil(1000 - damage), target.getHp());
                }
            }
        }
    }

    @Test
    public void nonWeaponHasNoDamage() {
        Battle battle = new Battle(new Barricade(100), 270, 210, 304);
        ItemDefinition other = new ItemDefinition("Other", Collections.singletonList(new Cell(0, 0)));
        assertEquals(0, battle.getDamage(new ItemInstance(other, 1)), 0);
    }
}
