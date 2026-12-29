package org.l0vpre.shelter;

import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class ConeAttackTest {
    @Test
    public void hitsLivingEnemiesInsideConeAndRangeOnly() {
        Enemy target = new MeleeEnemy(0, 100, 100, 0);
        Enemy inside = new MeleeEnemy(40, 100, 100, 0);
        Enemy outside = new MeleeEnemy(60, 100, 100, 0);
        Enemy behind = new MeleeEnemy(0, -100, 100, 0);
        Enemy beyond = new MeleeEnemy(0, 201, 100, 0);
        Enemy dead = new MeleeEnemy(0, 120, 100, 0);
        dead.takeDamage(100);
        new ConeAttack(0.5f).attack(target, List.of(target, inside, outside, behind, beyond, dead),
                10, 0, 0, 200);
        assertEquals(90, target.getHp());
        assertEquals(90, inside.getHp());
        assertEquals(100, outside.getHp());
        assertEquals(100, behind.getHp());
        assertEquals(100, beyond.getHp());
        assertEquals(0, dead.getHp());
    }
}
