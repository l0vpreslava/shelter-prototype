# AUDIO-QA: начальный аудит и независимые проверки

Дата: 07.12.2026. Исполнитель C. Статус: AUDIO-01 (медиа-аудит) выполнен,
исходники независимых тестов подготовлены; production A/B ещё пишется, поэтому
Gradle-прогон новых тестов, настоящий desktop и standalone JAR не запускались.

Ограничение: все проверки ниже — технические. Ни одна из них не является
прослушиванием человеком и не подтверждает «приятный микс», разборчивость на
телефоне или бесшовность на слух.

## 1. Базовый прогон до изменений

Команда (повторена независимо 07.12.2026, до появления новых типов):

```sh
JAVA_HOME=/usr/lib/jvm/java-17-openjdk \
ANDROID_HOME=/home/viktoria/Android/Sdk \
GRADLE_USER_HOME=/tmp/shelter-gradle-home \
./gradlew --offline :core:test --rerun-tasks -x exportArt
```

Результат по XML-отчётам `core/build/test-results/test/TEST-*.xml`:
`suites=52 tests=159 errors=0 failures=0 skipped=0`, `BUILD SUCCESSFUL`.
Снимок исходников до изменений:
`/tmp/opencode/audio-baseline-ses_db0fb314effeEqHnC6Q3LQ4cGd.tar.gz`.
`tools/audio-regression.py` Sol не редактировался.

## 2. Медиа-аудит (AUDIO-01)

Воспроизводимо:

```sh
python3 tools/audio-qa/audit-media.py
# -> tools/audio-qa/results/media-audit.json
```

Скрипт только читает авторские файлы; он не перекодирует, не нормализует и не
перезаписывает `music/**`, `assets/**` или `design/audio/inventory.md`.

### Состав и формат

- 107 WAV-эффектов + 7 OGG-треков = **114 игровых экспортов**.
- 59 семейств эффектов + 7 музыкальных треков = **66 семейств/треков** из
  брифа. Совпали все 66; отсутствующих и лишних семейств нет.
- Нумерация вариантов непрерывна: например, pistol 01–03, machinegun 01–04,
  barricade-hit 01–04, merge-blue/purple/gold по одному.
- Все 107 WAV: **PCM 16 bit, mono, 48 kHz**, без исключений.
- 7 WAV-мастеров в `music/salvation-breakers-music/wav-masters/`: 24 bit,
  stereo, 48 kHz. Это исходники, не runtime-ресурсы; в игру их не подключать.

### Длительности

- 107 эффектов укладываются в диапазоны брифа (0 исключений).
- Музыка: menu 96,0 с; preparation 76,8 с (бриф «около 77»);
  battle-main 96,0 с; battle-intense 109,714 с (бриф «около 110»);
  boss 96,0 с; victory 8,6 с; defeat 7,6 с.
- 76,8 и 109,714 — точные музыкальные длины (32 такта при 100 BPM и
  64 такта при 140 BPM), а не обрезка; это согласуется с «около».

### Уровни и клиппинг

- Пик эффектов: от **−13,70** до **−3,01 dBFS**. Ни один файл не выше
  целевых −3 dBFS; клиппированных сэмплов (|x| ≥ 32767) — **0**.
- RMS эффектов: −30,36…−12,80 dBFS. Максимальный DC offset 0,00076.
- Максимальная тишина в начале эффекта 12,0 мс (reload-heavy, отложенный),
  в конце — 173,8 мс (sniper-fire-03, допустимый хвост; не «секунды тишины»).
- Музыка (EBU R128, ffmpeg): integrated **−17,0…−17,7 LUFS**, true peak
  **−1,3…−5,1 dBTP**. Это в целевых −18…−16 LUFS и не выше −1 dBTP.
- Все OGG декодируются ffmpeg без ошибок: Vorbis, 48 kHz, stereo.

### Петли музыки — технический риск, не приговор

Для menu/preparation/battle-main/battle-intense/boss последний сэмпл заметно
не нулевой, а скачок на границе петли в 27–178 раз больше медианного шага
соседних сэмплов (например, battle-main: 0,2507 против 0,00195). Это
признак возможного щелчка на стыке; окончательно решает только прослушивание
нескольких повторов. Victory/defeat заканчиваются нулём и являются one-shot,
их стык не проверяется как петля.

### inventory.md

