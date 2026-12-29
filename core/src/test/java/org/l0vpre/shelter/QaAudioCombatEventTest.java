package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Multiplicity and payload checks for combat/progress events. */
public class QaAudioCombatEventTest {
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

    private static Inventory inventoryWith(ItemDefinition... definitions) {
        Inventory inventory = openInventory();
        ItemInstance starting = inventory.getBackpack().itemAt(3, 3);
        assertNotNull(starting);
        assertTrue(inventory.getBackpack().remove(starting));
        for (ItemDefinition definition : definitions) {
            ItemInstance item = new ItemInstance(definition, 1);
            boolean placed = false;
            for (int row = 0; row < Backpack.SIZE && !placed; row++) {
                for (int column = 0; column < Backpack.SIZE && !placed; column++) {
                    if (inventory.getBackpack().canPlace(item, row, column)) {
                        placed = inventory.getBackpack().place(item, row, column);
                    }
                }
            }
            assertTrue("fixture must place " + definition.getId(), placed);
        }
        return inventory;
    }

    private static Battle battle(Inventory inventory) {
        Barricade barricade = new Barricade(1000);
        Battle battle = new Battle(barricade, CombatLayout.HERO_X, CombatLayout.HERO_Y,
                CombatLayout.STOP_Y, null, TestFixtures.noCrit());
        battle.setSpawnY(864);
        battle.setWeapons(inventory.getBackpack());
        return battle;
    }

    private static MeleeEnemy enemy(float x, float y, int hp) {
        return new MeleeEnemy(x, y, hp, 0);
    }

    @Test
    public void oneAttackEmitsOneWeaponFireWithIdAndQuality() {
        Battle battle = battle(inventoryWith(Weapons.pistol()));
        battle.addEnemy(enemy(270, 500, 5000));
        Recorder recorder = new Recorder();
        battle.setEventSink(recorder);

        battle.update(0.01f);

        assertEquals(1, recorder.count(GameEvent.Type.WEAPON_FIRE));
        GameEvent shot = recorder.of(GameEvent.Type.WEAPON_FIRE).get(0);
        assertEquals("pistol", shot.subject());
        assertEquals(1, shot.value());
        assertEquals(1, recorder.count(GameEvent.Type.ENEMY_HIT));
    }

    @Test
    public void machinegunEmitsOneEventPerRealBullet() {
        Battle battle = battle(inventoryWith(Weapons.machinegun()));
        battle.addEnemy(enemy(270, 500, 50000));
        Recorder recorder = new Recorder();
        battle.setEventSink(recorder);

        battle.update(0.01f);
        battle.update(0.13f);
        battle.update(0.13f);
        battle.update(0.13f);

        assertEquals("four real bullets in the burst", 4,
                recorder.count(GameEvent.Type.WEAPON_FIRE));
        for (GameEvent event : recorder.of(GameEvent.Type.WEAPON_FIRE)) {
            assertEquals("machinegun", event.subject());
            assertEquals(1, event.value());
        }

        battle.update(1f);
        assertEquals("no fifth bullet while reloading", 4,
                recorder.count(GameEvent.Type.WEAPON_FIRE));
    }

    @Test
    public void shotgunVolleyIsOneShotForSeveralTargets() {
        Battle battle = battle(inventoryWith(Weapons.shotgun()));
        battle.addEnemy(enemy(270, 500, 5000));
        battle.addEnemy(enemy(265, 520, 5000));
        battle.addEnemy(enemy(275, 540, 5000));
        Recorder recorder = new Recorder();
        battle.setEventSink(recorder);

        battle.update(0.01f);

        assertEquals(1, recorder.count(GameEvent.Type.WEAPON_FIRE));
        assertEquals(3, recorder.count(GameEvent.Type.ENEMY_HIT));
        assertEquals(0, recorder.count(GameEvent.Type.EXPLOSION));
    }

