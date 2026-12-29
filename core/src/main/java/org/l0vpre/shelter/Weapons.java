package org.l0vpre.shelter;

import java.util.Arrays;
import java.util.List;

public class Weapons {
    public static boolean isCatalogWeapon(String id) {
        return List.of("pistol", "machinegun", "bow", "grenade", "shotgun", "assault-rifle",
                "grenade-launcher", "flamethrower", "sniper", "laser").contains(id);
    }

    private static ItemDefinition weapon(String id, String name, List<Cell> cells, AttackBehavior attack) {
        return new ItemDefinition(id, name, cells, PrototypeBalance.weaponDamage(id, 1),
                PrototypeBalance.weaponInterval(id), PrototypeBalance.weaponRange(id), attack);
    }

    private static List<Cell> line(int length) {
        Cell[] cells = new Cell[length];
        for (int i = 0; i < length; i++) {
            cells[i] = new Cell(0, i);
        }
        return Arrays.asList(cells);
    }

    // New shapes without verified inventory screenshots are temporary.
    private static List<Cell> rectangle() {
        return Arrays.asList(new Cell(0, 0), new Cell(0, 1), new Cell(0, 2),
                new Cell(1, 0), new Cell(1, 1), new Cell(1, 2));
    }

    public static ItemDefinition pistol() {
        return weapon("pistol", "Pistol", line(2), new SingleAttack());
    }

    public static ItemDefinition machinegun() {
        return weapon("machinegun", "Machine Gun", Arrays.asList(
                new Cell(0, 0), new Cell(0, 1), new Cell(1, 1)), new SingleAttack());
    }

    public static ItemDefinition grenade() {
        return weapon("grenade", "Grenade", Arrays.asList(new Cell(0, 0), new Cell(0, 1),
                new Cell(1, 0), new Cell(1, 1)), new AreaAttack(70));
    }

    public static ItemDefinition bow() {
        return weapon("bow", "Bow Gun", Arrays.asList(new Cell(0, 0), new Cell(0, 1), new Cell(0, 2),
                new Cell(1, 1), new Cell(2, 1)), new PierceAttack());
    }

    public static ItemDefinition shotgun() {
        return weapon("shotgun", "Shotgun", line(3), new ConeAttack(0.55f));
    }

    public static ItemDefinition assaultRifle() {
        return weapon("assault-rifle", "Assault Rifle", line(3), new SingleAttack());
    }

    public static ItemDefinition grenadeLauncher() {
        return weapon("grenade-launcher", "Grenade Launcher", Arrays.asList(
                new Cell(0, 1), new Cell(0, 2), new Cell(1, 0), new Cell(1, 1)), new AreaAttack(90));
    }

    public static ItemDefinition flamethrower() {
        return weapon("flamethrower", "Flamethrower", rectangle(), new ConeAttack(0.7f, AttackCategory.AREA));
    }

    public static ItemDefinition sniper() {
        return weapon("sniper", "Sniper Rifle", line(4), new PierceAttack());
    }

    public static ItemDefinition laser() {
        return weapon("laser", "Laser Cannon", line(3), new PierceAttack());
    }
}
