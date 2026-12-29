# Контракт событий и владение

Sol принял review A и ACK B. Параллельная реализация разрешена.

## Модель → представление

`org.l0vpre.shelter.GameEvent`:
`record GameEvent(Type type, String subject, int value, float x, float y)`.
`subject == null` нормализуется в `""`; координаты необязательны, не управляют уроном.
Фабрики `of(Type)`, `of(Type, String, int)`,
`at(Type, String, int, float, float)`.

`GameEventSink`: `void emit(GameEvent event)`, `NONE`, `safe(GameEventSink)`.
`safe(null)` возвращает no-op, ловит RuntimeException потребителя (не Error),
не меняет симуляцию и не пишет бесконечные сообщения. Backend сам сообщает
свои ошибки один раз. Синхронная доставка; очереди и хранения истории нет.
Все старые конструкторы сохраняются. `setEventSink` только подключает
потребителя, не воспроизводит прошедшее.

События Type:
`WEAPON_FIRE`, `EXPLOSION`, `CRITICAL`,
`ENEMY_HIT`, `ENEMY_DEATH`, `ENEMY_ATTACK`, `BOSS_ARRIVE`,
`BARRICADE_HIT`, `BARRICADE_DESTROY`, `HEAL`,
`PULSE_CAST`, `PULSE_READY`, `ITEM_PLACE`, `ITEM_MERGE`,
`REFRESH`, `LEVEL_UP`, `TRAIT_SELECT`, `TRAIT_CONFIRM`,
`EXPAND_ON`, `EXPAND_OFF`, `EXPAND_RESET`, `EXPAND_CONFIRM`,
`WAVE_START`, `WAVE_COMPLETE`, `RUN_START`, `RUN_END`,
`ACTION_DENIED`, `UI_CLICK`, `UI_BACK`, `UI_SELECT`, `ITEM_PICKUP`,
`STATUS_SLOW`, `STATUS_STUN`, `STATUS_VULNERABLE`, `REFLECT`.

- Weapon subject = ID, value = качество; взрыв один на гранату/снаряд.
- Enemy subject = sprite name (`enemy-melee`, `enemy-ranged`, `boss`).
  HIT — реальная несмертельная потеря float HP; DEATH — только переход >0→0.
  `removeDeadEnemies` не дублирует смерть. Отдельные BOSS_DEATH/ATTACK не нужны.
- Barricade — единственный источник HIT/DESTROY/HEAL; HEAL subject `barricade`.
  Полное/нулевое HP не создаёт фиктивного лечения. Изменение maxHP — не удар.
- `ITEM_MERGE.value` = итоговое качество; возврат в находки = один ITEM_PLACE.
  Вытеснение нескольких предметов — один ITEM_PLACE; no-op move молчит.
  Вложенные takeFind/autoPlace/drop не дублируют события merge/toBackpack.
- `REFRESH.value` = реально списанное золото, 0 для бесплатного.
  LEVEL_UP возникает в RunProgress при фактическом повышении, value = новый уровень.
  B ограничивает громкие одновременные сигналы нескольких уровней.
- RUN_END.value = 1 победа / 0 поражение, один раз при создании результата.
  WAVE_COMPLETE не включает музыку финальной победы.
- Повторный выбор того же трейта не даёт TRAIT_SELECT. Предварительный выбор
  отличается от TRAIT_CONFIRM. `subject` = название, `value` = ordinal редкости
  (BLUE=0, PURPLE=1, GOLD=2).
- Expansion toggle сообщает ON/OFF только при изменении; reset только если
  был preview. Confirm сообщает сам ExpansionController, GameSession не дублирует.
- **Отказами владеет B**: false подтверждённого UI-действия → ACTION_DENIED.
  Проверки can*, getter, hover, stroke-пробы недоступной клетки, addFind,
  discardFinds, draw и блеск молчат.
