package org.l0vpre.shelter;

import java.util.List;

public final class SpriteCatalog {
    public static final List<String> NAMES = List.of(
            "hero", "enemy-melee", "enemy-ranged", "boss", "barricade", "arena", "side-wall",
            "weapon-pistol", "weapon-machinegun", "weapon-bow", "weapon-grenade", "weapon-shotgun",
            "weapon-assault-rifle", "weapon-grenade-launcher", "weapon-flamethrower", "weapon-sniper", "weapon-laser",
            "artifact-coin", "artifact-medal", "artifact-spiked-barricade", "artifact-silencer",
            "artifact-scope", "artifact-stimpack", "artifact-toolbox",
            "fx-bullet", "fx-enemy-bullet", "fx-bow-bolt", "fx-grenade", "fx-launcher-shell",
            "fx-muzzle-flash", "fx-hit", "fx-explosion", "fx-flame", "fx-laser",
            "ui-panel", "ui-button", "ui-button-primary", "ui-slot",
            "trait-normal-damage", "trait-area-damage", "trait-xp-gain", "trait-reload",
            "trait-area-reload", "trait-pierce-damage", "trait-pierce-reload");

    private SpriteCatalog() {
    }
}
