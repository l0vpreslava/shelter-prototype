package org.l0vpre.shelter;

import java.util.Random;

public class SupplyController {
    private final Random random;

    public SupplyController() {
        this(new Random());
    }

    public SupplyController(Random random) {
        this.random = random;
    }

    public void addFinds(Inventory inventory) {
        for (int i = 0; i < 3; i++) {
            ItemDefinition[] catalog = {Weapons.pistol(), Weapons.machinegun(), Weapons.bow(), Weapons.grenade(),
                    Weapons.shotgun(), Weapons.assaultRifle(), Weapons.grenadeLauncher(), Weapons.flamethrower(),
                    Weapons.sniper(), Weapons.laser(), PassiveItems.of("coin"), PassiveItems.of("medal"),
                    PassiveItems.of("spiked-barricade"), PassiveItems.of("silencer"), PassiveItems.of("scope"),
                    PassiveItems.of("stimpack"), PassiveItems.of("toolbox")};
            ItemDefinition definition = catalog[random.nextInt(catalog.length)];
            int roll = random.nextInt(PrototypeBalance.FIND_WEIGHT_GRAY + PrototypeBalance.FIND_WEIGHT_BLUE
                    + PrototypeBalance.FIND_WEIGHT_PURPLE + PrototypeBalance.FIND_WEIGHT_GOLD);
            int quality;
            if (roll < PrototypeBalance.FIND_WEIGHT_GRAY) {
                quality = 1;
            } else if (roll < PrototypeBalance.FIND_WEIGHT_GRAY + PrototypeBalance.FIND_WEIGHT_BLUE) {
                quality = 2;
            } else if (roll < PrototypeBalance.FIND_WEIGHT_GRAY + PrototypeBalance.FIND_WEIGHT_BLUE
                    + PrototypeBalance.FIND_WEIGHT_PURPLE) {
                quality = 3;
            } else {
                quality = 4;
            }
            inventory.addFind(new ItemInstance(definition, quality));
        }
    }
}