Проверен текущий файл после исправления Sol: `design/audio/inventory.md`
содержит 93 строки и 66 корректных строк-семейств; regex
`tools/audio-inventory.py` использует `([^\n]+)` и даёт те же 66 заголовков
без захвата текста брифа. Устаревшее замечание о повреждённой таблице снято:
дефекта в текущем файле нет. Наличие файлов и 66 семейств подтверждены
отдельно скриптом аудита.

## 3. Подготовленные независимые тесты

Новые файлы, production и старые тесты не изменялись:

- `core/src/test/java/org/l0vpre/shelter/QaAudioEventContractTest.java` —
  `GameEvent`/`GameEventSink`, `safe/null/NONE`, отсутствие replay,
  распространение sink из `GameSession` в `Battle`/`Inventory`.
- `QaAudioCombatEventTest.java` — один выстрел, 4 пули пулемёта, один залп
  дробовика, один взрыв AoE, смерти без HIT, крит, burn без повторного
  WEAPON_FIRE, HIT→DEATH, `removeDeadEnemies`, баррикада HIT/DESTROY/HEAL,
  Toolbox, Pulse, босс, отражение, статусы, атаки врагов, PULSE_READY.
- `QaAudioProgressEventTest.java` — ITEM_PLACE/MERGE (2/3/4), вложенные
  takeFind/autoPlace/drop без дублей, free/paid REFRESH и value, LEVEL_UP,
  TRAIT_SELECT/CONFIRM, EXPAND_*, WAVE_START/COMPLETE, RUN_START/END
  (0/1), отсутствие ACTION_DENIED в модели.
- `QaAudioLifecycleTest.java` — пауза без событий, Restart без старой
  последовательности, 16 оружий в одном кадре, равенство числа событий на
  1×/2×/3×, неизменность симуляции при recording/failing sink и одинаковых
  seeds. Отдельный сценарий сравнивает `NONE` с **реальным `AudioManager`**
  на fake-доступном backend и `CountingRandom` (отдельный seed): проверяются
  использованный audio RNG, реально проигранные voices, crit/HP/награды,
  finds после Refresh, trait offers и obtained traits; другой audio seed даёт
  тот же модель-снимок (RNG-инвариантность).
- `QaAudioBackendTest.java` — предзагрузка каталога, фиксированный pitch=1,
  реальные voice id и `stop(id)`, `MAX_VOICES=12`, отрицательный id, missing/
  corrupt/unavailable backend, UI allow-list, denied, mute, громкость,
  однократный `dispose`.
- `QaAudioMusicTest.java` — меню/подготовка/бой по одному play, crossfade
  ≤2 голосов, выбор трейта не перезапускает трек, victory/defeat one-shot,
  boss cue, pause/resume, dispose, скорость 1×/2×/3× не меняет музыку.
- `QaAudioSettingsTest.java` — defaults 0,7/0,8, clamp 0..1, NaN/Inf →
  default, mute, round-trip, повреждённое поле → default, отдельный
  bestScore, исключение `flush` не выходит наружу.

Дополнительно подготовлены:
`tools/audio-qa/DesktopAudioQa.java` (настоящий `Lwjgl3Application` с реальным
OpenAL; fixture-метки `menu`, `Expand`, `Shop`, `combat`, `trait`, `result`,
`Restart`, `16weapons3x`, `lifecycle`; скриншоты в
`tools/audio-qa/results/`) и `tools/audio-qa/README.md` с командами desktop,
standalone JAR и Android compile.

Harness исправлен по review Sol: `record` null-safe до запуска забега;
ошибки confirm/start/state/16weapons/cue/voice-cap теперь дают ненулевой exit,
а не только лог; шаги разнесены по реальному времени, без вложенного
`game.render` (result получает 1 с на задержку и crossfade); проверяются
`Gdx.audio` не Mock, OpenAL `noDevice=false` через reflection QA и реальный
`Sound.play/stop` probe; реальными input-callback проверяются Play, Escape
pause/continue, Restart и кнопки Music/SFX в MENU/PAUSED (0 = off канала;
persist проверяется). До старта приложения вызывается
`config.setPreferencesConfig(<уникальная QA-папка>, Absolute)`, поэтому user
records/bestScore не затрагиваются; фактический путь и baseline/final
bestScore логируются. Harness скомпилирован javac; GUI не запускался до
B-fix.

Тесты используют только публичный контракт из `design/audio/contract.md` и
существующие публичные точки модели. Fixture-состояния (например, 16 оружий,
прямое размещение предметов, reflection-переход к VICTORY) явно помечены в
коде как fixture, а не обычное прохождение. Reflection для VICTORY — только
для быстрой проверки `RUN_END.value=1`; если A переименует приватное поле,
тест нужно будет поправить, механику это не затрагивает.

