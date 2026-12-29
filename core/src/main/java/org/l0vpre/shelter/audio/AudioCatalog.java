package org.l0vpre.shelter.audio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.l0vpre.shelter.GameEvent;

/**
 * Small explicit Java catalog for the runtime exports in assets/audio.
 * Durations are approximate one-shot lifetimes for voice budgeting, not audio decoding.
 */
public final class AudioCatalog {
    public record SoundSpec(String path, String family, float gain, int priority, float durationSeconds) {
    }

    public record MusicSpec(MusicCue cue, String path, float gain, boolean looping) {
    }

    private static final AudioCatalog BUNDLED = new AudioCatalog();

    private final Map<String, SoundSpec> sounds = new LinkedHashMap<>();
    private final Map<String, List<SoundSpec>> families = new LinkedHashMap<>();
    private final Map<MusicCue, MusicSpec> music = new EnumMap<>(MusicCue.class);
    private final List<String> allSoundPaths;
    private final Map<MusicCue, String> allMusicPaths;

    public static AudioCatalog bundled() {
        return BUNDLED;
    }

    private AudioCatalog() {
        // durationSeconds is the maximum WAV length in the family plus a 0.05 s
        // safety tail; actual backend voices must not outlive the voice budget.
        addVariants("weapon-pistol-fire", 3, 60, 0.85f, 0.30f);
        addVariants("weapon-machinegun-fire", 4, 60, 0.72f, 0.18f);
        addVariants("weapon-bow-fire", 2, 60, 0.78f, 0.36f);
        addVariants("weapon-grenade-throw", 2, 55, 0.65f, 0.38f);
        addVariants("weapon-shotgun-fire", 3, 65, 0.90f, 0.55f);
        addVariants("weapon-assault-rifle-fire", 3, 62, 0.82f, 0.28f);
        addVariants("weapon-grenade-launcher-fire", 2, 60, 0.78f, 0.42f);
        addVariants("weapon-flamethrower-fire", 2, 58, 0.68f, 0.59f);
        addVariants("weapon-sniper-fire", 3, 68, 0.90f, 0.77f);
        addVariants("weapon-laser-fire", 2, 62, 0.78f, 0.36f);

        addVariants("impact-soft", 4, 40, 0.55f, 0.18f);
        addVariants("impact-metal", 3, 45, 0.55f, 0.22f);
        addVariants("impact-bolt", 2, 45, 0.58f, 0.23f);

        addVariants("explosion-grenade", 3, 90, 0.95f, 0.89f);
        addVariants("explosion-launcher", 2, 90, 0.95f, 0.95f);
        addVariants("combat-critical", 2, 65, 0.65f, 0.17f);
        addSingle("status-slow-apply", 45, 0.50f, 0.30f);
        addSingle("status-stun-apply", 45, 0.50f, 0.24f);
        addSingle("status-vulnerable-apply", 45, 0.50f, 0.27f);

        addVariants("enemy-melee-attack", 2, 70, 0.80f, 0.29f);
        addVariants("enemy-ranged-fire", 3, 70, 0.80f, 0.28f);
        addVariants("enemy-hurt", 3, 42, 0.55f, 0.25f);
        addVariants("enemy-melee-death", 3, 65, 0.80f, 0.57f);
        addVariants("enemy-ranged-death", 3, 65, 0.78f, 0.51f);

        addSingle("boss-arrive", 100, 0.95f, 1.30f);
        addVariants("boss-attack", 2, 85, 0.90f, 0.48f);
        addVariants("boss-hurt", 2, 55, 0.62f, 0.41f);
        addSingle("boss-death", 100, 1.00f, 1.70f);

        addVariants("barricade-hit", 4, 80, 0.85f, 0.27f);
        addSingle("barricade-destroy", 100, 1.00f, 1.30f);
        addSingle("hero-pulse-cast", 95, 0.90f, 0.77f);
        addSingle("hero-pulse-ready", 55, 0.60f, 0.26f);
        addSingle("artifact-toolbox-heal", 55, 0.60f, 0.43f);

        addSingle("ui-click", 45, 0.55f, 0.12f);
        addSingle("ui-back", 45, 0.55f, 0.16f);
        addSingle("ui-select", 45, 0.55f, 0.14f);
        addVariants("inventory-pick-up", 2, 40, 0.50f, 0.17f);
        addVariants("inventory-place", 3, 55, 0.60f, 0.20f);
        addSingle("ui-denied", 50, 0.60f, 0.22f);

        addSingle("inventory-merge-blue", 70, 0.72f, 0.43f);
        addSingle("inventory-merge-purple", 75, 0.78f, 0.55f);
        addSingle("inventory-merge-gold", 80, 0.85f, 0.77f);

        addSingle("shop-refresh", 70, 0.70f, 0.40f);
        addSingle("currency-gold-spend", 55, 0.60f, 0.25f);
        addSingle("progress-level-up", 90, 0.85f, 0.65f);
        addSingle("progress-trait-confirm", 80, 0.75f, 0.35f);

        addSingle("inventory-expand-cell-on", 35, 0.45f, 0.11f);
        addSingle("inventory-expand-cell-off", 35, 0.45f, 0.11f);
        addSingle("inventory-expand-reset", 50, 0.55f, 0.20f);
        addSingle("inventory-expand-confirm", 80, 0.75f, 0.53f);

        addSingle("wave-start", 85, 0.80f, 0.47f);
        addSingle("wave-complete", 80, 0.70f, 0.41f);

        // Optional exports intentionally not registered: reload-light/heavy, enemy-step,
        // ambience-arena-loop, currency-gold-gain, progress-xp-gain, result-new-record.

        addMusic(MusicCue.MENU, "music-menu", 0.65f, true);
        addMusic(MusicCue.PREPARATION, "music-preparation", 0.60f, true);
        addMusic(MusicCue.BATTLE, "music-battle-main", 0.60f, true);
        addMusic(MusicCue.BATTLE_INTENSE, "music-battle-intense", 0.60f, true);
        addMusic(MusicCue.BOSS, "music-boss", 0.65f, true);
        addMusic(MusicCue.VICTORY, "music-victory", 0.70f, false);
        addMusic(MusicCue.DEFEAT, "music-defeat", 0.70f, false);

        allSoundPaths = Collections.unmodifiableList(new ArrayList<>(sounds.keySet()));
        EnumMap<MusicCue, String> paths = new EnumMap<>(MusicCue.class);
        for (Map.Entry<MusicCue, MusicSpec> entry : music.entrySet()) {
            paths.put(entry.getKey(), entry.getValue().path());
        }
        allMusicPaths = Collections.unmodifiableMap(paths);
    }

