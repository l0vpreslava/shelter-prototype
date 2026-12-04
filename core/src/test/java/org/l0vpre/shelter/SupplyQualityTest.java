package org.l0vpre.shelter;

import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.*;

public class SupplyQualityTest {
    private static class FixedRandom extends Random {
        private final int[] rolls = {0, 850, 970, 995};
        private int index;

        @Override
        public boolean nextBoolean() {
            return true;
        }

        @Override
        public int nextInt(int bound) {
            return rolls[index++ % rolls.length];
        }
    }

    @Test
    public void generatorUsesAllFourQualityRanges() {
        Inventory inventory = new Inventory();
        ItemInstance initial = inventory.getBackpack().itemAt(3, 3);
        SupplyController generator = new SupplyController(new FixedRandom());
        generator.addFinds(inventory);
        assertEquals(1, inventory.getFinds().get(0).getQuality());
        assertEquals(2, inventory.getFinds().get(1).getQuality());
        assertEquals(3, inventory.getFinds().get(2).getQuality());
        inventory.discardFinds();
        generator.addFinds(inventory);
        assertEquals(4, inventory.getFinds().get(0).getQuality());
        assertSame(initial, inventory.getBackpack().itemAt(3, 3));
    }
}