Промежуточная проверка 07.12.2026 (javac/JUnit, **не** Gradle): production core
и все test-исходники компилируются. До B-fix новые тесты дали 7 блокирующих
failures (таблица ниже); после B-fix: **новые 106 тестов — `OK (106 tests)`**,
весь core-набор — **`OK (265 tests)`** (159 базовых + 106 новых), failures 0.
Это не заменяет финальный `:core:test` после Gradle-сборки.

| # | Тест | Ожидание из плана | Факт до B-fix |
|---|---|---|---|
| 1 | `panUsesFullStereoRange` | левый pan < −0,5, правый > 0,5 | оба 0: `panFor` зажат в 0..1 |
| 2 | `mutingStopsActiveSfxAndUnmuteRestoresNewOnes` | mute гасит уже играющий SFX | active voices остаётся 1 |
| 3 | `durationExpiryStopsTheExactVoiceBeforeForgettingIt` | по окончании catalog duration вызван `stop(id)` | voice забыт без `stop` |
| 4 | `missingBossTrackFallsBackToMainBattle` | missing boss → BATTLE | cue остаётся BOSS, музыка молчит |
| 5 | `missingIntenseTrackFallsBackToMainBattle` | missing intense → BATTLE | cue остаётся BATTLE_INTENSE |
| 6 | `finishedResultFanfareIsNotRestartedOrResumed` | завершённая фанфара не resume | `resumeCalls` +1 после pause/resume |
| 7 | `mutingAnAlreadyPlayingTrackSilencesItAndBackgroundKeepsItSilent` | mute сразу 0.0 | остаётся 0,0267 из-за шага fade |

Эти пункты совпадают с bug-листом Sol к B (resume, mute, fallback, expiry,
pan, pickup). B исправил слой; повторный прогон тех же тестов без изменения
ожиданий дал `OK (106 tests)` и весь core-набор `OK (265 tests)`, 0 failures.
Экранная/звуковая проверка этим ещё не выполнена.

Дополнительно 15 seeded Playtest-прогонов (5 seeds × minimal/no-pulse/normal)
против свежих javac-классов дали `RESULT` и полный SHA256, **совпадающие** с
`design/audio/baseline-results.txt`; баланс на этом срезе не сдвинут.

Копии B в `assets/audio`: 114 файлов, все побайтово совпадают с исходными
`music/**` (sha256), 13 MB; мастер-файлы не копировались. Это проверка
целостности копии, не интеграции в JAR.

Gradle-прогон, настоящий desktop и standalone JAR отложены до сообщения Sol
о готовности production B; GUI до этого не запускается.

## 4. Что именно проверяется в модели (кратко)

- Однократность: пулемёт — 4 события на 4 реальные пули; дробовик — 1 на
  залп; AoE — 1 EXPLOSION на снаряд, далее HIT/DEATH по каждому врагу;
  смерть — только переход float HP >0→0; `removeDeadEnemies` не дублирует.
- Баррикада: HIT на реальную потерю HP, DESTROY при первом нуле, HEAL только
  при фактическом лечении; Toolbox — один HEAL на тик, не на коробку.
- Pulse: CAST только при успешном применении; READY один раз на переход
  cooldown→0, не циклически.
- Инвентарь: один ITEM_MERGE на операцию с итоговым качеством; вложенные
  вызовы не дублируют; no-op move, can*, getter, hover, draw молчат.
- Магазин: REFRESH.value = фактически списанное золото (0 для бесплатного);
  неуспех не даёт success-события.
- Result: RUN_END один раз, value 1/0; обычное завершение волны не даёт
  RUN_END и не должно включать финальную музыку.
- RNG: одинаковые seeds дают одинаковые HP/золото/XP/позиции/cooldown/трейты
  с recording sink, NONE и падающим safe-sink.

## 5. Требуемый/принятый API (для сведения)

Модель (принято, `design/audio/contract.md`): `GameEvent` record + `Type`,
фабрики `of/at`, `GameEventSink.emit/NONE/safe`, `setEventSink` во всех
моделях, синхронная доставка без очереди, denied только у B.

