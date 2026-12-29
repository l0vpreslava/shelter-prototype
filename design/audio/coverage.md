# Фактическое покрытие аудиокаталога

Сгенерировано из production AudioCatalog, не из перечня файлов.
Наличие mapping не заменяет проверку источника события/воспроизведения.
Проверены все варианты путей; отсутствующий runtime-файл завершает аудит ошибкой.

Длительности всех preload-SFX сверены с WAV: бюджет голоса не короче файла.

| Событие | Subject / value | Семейства | Вариантов |
|---|---|---|---:|
| WEAPON_FIRE | pistol / 1 | weapon-pistol-fire | 3 |
| WEAPON_FIRE | machinegun / 1 | weapon-machinegun-fire | 4 |
| WEAPON_FIRE | bow / 1 | weapon-bow-fire | 2 |
| WEAPON_FIRE | grenade / 1 | weapon-grenade-throw | 2 |
| WEAPON_FIRE | shotgun / 1 | weapon-shotgun-fire | 3 |
| WEAPON_FIRE | assault-rifle / 1 | weapon-assault-rifle-fire | 3 |
| WEAPON_FIRE | grenade-launcher / 1 | weapon-grenade-launcher-fire | 2 |
| WEAPON_FIRE | flamethrower / 1 | weapon-flamethrower-fire | 2 |
| WEAPON_FIRE | sniper / 1 | weapon-sniper-fire | 3 |
| WEAPON_FIRE | laser / 1 | weapon-laser-fire | 2 |
| EXPLOSION | grenade / 1 | explosion-grenade | 3 |
| EXPLOSION | grenade-launcher / 1 | explosion-launcher | 2 |
| CRITICAL |  / 0 | combat-critical | 2 |
| ENEMY_HIT | enemy-melee / 100 | impact-soft | 4 |
| ENEMY_HIT | enemy-ranged / 100 | impact-metal | 3 |
| ENEMY_HIT | boss / 100 | boss-hurt | 2 |
| ENEMY_DEATH | enemy-melee / 100 | enemy-melee-death | 3 |
| ENEMY_DEATH | enemy-ranged / 100 | enemy-ranged-death | 3 |
| ENEMY_DEATH | boss / 100 | boss-death | 1 |
| ENEMY_ATTACK | enemy-melee / 100 | enemy-melee-attack | 2 |
| ENEMY_ATTACK | enemy-ranged / 100 | enemy-ranged-fire | 3 |
| ENEMY_ATTACK | boss / 100 | boss-attack | 2 |
| BOSS_ARRIVE |  / 0 | boss-arrive | 1 |
| BARRICADE_HIT |  / 0 | barricade-hit | 4 |
| BARRICADE_DESTROY |  / 0 | barricade-destroy | 1 |
| HEAL |  / 0 | artifact-toolbox-heal | 1 |
| PULSE_CAST |  / 0 | hero-pulse-cast | 1 |
| PULSE_READY |  / 0 | hero-pulse-ready | 1 |
| ITEM_PLACE |  / 0 | inventory-place | 3 |
| ITEM_MERGE | pistol / 2 | inventory-merge-blue | 1 |
| ITEM_MERGE | pistol / 3 | inventory-merge-purple | 1 |
| ITEM_MERGE | pistol / 4 | inventory-merge-gold | 1 |
| REFRESH |  / 0 | shop-refresh | 1 |
| REFRESH |  / 1000 | shop-refresh, currency-gold-spend | 2 |
| LEVEL_UP |  / 0 | progress-level-up | 1 |
| TRAIT_SELECT |  / 0 | ui-select | 1 |
| TRAIT_CONFIRM |  / 0 | progress-trait-confirm | 1 |
| EXPAND_ON |  / 0 | inventory-expand-cell-on | 1 |
| EXPAND_OFF |  / 0 | inventory-expand-cell-off | 1 |
| EXPAND_RESET |  / 0 | inventory-expand-reset | 1 |
| EXPAND_CONFIRM |  / 0 | inventory-expand-confirm | 1 |
| WAVE_START |  / 0 | wave-start | 1 |
| WAVE_COMPLETE |  / 0 | wave-complete | 1 |
| RUN_START |  / 0 |  | 0 |
| RUN_END |  / 0 |  | 0 |
| ACTION_DENIED |  / 0 | ui-denied | 1 |
| UI_CLICK |  / 0 | ui-click | 1 |
| UI_BACK |  / 0 | ui-back | 1 |
| UI_SELECT |  / 0 | ui-select | 1 |
| ITEM_PICKUP |  / 0 | inventory-pick-up | 2 |
| STATUS_SLOW |  / 0 | status-slow-apply | 1 |
| STATUS_STUN |  / 0 | status-stun-apply | 1 |
| STATUS_VULNERABLE |  / 0 | status-vulnerable-apply | 1 |
| REFLECT |  / 0 | impact-metal | 3 |

## Музыка

| Состояние | Файл |
|---|---|
| MENU | `audio/music/music-menu.ogg` |
| PREPARATION | `audio/music/music-preparation.ogg` |
| BATTLE | `audio/music/music-battle-main.ogg` |
| BATTLE_INTENSE | `audio/music/music-battle-intense.ogg` |
| BOSS | `audio/music/music-boss.ogg` |
| VICTORY | `audio/music/music-victory.ogg` |
| DEFEAT | `audio/music/music-defeat.ogg` |

Выбираемых SFX-семейств: 50, файлов: 90. В preload-каталоге: 95. Музыки: 7.

## Загружаются, но не выбираются текущими событиями

- `audio/sfx/impact-bolt-01.wav` — запись имеется, подключённой не объявляется.
- `audio/sfx/impact-bolt-02.wav` — запись имеется, подключённой не объявляется.
- `audio/sfx/enemy-hurt-01.wav` — запись имеется, подключённой не объявляется.
- `audio/sfx/enemy-hurt-02.wav` — запись имеется, подключённой не объявляется.
- `audio/sfx/enemy-hurt-03.wav` — запись имеется, подключённой не объявляется.

## Явно отложено

Перезарядки light/heavy, шаги толпы, ambience, отдельные gold/XP gain,
new-record: упакованные авторские экспорты сохранены, runtime mapping отсутствует.
impact-bolt требует достоверного источника попадания; enemy-hurt — отдельной
политики значимого урона/прослушивания. Общие попадания и boss-hurt работают.
