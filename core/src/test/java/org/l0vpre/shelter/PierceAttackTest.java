package org.l0vpre.shelter;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class PierceAttackTest {
    private static Enemy enemy(float x, float y) {
        return new MeleeEnemy(x, y, 100, 0);
    }

    @Test
    public void hitsNearestTwoOnRayRegardlessOfListOrderAndSkipsDead() {
        Enemy primary = enemy(0, 100);
        Enemy second = enemy(5, 200);
        Enemy third = enemy(0, 300);
        Enemy dead = enemy(0, 150);
        dead.takeDamage(100);
        new PierceAttack().attack(primary, Arrays.asList(third, dead, second, primary), 8, 0, 0, 500);
        assertEquals(92, primary.getHp());
        assertEquals(92, second.getHp());
        assertEquals(100, third.getHp());
        assertEquals(0, dead.getHp());
    }

    @Test
    public void excludesBehindOutsideStripAndBeyondRangeIncludingDiagonal() {
        Enemy primary = enemy(60, 80);
        Enemy behind = enemy(-60, -80);
        Enemy outside = enemy(120 - 13, 160 + 10);
        Enemy beyond = enemy(306, 408);
        List<Enemy> enemies = Arrays.asList(behind, outside, beyond, primary);
        new PierceAttack().attack(primary, enemies, 8, 0, 0, 500);
        assertEquals(92, primary.getHp());
        assertEquals(100, behind.getHp());
        assertEquals(100, outside.getHp());
        assertEquals(100, beyond.getHp());
    }

    @Test
    public void reservesHitForPrimaryAndAvoidsDuplicateDamage() {
        Enemy primary = enemy(0, 300);
        Enemy first = enemy(0, 100);
        Enemy second = enemy(0, 200);
        new PierceAttack().attack(primary, Arrays.asList(second, primary, first, first), 8, 0, 0, 500);
        assertEquals(92, first.getHp());
        assertEquals(100, second.getHp());
        assertEquals(92, primary.getHp());
    }

    @Test
    public void selectedPrimaryAtRangeEdgeIsHitDespiteRounding() {
        Enemy primary = enemy(300, 400);
        new PierceAttack().attack(primary, List.of(primary), 8, 0, 0, 500);
        assertEquals(92, primary.getHp());
        assertEquals(AttackCategory.PIERCE, new PierceAttack().getCategory());
    }

    @Test
    public void battleAppliesPiercingDamageCooldownAndKillRewards() {
        Inventory inventory = TestFixtures.inventory();
        assertTrue(inventory.leaveHere(inventory.getBackpack().itemAt(3, 3)));
        ItemDefinition definition = new ItemDefinition("test-bow", "Test bow",
                Collections.singletonList(new Cell(0, 0)), 8, 2, 500, new PierceAttack());
        ItemInstance bow = new ItemInstance(definition, 1);
        assertTrue(inventory.addFind(bow));
        assertTrue(inventory.toBackpack(bow, 3, 3));
        RunProgress progress = new RunProgress();
        Battle battle = new Battle(new Barricade(100), 270, 210, 304, progress, TestFixtures.noCrit());
        battle.setWeapons(inventory.getBackpack());
        Enemy first = new MeleeEnemy(270, 400, 8, 0);
        Enemy second = new MeleeEnemy(270, 500, 8, 0);
        Enemy third = new MeleeEnemy(270, 600, 8, 0);
        battle.addEnemy(first);
        battle.addEnemy(second);
        battle.addEnemy(third);
        battle.update(0.1f);
        assertEquals(2, battle.getKills());
        assertEquals(100, progress.getGold());
        assertEquals(2, battle.getCooldown(bow), 0);
        assertEquals(8, third.getHp());
        assertEquals(270, battle.getShotX(), 0.001f);
        assertEquals(710, battle.getShotY(), 0.001f);
    }

    @Test
    public void rejectsPrimaryOutsideRangeAndHandlesCoincidentOrigin() {
        Enemy outside = enemy(0, 501);
        Enemy neighbour = enemy(0, 100);
        PierceAttack attack = new PierceAttack();
        attack.attack(outside, List.of(outside, neighbour), 8, 0, 0, 500);
        assertEquals(100, outside.getHp());
        assertEquals(100, neighbour.getHp());
        Enemy coincident = enemy(0, 0);
        attack.attack(coincident, List.of(coincident, neighbour), 8, 0, 0, 500);
        assertEquals(92, coincident.getHp());
        assertEquals(100, neighbour.getHp());
    }

}