Backend B (принято): пакет `org.l0vpre.shelter.audio`; `MusicCue`;
`AudioBackend`/`SoundHandle(long play(...), stop(long), dispose())`/
`MusicHandle`; `AudioSettings`; `AudioSettingsStore`; `AudioCatalog.bundled()`;
`AudioManager(...).emit/update/playUi/playDenied/pause/resume/dispose`,
`MAX_VOICES=12`, `getCurrentMusicCue`, `getActiveVoiceCount`. Backend.dispose
не освобождает handles менеджера; отрицательный id = отказ голоса.

## 6. Открытые риски к моменту интеграции

1. BOSS_ARRIVE: тест предполагает эмиссию в `Battle.addEnemy` (A не владеет
   `WaveController` по контракту). Если A выберет другое место — поправить
   тест по факту, не ослабляя проверку «один раз на реального босса».
2. `ENEMY_ATTACK` при нескольких тиках за один `attack(delta)`: тест требует
   минимум одно событие и точное число BARRICADE_HIT; если контракт уточнит
   «одно на вызов», это надо согласовать, а не молча менять тест.
3. `AudioManager` должен действительно предзагружать **все** sound/music в
   конструкторе. Если музыка загружается лениво, тест предзагрузки выявит
   расхождение с контрактом.
4. `update` должен останавливать конкретный `play` id (не все проигрывания
   ресурса). Это проверяется отрицательным/положительным id.
5. `AudioSettingsStore.load` должен сам санитизировать сохранённые NaN/
   Infinity/битый тип, а не только сеттеры `AudioSettings`.
6. Стыки музыкальных петель требуют человеческого прослушивания; скрипт даёт
   только числовой признак. Не объявлять петли бесшовными по JSON.
7. `inventory.md` проверен после исправления Sol: 93 строки, 66 корректных
   строк-семейств; устаревшее замечание о дефекте снято.

## 7. Оставшиеся проверки после финального прогона

1. `./gradlew --offline :core:test --rerun-tasks -x exportArt` — все старые
   159 + новые; сравнить число, разобрать каждый провал как дефект API/
   реализации, не ослаблять условия.
2. Настоящий desktop: real GL + real LWJGL/OpenAL, fixtures `menu`, `Expand`,
   `Shop`, `combat`, `trait`, `result`, `Restart`, `16weapons3x`, `lifecycle`;
   отдельно отметить fixture в выводе; скриншоты не доказывают звук.
3. Standalone `dist/shelter-desktop.jar` вне папки проекта, без Aseprite и
   внешнего `assets`; проверить наличие `audio/**` в JAR и запуск.
4. `:lwjgl3:classes` и только `:android:compileDebugJavaWithJavac` (без
   assemble/install/adb); в отчёте разделить «Android компилируется» и
   «звук проверен на устройстве».
5. Обновить этот отчёт фактическими результатами; прослушивание оставить
   человеку (AUDIO-12 отдельно).

## 8. Первый финальный прогон AUDIO-09…11 (до UI-правки Sol)

Команда (после двух финальных правок Sol/B):

```sh
JAVA_HOME=/usr/lib/jvm/java-17-openjdk \
ANDROID_HOME=/home/viktoria/Android/Sdk \
GRADLE_USER_HOME=/tmp/shelter-gradle-home \
./gradlew --offline :core:test --rerun-tasks \
  :lwjgl3:installDist :lwjgl3:desktopJar \
  :android:compileDebugJavaWithJavac -x exportArt
```

- exit 0, `BUILD SUCCESSFUL`; `core/build/test-results`: **59 suites,
  265 tests, 0 errors, 0 failures, 0 skipped** (159 базовых + 106 новых).
- Лог: `tools/audio-qa/results/gradle-final-after-fix.log`.
- `:android:compileDebugJavaWithJavac` прошёл; APK/assemble/install/adb не
  запускались. «Android компилируется» ≠ «звук проверен на устройстве».
- `lwjgl3/build/libs/shelter-desktop.jar`: 116 записей `audio/sfx|music`
  (каталоги + 114 файлов). `dist/` не обновлялся.

Реальный desktop harness (in-project, настоящий `Lwjgl3Application`):

```sh
DISPLAY=:0 java -Duser.home=<QA_HOME> -Dshelter.qa.prefs=<QA_PREFS> \
  -cp "lwjgl3/build/install/lwjgl3/lib/*:tools/audio-qa/classes" \
  org.l0vpre.shelter.DesktopAudioQa
```

- **exit 0**; `Gdx.audio=OpenALLwjgl3Audio`; `AudioManager` доступен;
  OpenAL reflection **`noDevice=false`**; реальный probe `Sound.play/stop`
  вернул **voice id 0**.