    @Test
    public void grenadeExplodesOnceAndDamagesEveryEnemyOnce() {
        Battle battle = battle(inventoryWith(Weapons.grenade()));
        battle.addEnemy(enemy(270, 500, 5000));
        battle.addEnemy(enemy(280, 500, 5000));
        battle.addEnemy(enemy(260, 500, 5000));
        battle.addEnemy(enemy(270, 510, 5000));
        battle.addEnemy(enemy(270, 490, 5000));
        Recorder recorder = new Recorder();
        battle.setEventSink(recorder);

        battle.update(0.01f);

        assertEquals("one projectile, one explosion", 1,
                recorder.count(GameEvent.Type.EXPLOSION));
        assertEquals(5, recorder.count(GameEvent.Type.ENEMY_HIT));
        assertEquals(0, recorder.count(GameEvent.Type.ENEMY_DEATH));
        assertTrue("a grenade may also emit its fire/throw event once",
                recorder.count(GameEvent.Type.WEAPON_FIRE) <= 1);
    }

    @Test
    public void lethalAreaDamageEmitsOnlyDeaths() {
        Battle battle = battle(inventoryWith(Weapons.grenade()));
        for (int i = 0; i < 5; i++) {
            battle.addEnemy(enemy(260 + i * 5, 500, 1));
        }
        Recorder recorder = new Recorder();
        battle.setEventSink(recorder);

        battle.update(0.01f);

        assertEquals(1, recorder.count(GameEvent.Type.EXPLOSION));
        assertEquals(5, recorder.count(GameEvent.Type.ENEMY_DEATH));
        assertEquals("lethal damage is DEATH, not HIT + DEATH", 0,
                recorder.count(GameEvent.Type.ENEMY_HIT));
        for (GameEvent death : recorder.of(GameEvent.Type.ENEMY_DEATH)) {
            assertEquals("enemy-melee", death.subject());
        }
    }

    @Test
    public void criticalEventFollowsWeaponFireAndPrecedesDamage() {
        Barricade barricade = new Barricade(1000);
        java.util.Random alwaysCritical = new java.util.Random() {
            @Override
            public float nextFloat() {
                return 0f;
            }
        };
        Battle battle = new Battle(barricade, CombatLayout.HERO_X, CombatLayout.HERO_Y,
                CombatLayout.STOP_Y, null, alwaysCritical);
        battle.setSpawnY(864);
        battle.setWeapons(inventoryWith(Weapons.pistol()).getBackpack());
        battle.addEnemy(enemy(270, 500, 5000));
        Recorder recorder = new Recorder();
        battle.setEventSink(recorder);

        battle.update(0.01f);

        assertEquals(1, recorder.count(GameEvent.Type.CRITICAL));
        int fire = indexOf(recorder, GameEvent.Type.WEAPON_FIRE);
        int critical = indexOf(recorder, GameEvent.Type.CRITICAL);
        int hit = indexOf(recorder, GameEvent.Type.ENEMY_HIT);
        assertTrue(fire >= 0);
        assertTrue(critical > fire);
        assertTrue(hit > critical);
    }

    @Test
    public void burnTicksDoNotRepeatWeaponFire() {
        Battle battle = battle(inventoryWith(Weapons.flamethrower()));
        battle.addEnemy(enemy(270, 500, 10000));
        Recorder recorder = new Recorder();
        battle.setEventSink(recorder);

        battle.update(0.01f);
        assertEquals(1, recorder.count(GameEvent.Type.WEAPON_FIRE));
        long hitsAfterShot = recorder.count(GameEvent.Type.ENEMY_HIT);

        battle.update(0.51f);

        assertEquals("burn is not a second weapon attack", 1,
                recorder.count(GameEvent.Type.WEAPON_FIRE));
        assertTrue(recorder.count(GameEvent.Type.ENEMY_HIT) > hitsAfterShot);
    }

    @Test
    public void enemyDamageIsHitThenOneDeath() {
        Recorder recorder = new Recorder();
        Enemy enemy = new MeleeEnemy(270, 500, 10, 0);
        enemy.setEventSink(recorder);

        enemy.takeDamage(5);
        assertEquals(1, recorder.count(GameEvent.Type.ENEMY_HIT));
        assertEquals(0, recorder.count(GameEvent.Type.ENEMY_DEATH));

        enemy.takeDamage(0);
        assertEquals(1, recorder.count(GameEvent.Type.ENEMY_HIT));

        enemy.takeDamage(5);
        assertEquals("lethal transition is DEATH only", 1,
                recorder.count(GameEvent.Type.ENEMY_HIT));
        assertEquals(1, recorder.count(GameEvent.Type.ENEMY_DEATH));
        assertEquals("enemy-melee", recorder.of(GameEvent.Type.ENEMY_DEATH).get(0).subject());

        enemy.takeDamage(100);
        assertEquals(1, recorder.count(GameEvent.Type.ENEMY_DEATH));
    }

