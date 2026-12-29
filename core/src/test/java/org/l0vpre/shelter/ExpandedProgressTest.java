package org.l0vpre.shelter;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.*;

public class ExpandedProgressTest {
    @Test
    public void paidRefreshChargesOnceAndInsufficientFundsLeaveFindsUntouched() {
        GameSession session = new GameSession(new Random(1), new Random(2), new Random(3));
        session.start();
        TestFixtures.confirmExpansion(session);
        assertEquals(0, session.getRefreshCost());
        for (int i = 0; i < PrototypeBalance.FREE_REFRESHES; i++) {
            assertTrue(session.refreshFinds());
        }
        int firstPrice = PrototypeBalance.refreshCost(0);
        assertEquals(firstPrice, session.getRefreshCost());
        List<ItemInstance> previous = new ArrayList<>(session.getInventory().getFinds());
        assertFalse(session.refreshFinds());
        assertEquals(previous, session.getInventory().getFinds());
        for (int i = 0; i < 30; i++) {
            session.getProgress().rewardKill();
        }
        int earned = session.getProgress().getGold();
        assertTrue(session.refreshFinds());
        assertEquals(earned - firstPrice, session.getProgress().getGold());
        assertEquals(firstPrice, session.getProgress().getGoldSpent());
        assertEquals(earned, session.getProgress().getGoldEarned());
        assertEquals(PrototypeBalance.refreshCost(1), session.getRefreshCost());
        assertEquals(1, session.getPaidRefreshes());
        previous = new ArrayList<>(session.getInventory().getFinds());
        assertFalse(session.refreshFinds());
        assertEquals(previous, session.getInventory().getFinds());
    }

    @Test
    public void expansionFollowsCompletedEveryThirdWaveUntilTwentySeven() {
        assertTrue(ExpansionController.isExpansionWave(1));
        for (int completed = 1; completed <= 30; completed++) {
            boolean expected = completed % 3 == 0 && completed <= 27;
            assertEquals(expected, ExpansionController.isExpansionWave(completed + 1));
        }
    }

    @Test
    public void bossSpawnsOnSpecifiedWavesAndOrdinaryWaveHasNone() {
        for (int number : new int[]{9, 10, 99}) {
            Battle battle = new Battle(new Barricade(1000), 270, 252, 368);
            WaveController wave = new WaveController(battle, number);
            wave.update(20, 2000);
            long bosses = battle.getEnemies().stream().filter(enemy -> enemy instanceof BossEnemy).count();
            assertEquals(number == 9 ? 0 : 1, bosses);
        }
    }
}
