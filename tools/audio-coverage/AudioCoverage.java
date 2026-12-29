import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioSystem;

import org.l0vpre.shelter.GameEvent;
import org.l0vpre.shelter.audio.AudioCatalog;
import org.l0vpre.shelter.audio.MusicCue;

/** Sol's read-only catalog/mapping audit; writes Markdown to stdout. */
public final class AudioCoverage {
    public static void main(String[] args) throws Exception {
        AudioCatalog catalog = AudioCatalog.bundled();
        for (String path : catalog.allSoundPaths()) {
            requireAsset(path);
            AudioFileFormat format = AudioSystem.getAudioFileFormat(
                    Path.of("assets").resolve(path).toFile());
            float duration = format.getFrameLength() / format.getFormat().getFrameRate();
            if (catalog.spec(path).durationSeconds() + 0.001f < duration) {
                throw new IllegalStateException("Voice lifetime truncates WAV: " + path);
            }
        }
        List<GameEvent> events = new ArrayList<>();
        for (GameEvent.Type type : GameEvent.Type.values()) {
            switch (type) {
                case WEAPON_FIRE:
                    for (String id : new String[] {"pistol", "machinegun", "bow", "grenade",
                            "shotgun", "assault-rifle", "grenade-launcher", "flamethrower",
                            "sniper", "laser"}) {
                        events.add(GameEvent.of(type, id, 1));
                    }
                    break;
                case EXPLOSION:
                    events.add(GameEvent.of(type, "grenade", 1));
                    events.add(GameEvent.of(type, "grenade-launcher", 1));
                    break;
                case ENEMY_ATTACK:
                case ENEMY_HIT:
                case ENEMY_DEATH:
                    for (String enemy : new String[] {"enemy-melee", "enemy-ranged", "boss"}) {
                        events.add(GameEvent.of(type, enemy, 100));
                    }
                    break;
                case ITEM_MERGE:
                    for (int quality = 2; quality <= 4; quality++) {
                        events.add(GameEvent.of(type, "pistol", quality));
                    }
                    break;
                case REFRESH:
                    events.add(GameEvent.of(type, "", 0));
                    events.add(GameEvent.of(type, "", 1000));
                    break;
                default:
                    events.add(GameEvent.of(type));
                    break;
            }
        }

        Set<String> selected = new LinkedHashSet<>();
        System.out.println("# Фактическое покрытие аудиокаталога\n");
        System.out.println("Сгенерировано из production AudioCatalog, не из перечня файлов.");
        System.out.println("Наличие mapping не заменяет проверку источника события/воспроизведения.");
        System.out.println("Проверены все варианты путей; отсутствующий runtime-файл завершает аудит ошибкой.\n");
        System.out.println("Длительности всех preload-SFX сверены с WAV: бюджет голоса не короче файла.\n");
        System.out.println("| Событие | Subject / value | Семейства | Вариантов |");
        System.out.println("|---|---|---|---:|");
        for (GameEvent event : events) {
            List<String> paths = catalog.soundPaths(event);
            for (String path : paths) {
                requireAsset(path);
                selected.add(path);
            }
            System.out.printf("| %s | %s / %d | %s | %d |%n",
                    event.type(), event.subject(), event.value(),
                    String.join(", ", catalog.familiesFor(event)), paths.size());
        }
        System.out.println("\n## Музыка\n");
        System.out.println("| Состояние | Файл |");
        System.out.println("|---|---|");
        for (Map.Entry<MusicCue, String> entry : catalog.allMusicPaths().entrySet()) {
            requireAsset(entry.getValue());
            System.out.printf("| %s | `%s` |%n", entry.getKey(), entry.getValue());
        }

        Set<String> unselected = new LinkedHashSet<>(catalog.allSoundPaths());
        unselected.removeAll(selected);
        Set<String> selectedFamilies = new LinkedHashSet<>();
        for (String path : selected) {
            selectedFamilies.add(catalog.spec(path).family());
        }
        System.out.printf("%nВыбираемых SFX-семейств: %d, файлов: %d. В preload-каталоге: %d. Музыки: %d.%n",
                selectedFamilies.size(), selected.size(), catalog.allSoundPaths().size(),
                catalog.allMusicPaths().size());
        System.out.println("\n## Загружаются, но не выбираются текущими событиями\n");
        for (String path : unselected) {
            requireAsset(path);
            System.out.println("- `" + path + "` — запись имеется, подключённой не объявляется.");
        }
        System.out.println("\n## Явно отложено\n");
        System.out.println("Перезарядки light/heavy, шаги толпы, ambience, отдельные gold/XP gain,");
        System.out.println("new-record: упакованные авторские экспорты сохранены, runtime mapping отсутствует.");
        System.out.println("impact-bolt требует достоверного источника попадания; enemy-hurt — отдельной");
        System.out.println("политики значимого урона/прослушивания. Общие попадания и boss-hurt работают.");
    }

    private static void requireAsset(String path) {
        if (!Files.isRegularFile(Path.of("assets").resolve(path))) {
            throw new IllegalStateException("Missing runtime asset: " + path);
        }
    }
}