    @Test
    public void overshootingDamageStillProducesOnlyDeath() {
        Recorder recorder = new Recorder();
        Enemy enemy = new MeleeEnemy(270, 500, 10, 0);
        enemy.setEventSink(recorder);

        enemy.takeDamage(1000);

        assertEquals(0, recorder.count(GameEvent.Type.ENEMY_HIT));
        assertEquals(1, recorder.count(GameEvent.Type.ENEMY_DEATH));
    }

    @Test
    public void removeDeadEnemiesDoesNotDuplicateDeath() {
        Recorder recorder = new Recorder();
        Battle battle = new Battle(new Barricade(1000), CombatLayout.HERO_X, CombatLayout.HERO_Y,
                CombatLayout.STOP_Y, null, TestFixtures.noCrit());
        Enemy enemy = new MeleeEnemy(270, 500, 10, 0);
        battle.setEventSink(recorder);
        battle.addEnemy(enemy);

        enemy.takeDamage(10);
        assertEquals(1, recorder.count(GameEvent.Type.ENEMY_DEATH));

        battle.update(0.01f);
        assertTrue(battle.getEnemies().isEmpty());
        assertEquals(1, recorder.count(GameEvent.Type.ENEMY_DEATH));
    }

    @Test
    public void barricadeHitAndDestroyFollowActualHpLoss() {
        Recorder recorder = new Recorder();
        Barricade barricade = new Barricade(100);
        barricade.setEventSink(recorder);

        barricade.takeDamage(10);
        assertEquals(1, recorder.count(GameEvent.Type.BARRICADE_HIT));
        assertEquals(0, recorder.count(GameEvent.Type.BARRICADE_DESTROY));

        barricade.takeDamage(0);
        barricade.setMaxHp(200);
        assertEquals(1, recorder.count(GameEvent.Type.BARRICADE_HIT));

        barricade.takeDamage(90);
        assertEquals("lethal damage may add one more hit", 1,
                recorder.count(GameEvent.Type.BARRICADE_DESTROY));
        long afterDestroy = recorder.count(GameEvent.Type.BARRICADE_HIT);

        barricade.takeDamage(10);
        assertEquals("damage at zero HP is silent", afterDestroy,
                recorder.count(GameEvent.Type.BARRICADE_HIT));
        assertEquals(1, recorder.count(GameEvent.Type.BARRICADE_DESTROY));
    }

    @Test
    public void barricadeHealOnlyOnActualGain() {
        Recorder recorder = new Recorder();
        Barricade barricade = new Barricade(100);
        barricade.setEventSink(recorder);

        barricade.takeDamage(50);
        recorder.clear();

        barricade.heal(10);
        assertEquals(1, recorder.count(GameEvent.Type.HEAL));
        assertEquals("barricade", recorder.of(GameEvent.Type.HEAL).get(0).subject());

        barricade.heal(100);
        assertEquals("heal clamps but still gains HP", 2,
                recorder.count(GameEvent.Type.HEAL));

        barricade.heal(10);
        assertEquals("full HP does not produce a fake heal", 2,
                recorder.count(GameEvent.Type.HEAL));
    }

    @Test
    public void toolboxHealsOncePerTickNotOncePerBox() {
        Inventory inventory = openInventory();
        ItemInstance first = new ItemInstance(PassiveItems.of("toolbox"), 1);
        ItemInstance second = new ItemInstance(PassiveItems.of("toolbox"), 1);
        assertTrue(inventory.getBackpack().place(first, 0, 0));
        assertTrue(inventory.getBackpack().place(second, 0, 2));

        Barricade barricade = new Barricade(1000);
        Battle battle = new Battle(barricade, CombatLayout.HERO_X, CombatLayout.HERO_Y,
                CombatLayout.STOP_Y, null, TestFixtures.noCrit());
        battle.setBackpack(inventory.getBackpack());
        Recorder recorder = new Recorder();
        battle.setEventSink(recorder);
        barricade.setEventSink(recorder);
        barricade.takeDamage(500);
        recorder.clear();

        battle.update(30f);

        assertEquals("two boxes are one actual heal tick", 1,
                recorder.count(GameEvent.Type.HEAL));
        assertEquals(700, barricade.getHp());

        barricade.heal(1000);
        recorder.clear();
        battle.update(30f);
        assertEquals("no heal event at full HP", 0,
                recorder.count(GameEvent.Type.HEAL));
    }