    private void addSingle(String family, int priority, float gain, float duration) {
        register(family, family, priority, gain, duration);
    }

    private void addVariants(String family, int count, int priority, float gain, float duration) {
        for (int i = 1; i <= count; i++) {
            register(family, String.format(Locale.ROOT, "%s-%02d", family, i), priority, gain, duration);
        }
    }

    private void register(String family, String name, int priority, float gain, float duration) {
        SoundSpec spec = new SoundSpec("audio/sfx/" + name + ".wav", family, gain, priority, duration);
        sounds.put(spec.path(), spec);
        List<SoundSpec> list = families.get(family);
        if (list == null) {
            list = new ArrayList<>();
            families.put(family, list);
        }
        list.add(spec);
    }

    private void addMusic(MusicCue cue, String name, float gain, boolean looping) {
        music.put(cue, new MusicSpec(cue, "audio/music/" + name + ".ogg", gain, looping));
    }

    public List<String> allSoundPaths() {
        return allSoundPaths;
    }

    public Map<MusicCue, String> allMusicPaths() {
        return allMusicPaths;
    }

    public List<SoundSpec> variants(String family) {
        List<SoundSpec> specs = families.get(family);
        return specs == null ? Collections.emptyList() : Collections.unmodifiableList(specs);
    }

    public SoundSpec spec(String path) {
        return sounds.get(path);
    }

    public MusicSpec musicSpec(MusicCue cue) {
        return music.get(cue);
    }

    public String musicPath(MusicCue cue) {
        MusicSpec spec = music.get(cue);
        return spec == null ? null : spec.path();
    }