- Fixtures и фактические состояния:
  `menu MENU/MENU`, `Expand EXPANDING/PREPARATION`, `Shop PREPARING/PREPARATION`,
  `combat PLAYING/BATTLE`, `paused PAUSED/BATTLE`, `trait CHOOSING_TRAIT/BATTLE`,
  `result GAME_OVER/DEFEAT`, `Restart EXPANDING/PREPARATION`,
  `16weapons3x PLAYING/BATTLE` (16 оружий, speed 3, voices 2),
  `lifecycle PAUSED→resumed BATTLE`. Voice count нигде не превысил 12.
- Реальными touch/key callbacks проверены Music/SFX в MENU и PAUSED, Play,
  Escape pause/continue, result Restart. 10 скриншотов:
  `tools/audio-qa/results/desktop-*.png`; полные логи
  `desktop-run.log`, `desktop-run2.log`.
- Prefs изолированы: `config.setPreferencesConfig(<QA_PREFS>, Absolute)`.
  Первый процесс: `QA_BASELINE bestScore=0` → `QA_FINAL=140`; настройки
  `{musicVolume=0.25, muted=false, sfxVolume=0.25}`. Второй процесс с той же
  QA-папкой прочитал эти значения и сохранил `bestScore=140`; пользовательские
  records/bestScore не затрагивались. Фактические пути — в
  `tools/audio-qa/results/desktop-run-meta.txt` (канонический путь:
`/tmp/opencode/audio-qa-prefs-canonical-20261207102941`).

Standalone JAR из новой пустой папки (без `assets/`, Aseprite, проекта):

- normal `java -jar shelter-desktop.jar`: лог `audio initialized`,
  exit 124 только из-за `timeout 20s` (игра продолжала работать).
- harness на classpath одного fat JAR: **exit 0**, тот же
  `noDevice=false`, probe id 0, все fixtures прошли; лог
  `tools/audio-qa/results/standalone-harness.log` (каталог
`/tmp/opencode/audio-standalone-final-20261207102825`, QA prefs
`.../qa-prefs2`).
- QA prefs также в отдельной папке, bestScore 0→140, user prefs не тронуты.

Технические ограничения: это не человеческое прослушивание и не проверка
Android-устройства; петли музыки по-прежнему требуют оценки на слух.
Quick-tap/hold pickup через UI в этом прогоне отдельно не проверялся.

### 8.1. ОКОНЧАТЕЛЬНЫЙ повторный прогон после UI-правки Sol

Production UI изменён Sol: Music/SFX перенесены в верхнюю полосу
x 16..156 / 164..304, y `worldHeight-68..-16` (центры 86,918 и 234,918 при
960), ширина 140, шрифт 1.15; в PAUSED между SFX и скоростью 1× зазор 6 px.
Harness пересчитан на эти touch-координаты; capture дополнительно делает
вертикальный flip framebuffer→PNG, поэтому скриншоты больше не перевёрнуты.

- Gradle повторён после правки: exit 0, `BUILD SUCCESSFUL`,
  265 tests / 0 failures, `:android:compileDebugJavaWithJavac` снова прошёл;
  log `tools/audio-qa/results/gradle-final-ui-fix.log`.
- In-project desktop: exit 0; `noDevice=false`, OpenAL probe id 0; все fixtures
  прошли; Music/SFX touch попали в новые кнопки, на скриншотах кнопки сверху,
  баррикада снизу; в PAUSED нет пересечения с 1×. Canonical QA prefs:
  `/tmp/opencode/audio-qa-prefs-uifix-20261207103526`; bestScore 0→140.
  Лог `desktop-run-uifix.log`; скриншоты `desktop-*.png` перезаписаны upright.
- Standalone JAR после правки: новый каталог
  `/tmp/opencode/audio-standalone-uifix-20261207103554`; normal main
  `audio initialized`, exit 124 только по timeout; harness exit 0,
  `noDevice=false`, probe id 0, все fixtures; второй процесс с той же QA
  prefs прочитал `{musicVolume=0.25, muted=false, sfxVolume=0.25}` и сохранил
  bestScore 140. Логи `standalone-*-uifix*.log`.
- `dist/` не менялся, APK/assemble/install/adb не запускались.

Скриншоты проверены визуально: `desktop-menu.png` — Music/SFX сверху, Play и
баррикада ниже; `desktop-paused.png` — Music/SFX и 1× в одной верхней полосе
без пересечения. Это по-прежнему техническая проверка, не прослушивание.