    @Test
    public void pulseCastIsOneEventAndDamagesEveryEnemy() {
        Battle battle = battle(inventoryWith());
        battle.addEnemy(enemy(270, 500, 1000));
        battle.addEnemy(enemy(280, 520, 1000));
        Recorder recorder = new Recorder();
        battle.setEventSink(recorder);

        battle.pulse();

        assertEquals(1, recorder.count(GameEvent.Type.PULSE_CAST));
        assertEquals(2, recorder.count(GameEvent.Type.ENEMY_HIT));
    }

    @Test
    public void bossArriveOnlyForBossEnemy() {
        Battle battle = battle(inventoryWith());
        Recorder recorder = new Recorder();
        battle.setEventSink(recorder);

        battle.addEnemy(enemy(270, 500, 1000));
        assertEquals(0, recorder.count(GameEvent.Type.BOSS_ARRIVE));

        battle.addEnemy(new BossEnemy(270, 500, 1000, 0));
        assertEquals(1, recorder.count(GameEvent.Type.BOSS_ARRIVE));
        assertEquals("boss", recorder.of(GameEvent.Type.BOSS_ARRIVE).get(0).subject());
    }

    @Test
    public void reflectionEmitsForRealReflectedDamage() {
        Inventory inventory = openInventory();
        ItemInstance spikes = new ItemInstance(PassiveItems.of("spiked-barricade"), 4);
        assertTrue(inventory.getBackpack().place(spikes, 0, 0));

        Barricade barricade = new Barricade(1000);
        Battle battle = new Battle(barricade, CombatLayout.HERO_X, CombatLayout.HERO_Y,
                CombatLayout.STOP_Y, null, TestFixtures.noCrit());
        battle.setBackpack(inventory.getBackpack());
        Enemy enemy = enemy(270, CombatLayout.STOP_Y, 1000);
        battle.setEventSink(new Recorder());
        battle.setEventSink(null);

        Recorder recorder = new Recorder();
        battle.setEventSink(recorder);
        barricade.setEventSink(recorder);
        enemy.setEventSink(recorder);
        battle.addEnemy(enemy);

        battle.update(1.01f);

        assertEquals(1, recorder.count(GameEvent.Type.BARRICADE_HIT));
        assertEquals(1, recorder.count(GameEvent.Type.REFLECT));
        assertEquals(1, recorder.count(GameEvent.Type.ENEMY_HIT));
    }

    @Test
    public void statusEventsOnlyOnFirstRealApplication() {
        Recorder recorder = new Recorder();
        Enemy enemy = new MeleeEnemy(270, 500, 1000, 0);
        enemy.setEventSink(recorder);

        enemy.applySlow(0.3f, 1.5f);
        enemy.applySlow(0.3f, 1.5f);
        assertEquals(1, recorder.count(GameEvent.Type.STATUS_SLOW));
        enemy.update(2f, CombatLayout.STOP_Y);
        enemy.applySlow(0.3f, 1.5f);
        assertEquals(2, recorder.count(GameEvent.Type.STATUS_SLOW));

        enemy.applyStun(0.35f);
        enemy.applyStun(0.35f);
        assertEquals(1, recorder.count(GameEvent.Type.STATUS_STUN));
        enemy.update(1f, CombatLayout.STOP_Y);
        enemy.applyStun(0.35f);
        assertEquals(2, recorder.count(GameEvent.Type.STATUS_STUN));

        enemy.applyVulnerability(0.15f, 2f);
        enemy.applyVulnerability(0.15f, 2f);
        assertEquals(1, recorder.count(GameEvent.Type.STATUS_VULNERABLE));
        enemy.update(3f, CombatLayout.STOP_Y);
        enemy.applyVulnerability(0.15f, 2f);
        assertEquals(2, recorder.count(GameEvent.Type.STATUS_VULNERABLE));
    }