    public List<String> familiesFor(GameEvent event) {
        if (event == null) {
            return Collections.emptyList();
        }
        switch (event.type()) {
            case WEAPON_FIRE:
                return family(weaponFamily(event.subject()));
            case EXPLOSION:
                return family(explosionFamily(event.subject()));
            case CRITICAL:
                return family("combat-critical");
            case ENEMY_HIT:
                return family(enemyHitFamily(event.subject()));
            case ENEMY_DEATH:
                return family(enemyDeathFamily(event.subject()));
            case ENEMY_ATTACK:
                return family(enemyAttackFamily(event.subject()));
            case BOSS_ARRIVE:
                return family("boss-arrive");
            case BARRICADE_HIT:
                return family("barricade-hit");
            case BARRICADE_DESTROY:
                return family("barricade-destroy");
            case HEAL:
                return family("artifact-toolbox-heal");
            case PULSE_CAST:
                return family("hero-pulse-cast");
            case PULSE_READY:
                return family("hero-pulse-ready");
            case ITEM_PLACE:
                return family("inventory-place");
            case ITEM_MERGE:
                return family(mergeFamily(event.value()));
            case REFRESH:
                return event.value() > 0
                        ? Arrays.asList("shop-refresh", "currency-gold-spend")
                        : family("shop-refresh");
            case LEVEL_UP:
                return family("progress-level-up");
            case TRAIT_SELECT:
                return family("ui-select");
            case TRAIT_CONFIRM:
                return family("progress-trait-confirm");
            case EXPAND_ON:
                return family("inventory-expand-cell-on");
            case EXPAND_OFF:
                return family("inventory-expand-cell-off");
            case EXPAND_RESET:
                return family("inventory-expand-reset");
            case EXPAND_CONFIRM:
                return family("inventory-expand-confirm");
            case WAVE_START:
                return family("wave-start");
            case WAVE_COMPLETE:
                return family("wave-complete");
            case ACTION_DENIED:
                return family("ui-denied");
            case UI_CLICK:
                return family("ui-click");
            case UI_BACK:
                return family("ui-back");
            case UI_SELECT:
                return family("ui-select");
            case ITEM_PICKUP:
                return family("inventory-pick-up");
            case STATUS_SLOW:
                return family("status-slow-apply");
            case STATUS_STUN:
                return family("status-stun-apply");
            case STATUS_VULNERABLE:
                return family("status-vulnerable-apply");
            case REFLECT:
                return family("impact-metal");
            case RUN_START:
            case RUN_END:
            default:
                return Collections.emptyList();
        }
    }

    public List<String> soundPaths(GameEvent event) {
        List<String> paths = new ArrayList<>();
        for (String family : familiesFor(event)) {
            for (SoundSpec spec : variants(family)) {
                paths.add(spec.path());
            }
        }
        return paths;
    }

    private static List<String> family(String value) {
        return value == null ? Collections.emptyList() : Collections.singletonList(value);
    }

    private static String weaponFamily(String subject) {
        switch (subject) {
            case "pistol":
                return "weapon-pistol-fire";
            case "machinegun":
                return "weapon-machinegun-fire";
            case "bow":
                return "weapon-bow-fire";
            case "grenade":
                return "weapon-grenade-throw";
            case "shotgun":
                return "weapon-shotgun-fire";
            case "assault-rifle":
                return "weapon-assault-rifle-fire";
            case "grenade-launcher":
                return "weapon-grenade-launcher-fire";
            case "flamethrower":
                return "weapon-flamethrower-fire";
            case "sniper":
                return "weapon-sniper-fire";
            case "laser":
                return "weapon-laser-fire";
            default:
                return null;
        }
    }

    private static String explosionFamily(String subject) {
        if ("grenade".equals(subject)) {
            return "explosion-grenade";
        }
        if ("grenade-launcher".equals(subject)) {
            return "explosion-launcher";
        }
        return null;
    }

    private static String enemyHitFamily(String subject) {
        if ("boss".equals(subject)) {
            return "boss-hurt";
        }
        if ("enemy-ranged".equals(subject)) {
            return "impact-metal";
        }
        return "impact-soft";
    }

    private static String enemyDeathFamily(String subject) {
        if ("boss".equals(subject)) {
            return "boss-death";
        }
        if ("enemy-ranged".equals(subject)) {
            return "enemy-ranged-death";
        }
        return "enemy-melee-death";
    }

    private static String enemyAttackFamily(String subject) {
        if ("boss".equals(subject)) {
            return "boss-attack";
        }
        if ("enemy-ranged".equals(subject)) {
            return "enemy-ranged-fire";
        }
        return "enemy-melee-attack";
    }

    private static String mergeFamily(int quality) {
        switch (quality) {
            case 2:
                return "inventory-merge-blue";
            case 3:
                return "inventory-merge-purple";
            case 4:
                return "inventory-merge-gold";
            default:
                return null;
        }
    }
}