- STATUS_* — только первое реальное наложение; REFLECT — реальное отражение
  ненулевого урона. Это дополнительные слои с частотным ограничением у B.

A распространяет sink: GameSession → Battle/Inventory/ExpansionController/
RunProgress; Battle → Barricade и все текущие/будущие Enemy. Конструкторы
самостоятельных моделей остаются no-op по умолчанию.
WEAPON_FIRE → CRITICAL/EXPLOSION → damage-события; урон остаётся мгновенным.
Burn не повторяет WEAPON_FIRE. RNG игры не расходуется на аудио.

## Файлы

A: GameEvent, GameEventSink, Battle, GameSession, Enemy, Barricade, Inventory,
ExpansionController, **RunProgress** (добавлены только уведомления уровня).
B: новые `audio/**`, `assets/audio/**`, ShelterPrototype и оба launcher.
C: новые `*Audio*Test.java`, `tools/audio-qa/**`, `design/audio/qa-report.md`.
Sol: документация, инвентаризация, регрессионный запуск и финальная приёмка.
Никаких параллельных правок одного исходника.

## Backend/API для независимых тестов C

Пакет `org.l0vpre.shelter.audio`.

- `MusicCue`: NONE, MENU, PREPARATION, BATTLE, BATTLE_INTENSE, BOSS, VICTORY, DEFEAT.
- `AudioBackend`: `SoundHandle loadSound(String)`, `MusicHandle loadMusic(String)`,
  `boolean isAvailable()`, `void dispose()`. Загрузка может вернуть null/ошибку,
  менеджер обязан продолжить игру. Backend.dispose **не освобождает handles**:
  ими владеет AudioManager.
- `SoundHandle`: **`long play(float volume,float pitch,float pan)`**,
  **`void stop(long id)`**, `void dispose()`. Отрицательный id — отказ запуска.
  Это уточнение Sol к ACK B: нужен настоящий ID отдельного голоса,
  а не stop всех проигрываний ресурса одновременно.
- `MusicHandle`: play(boolean looping), stop(), pause(), resume(),
  setVolume(float), setLooping(boolean), isPlaying(), dispose().
- `AudioSettings`: DEFAULT_MUSIC_VOLUME=0.7f, DEFAULT_SFX_VOLUME=0.8f,
  get/setMusicVolume, get/setSfxVolume, is/setMuted,
  isMusicEnabled, isSfxEnabled. NaN/Infinity/битый тип → безопасное default;
  обычные конечные значения ограничиваются 0..1.
- `AudioSettingsStore(Preferences)`: load(), save(AudioSettings);
  отдельное имя `shelter-prototype-audio`, bestScore не затрагивается.
- `AudioCatalog.bundled()`: allSoundPaths(): List<String>,
  allMusicPaths(): Map<MusicCue,String>, soundPaths(GameEvent): List<String>,
  musicPath(MusicCue): String. Незнакомое событие/путь → пусто/null.
- `AudioManager(AudioBackend,AudioCatalog,AudioSettings[,Random audioRandom])`
  implements GameEventSink. MAX_VOICES=12; emit(GameEvent),
  update(float realDelta,GameSession), playUi(Type), playDenied(String),
  pause(), resume(), dispose(), isAvailable(), getCurrentMusicCue(),
  getActiveVoiceCount(). playUi принимает только UI_CLICK/BACK/SELECT/ITEM_PICKUP.
  Все методы no-op после dispose; dispose идемпотентен.

Каталог может дополнительно хранить duration/priority/gain для ограничения голосов;
не считать каждый звук бесконечным и не прерывать его сразу следующим кадром.
Высота фиксирована 1, темп музыки не зависит от session.speed.
При переходе допустимы только 2 музыкальных голоса; устойчиво — 1.

Ресурсы загружаются в create/
конструкторе, не update/render; update только управляет временем, голосами
и музыкальным состоянием. Потребитель не зависит от звуковой карты.