    @Test
    public void enemyAttackEmitsOneEventForOneRealHit() {
        Recorder recorder = new Recorder();
        Barricade barricade = new Barricade(1000);
        barricade.setEventSink(recorder);
        Enemy enemy = new MeleeEnemy(270, CombatLayout.STOP_Y, 1000, 0);
        enemy.setEventSink(recorder);

        enemy.attack(1f, CombatLayout.STOP_Y, barricade);

        assertEquals(1, recorder.count(GameEvent.Type.ENEMY_ATTACK));
        assertEquals("enemy-melee", recorder.of(GameEvent.Type.ENEMY_ATTACK).get(0).subject());
        assertEquals(1, recorder.count(GameEvent.Type.BARRICADE_HIT));
    }

    @Test
    public void severalAttackTicksInOneUpdateProduceSeveralBarricadeHits() {
        Recorder recorder = new Recorder();
        Barricade barricade = new Barricade(1000);
        barricade.setEventSink(recorder);
        Enemy enemy = new MeleeEnemy(270, CombatLayout.STOP_Y, 1000, 0);
        enemy.setEventSink(recorder);

        enemy.attack(3f, CombatLayout.STOP_Y, barricade);

        assertEquals(3, recorder.count(GameEvent.Type.BARRICADE_HIT));
        assertTrue(recorder.count(GameEvent.Type.ENEMY_ATTACK) >= 1);
    }

    @Test
    public void rangedEnemyAttackUsesItsSpriteName() {
        Recorder recorder = new Recorder();
        Barricade barricade = new Barricade(1000);
        barricade.setEventSink(recorder);
        Enemy enemy = new RangedEnemy(270, CombatLayout.STOP_Y + 80, 1000, 0);
        enemy.setEventSink(recorder);

        enemy.attack(1.6f, enemy.getStopY(CombatLayout.STOP_Y), barricade);

        assertEquals(1, recorder.count(GameEvent.Type.ENEMY_ATTACK));
        assertEquals("enemy-ranged", recorder.of(GameEvent.Type.ENEMY_ATTACK).get(0).subject());
        assertEquals(1, recorder.count(GameEvent.Type.BARRICADE_HIT));
    }

    @Test
    public void pulseOnCooldownIsFalseAndDoesNotCast() {
        Recorder recorder = new Recorder();
        GameSession session = new GameSession(new java.util.Random(1), new java.util.Random(2),
                new java.util.Random(3));
        session.setEventSink(recorder);
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        session.getBattle().addEnemy(enemy(270, 100, 1_000_000));
        recorder.clear();

        assertTrue(session.useAbility());
        assertEquals(1, recorder.count(GameEvent.Type.PULSE_CAST));

        assertFalse("ability is on cooldown", session.useAbility());
        assertEquals("no second CAST during cooldown", 1,
                recorder.count(GameEvent.Type.PULSE_CAST));
        assertEquals(0, recorder.count(GameEvent.Type.ACTION_DENIED));
    }

    @Test
    public void pulseReadyIsOneTransitionAfterCooldown() {
        Recorder recorder = new Recorder();
        GameSession session = new GameSession(new java.util.Random(1), new java.util.Random(2),
                new java.util.Random(3));
        session.setEventSink(recorder);
        session.start();
        TestFixtures.confirmExpansion(session);
        assertTrue(session.startWave());
        session.getBattle().addEnemy(enemy(270, 100, 1_000_000));
        assertTrue(session.useAbility());
        recorder.clear();

        session.update(15.1f, 864);
        assertEquals(1, recorder.count(GameEvent.Type.PULSE_READY));
        assertEquals(GameSession.State.PLAYING, session.getState());

        session.update(10f, 864);
        assertEquals("ready is a transition, not a loop", 1,
                recorder.count(GameEvent.Type.PULSE_READY));
    }

    private static int indexOf(Recorder recorder, GameEvent.Type type) {
        for (int i = 0; i < recorder.events.size(); i++) {
            if (recorder.events.get(i).type() == type) {
                return i;
            }
        }
        return -1;
    }
}
