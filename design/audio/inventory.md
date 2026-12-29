# AUDIO-01: инвентаризация предоставленного аудио

Дата: 07.12.2026. Воспроизвести: `python3 tools/audio-inventory.py`.

До изменений: 159 тестов, 0 failures/errors/skipped.
Команда: `JAVA_HOME=/usr/lib/jvm/java-17-openjdk ANDROID_HOME=/home/viktoria/Android/Sdk GRADLE_USER_HOME=/tmp/shelter-gradle-home ./gradlew --offline :core:test --rerun-tasks -x exportArt`.

Найдено 66 семейств/треков, 114 игровых экспортов.
Все пути ниже — предоставленные исходные экспорты; это наличие, **не заявление об интеграции**.
Мастера `music/salvation-breakers-music/wav-masters/` не нужны runtime.
WAV-проверка mono / PCM16 / 48 kHz: OK.
Качество микса, тембр и бесшовность требуют прослушивания человеком.

Обязательный первый набор: 10 атак, 2 взрыва, попадания, атаки/смерти врагов,
босс, баррикада, Pulse, лечение, подтверждённый UI/инвентарь/магазин/прогресс,
5 основных музыкальных состояний. Дополнительные статусы/крит/готовность
подключаются только к настоящим событиям; intense/boss при наличии подключаются.
Шаги толпы, будущие перезарядки, отдельные gold/XP/new-record и ambience отложены,
даже если файлы предоставлены: без постоянного дополнительного шума.

Границы: текущие механики, формы, шкалы урона/XP/золота, баланс и плитка пола
**192 игровых единицы** сохраняются. Рисунки и лабораторные вне этапа.
До начала сохранён снимок исходников в `/tmp/opencode/audio-baseline-<session>.tar.gz`;
незакоммиченные изменения пользователя не сбрасываются.

| Событие/семейство брифа | Имя | Предоставленные файлы/варианты | Обязательность | Наличие | Место возникновения |
|---|---|---|---|---|---|
| 01. Пистолет | `weapon-pistol-fire-01` | `music/salvation-breakers-sfx/weapon-pistol-fire-01.wav`<br>`music/salvation-breakers-sfx/weapon-pistol-fire-02.wav`<br>`music/salvation-breakers-sfx/weapon-pistol-fire-03.wav` | обязательное | есть: 3 | Battle: фактическая атака/статус |
| 02. Пулемёт: одна пуля очереди | `weapon-machinegun-fire-01` | `music/salvation-breakers-sfx/weapon-machinegun-fire-01.wav`<br>`music/salvation-breakers-sfx/weapon-machinegun-fire-02.wav`<br>`music/salvation-breakers-sfx/weapon-machinegun-fire-03.wav`<br>`music/salvation-breakers-sfx/weapon-machinegun-fire-04.wav` | обязательное | есть: 4 | Battle: фактическая атака/статус |
| 03. Арбалет | `weapon-bow-fire-01` | `music/salvation-breakers-sfx/weapon-bow-fire-01.wav`<br>`music/salvation-breakers-sfx/weapon-bow-fire-02.wav` | обязательное | есть: 2 | Battle: фактическая атака/статус |
| 04. Бросок гранаты | `weapon-grenade-throw-01` | `music/salvation-breakers-sfx/weapon-grenade-throw-01.wav`<br>`music/salvation-breakers-sfx/weapon-grenade-throw-02.wav` | обязательное | есть: 2 | Battle: фактическая атака/статус |
| 05. Дробовик | `weapon-shotgun-fire-01` | `music/salvation-breakers-sfx/weapon-shotgun-fire-01.wav`<br>`music/salvation-breakers-sfx/weapon-shotgun-fire-02.wav`<br>`music/salvation-breakers-sfx/weapon-shotgun-fire-03.wav` | обязательное | есть: 3 | Battle: фактическая атака/статус |
| 06. Штурмовая винтовка | `weapon-assault-rifle-fire-01` | `music/salvation-breakers-sfx/weapon-assault-rifle-fire-01.wav`<br>`music/salvation-breakers-sfx/weapon-assault-rifle-fire-02.wav`<br>`music/salvation-breakers-sfx/weapon-assault-rifle-fire-03.wav` | обязательное | есть: 3 | Battle: фактическая атака/статус |
| 07. Выстрел гранатомёта | `weapon-grenade-launcher-fire-01` | `music/salvation-breakers-sfx/weapon-grenade-launcher-fire-01.wav`<br>`music/salvation-breakers-sfx/weapon-grenade-launcher-fire-02.wav` | обязательное | есть: 2 | Battle: фактическая атака/статус |
| 08. Огнемёт | `weapon-flamethrower-fire-01` | `music/salvation-breakers-sfx/weapon-flamethrower-fire-01.wav`<br>`music/salvation-breakers-sfx/weapon-flamethrower-fire-02.wav` | обязательное | есть: 2 | Battle: фактическая атака/статус |
| 09. Снайперская винтовка | `weapon-sniper-fire-01` | `music/salvation-breakers-sfx/weapon-sniper-fire-01.wav`<br>`music/salvation-breakers-sfx/weapon-sniper-fire-02.wav`<br>`music/salvation-breakers-sfx/weapon-sniper-fire-03.wav` | обязательное | есть: 3 | Battle: фактическая атака/статус |
| 10. Лазерная пушка | `weapon-laser-fire-01` | `music/salvation-breakers-sfx/weapon-laser-fire-01.wav`<br>`music/salvation-breakers-sfx/weapon-laser-fire-02.wav` | обязательное | есть: 2 | Battle: фактическая атака/статус |
| 11. Попадание в мягкую цель | `impact-soft-01` | `music/salvation-breakers-sfx/impact-soft-01.wav`<br>`music/salvation-breakers-sfx/impact-soft-02.wav`<br>`music/salvation-breakers-sfx/impact-soft-03.wav`<br>`music/salvation-breakers-sfx/impact-soft-04.wav` | обязательное | есть: 4 | Enemy/Battle: атака, урон, смерть/появление |
| 12. Попадание в металл | `impact-metal-01` | `music/salvation-breakers-sfx/impact-metal-01.wav`<br>`music/salvation-breakers-sfx/impact-metal-02.wav`<br>`music/salvation-breakers-sfx/impact-metal-03.wav` | обязательное | есть: 3 | Enemy/Battle: атака, урон, смерть/появление |
| 13. Попадание болта | `impact-bolt-01` | `music/salvation-breakers-sfx/impact-bolt-01.wav`<br>`music/salvation-breakers-sfx/impact-bolt-02.wav` | обязательное | есть: 2 | Enemy/Battle: атака, урон, смерть/появление |
| 14. Взрыв гранаты | `explosion-grenade-01` | `music/salvation-breakers-sfx/explosion-grenade-01.wav`<br>`music/salvation-breakers-sfx/explosion-grenade-02.wav`<br>`music/salvation-breakers-sfx/explosion-grenade-03.wav` | обязательное | есть: 3 | Battle: фактическая атака/статус |
| 15. Взрыв снаряда гранатомёта | `explosion-launcher-01` | `music/salvation-breakers-sfx/explosion-launcher-01.wav`<br>`music/salvation-breakers-sfx/explosion-launcher-02.wav` | обязательное | есть: 2 | Battle: фактическая атака/статус |
| 16. Акцент критического попадания | `combat-critical-01` | `music/salvation-breakers-sfx/combat-critical-01.wav`<br>`music/salvation-breakers-sfx/combat-critical-02.wav` | дополнительное | есть: 2 | Battle: фактическая атака/статус |
| 17. Наложение замедления | `status-slow-apply` | `music/salvation-breakers-sfx/status-slow-apply.wav` | дополнительное | есть: 1 | Battle: фактическая атака/статус |
| 18. Наложение оглушения | `status-stun-apply` | `music/salvation-breakers-sfx/status-stun-apply.wav` | дополнительное | есть: 1 | Battle: фактическая атака/статус |
| 19. Наложение уязвимости | `status-vulnerable-apply` | `music/salvation-breakers-sfx/status-vulnerable-apply.wav` | дополнительное | есть: 1 | Battle: фактическая атака/статус |
| 20. Атака ближнего врага | `enemy-melee-attack-01` | `music/salvation-breakers-sfx/enemy-melee-attack-01.wav`<br>`music/salvation-breakers-sfx/enemy-melee-attack-02.wav` | обязательное | есть: 2 | Enemy/Battle: атака, урон, смерть/появление |
| 21. Выстрел вражеского стрелка | `enemy-ranged-fire-01` | `music/salvation-breakers-sfx/enemy-ranged-fire-01.wav`<br>`music/salvation-breakers-sfx/enemy-ranged-fire-02.wav`<br>`music/salvation-breakers-sfx/enemy-ranged-fire-03.wav` | обязательное | есть: 3 | Enemy/Battle: атака, урон, смерть/появление |
| 22. Реакция обычного врага на урон | `enemy-hurt-01` | `music/salvation-breakers-sfx/enemy-hurt-01.wav`<br>`music/salvation-breakers-sfx/enemy-hurt-02.wav`<br>`music/salvation-breakers-sfx/enemy-hurt-03.wav` | обязательное | есть: 3 | Enemy/Battle: атака, урон, смерть/появление |
| 23. Смерть ближнего врага | `enemy-melee-death-01` | `music/salvation-breakers-sfx/enemy-melee-death-01.wav`<br>`music/salvation-breakers-sfx/enemy-melee-death-02.wav`<br>`music/salvation-breakers-sfx/enemy-melee-death-03.wav` | обязательное | есть: 3 | Enemy/Battle: атака, урон, смерть/появление |
| 24. Смерть стрелка | `enemy-ranged-death-01` | `music/salvation-breakers-sfx/enemy-ranged-death-01.wav`<br>`music/salvation-breakers-sfx/enemy-ranged-death-02.wav`<br>`music/salvation-breakers-sfx/enemy-ranged-death-03.wav` | обязательное | есть: 3 | Enemy/Battle: атака, урон, смерть/появление |
| 25. Появление босса | `boss-arrive` | `music/salvation-breakers-sfx/boss-arrive.wav` | обязательное | есть: 1 | Enemy/Battle: атака, урон, смерть/появление |
| 26. Атака босса | `boss-attack-01` | `music/salvation-breakers-sfx/boss-attack-01.wav`<br>`music/salvation-breakers-sfx/boss-attack-02.wav` | обязательное | есть: 2 | Enemy/Battle: атака, урон, смерть/появление |
| 27. Реакция босса на урон | `boss-hurt-01` | `music/salvation-breakers-sfx/boss-hurt-01.wav`<br>`music/salvation-breakers-sfx/boss-hurt-02.wav` | обязательное | есть: 2 | Enemy/Battle: атака, урон, смерть/появление |
| 28. Смерть босса | `boss-death` | `music/salvation-breakers-sfx/boss-death.wav` | обязательное | есть: 1 | Enemy/Battle: атака, урон, смерть/появление |
| 29. Удар по баррикаде | `barricade-hit-01` | `music/salvation-breakers-sfx/barricade-hit-01.wav`<br>`music/salvation-breakers-sfx/barricade-hit-02.wav`<br>`music/salvation-breakers-sfx/barricade-hit-03.wav`<br>`music/salvation-breakers-sfx/barricade-hit-04.wav` | обязательное | есть: 4 | Barricade: потеря HP/первое разрушение |
| 30. Разрушение баррикады | `barricade-destroy` | `music/salvation-breakers-sfx/barricade-destroy.wav` | обязательное | есть: 1 | Barricade: потеря HP/первое разрушение |
| 31. Способность Pulse | `hero-pulse-cast` | `music/salvation-breakers-sfx/hero-pulse-cast.wav` | обязательное | есть: 1 | GameSession/Battle/Barricade: Pulse/лечение |
| 32. Готовность Pulse | `hero-pulse-ready` | `music/salvation-breakers-sfx/hero-pulse-ready.wav` | дополнительное | есть: 1 | GameSession/Battle/Barricade: Pulse/лечение |
| 33. Лечение инструментами | `artifact-toolbox-heal` | `music/salvation-breakers-sfx/artifact-toolbox-heal.wav` | обязательное | есть: 1 | GameSession/Battle/Barricade: Pulse/лечение |
| 34. Обычная кнопка | `ui-click` | `music/salvation-breakers-sfx/ui-click.wav` | обязательное | есть: 1 | ShelterPrototype: подтверждённый ввод |
| 35. Возврат и закрытие | `ui-back` | `music/salvation-breakers-sfx/ui-back.wav` | обязательное | есть: 1 | ShelterPrototype: подтверждённый ввод |
| 36. Выбор карточки | `ui-select` | `music/salvation-breakers-sfx/ui-select.wav` | обязательное | есть: 1 | ShelterPrototype: подтверждённый ввод |
| 37. Взять предмет для переноса | `inventory-pick-up-01` | `music/salvation-breakers-sfx/inventory-pick-up-01.wav`<br>`music/salvation-breakers-sfx/inventory-pick-up-02.wav` | обязательное | есть: 2 | ShelterPrototype: подтверждённый ввод |
| 38. Поставить предмет | `inventory-place-01` | `music/salvation-breakers-sfx/inventory-place-01.wav`<br>`music/salvation-breakers-sfx/inventory-place-02.wav`<br>`music/salvation-breakers-sfx/inventory-place-03.wav` | обязательное | есть: 3 | Inventory: успешное размещение/слияние |
| 39. Недопустимое действие | `ui-denied` | `music/salvation-breakers-sfx/ui-denied.wav` | обязательное | есть: 1 | ShelterPrototype: подтверждённый ввод |
| 40. Слияние в синее | `inventory-merge-blue` | `music/salvation-breakers-sfx/inventory-merge-blue.wav` | обязательное | есть: 1 | Inventory: успешное размещение/слияние |
| 41. Слияние в фиолетовое | `inventory-merge-purple` | `music/salvation-breakers-sfx/inventory-merge-purple.wav` | обязательное | есть: 1 | Inventory: успешное размещение/слияние |
| 42. Слияние в золотое | `inventory-merge-gold` | `music/salvation-breakers-sfx/inventory-merge-gold.wav` | обязательное | есть: 1 | Inventory: успешное размещение/слияние |
| 43. Обновление находок | `shop-refresh` | `music/salvation-breakers-sfx/shop-refresh.wav` | обязательное | есть: 1 | GameSession/RunProgress: успешное действие/переход |
| 44. Трата золота | `currency-gold-spend` | `music/salvation-breakers-sfx/currency-gold-spend.wav` | обязательное | есть: 1 | GameSession/RunProgress: успешное действие/переход |
| 45. Получение золота — дополнительный слой | `currency-gold-gain` | `music/salvation-breakers-sfx/currency-gold-gain.wav` | отложено | есть: 1 | GameSession/RunProgress: успешное действие/переход |
| 46. Получение опыта — дополнительный слой | `progress-xp-gain` | `music/salvation-breakers-sfx/progress-xp-gain.wav` | отложено | есть: 1 | GameSession/RunProgress: успешное действие/переход |
| 47. Повышение уровня | `progress-level-up` | `music/salvation-breakers-sfx/progress-level-up.wav` | обязательное | есть: 1 | GameSession/RunProgress: успешное действие/переход |
| 48. Подтверждение трейта | `progress-trait-confirm` | `music/salvation-breakers-sfx/progress-trait-confirm.wav` | обязательное | есть: 1 | GameSession/RunProgress: успешное действие/переход |
| 49. Выбрать клетку расширения | `inventory-expand-cell-on` | `music/salvation-breakers-sfx/inventory-expand-cell-on.wav` | обязательное | есть: 1 | ExpansionController: изменение preview/Confirm |
| 50. Снять выбор клетки | `inventory-expand-cell-off` | `music/salvation-breakers-sfx/inventory-expand-cell-off.wav` | обязательное | есть: 1 | ExpansionController: изменение preview/Confirm |
| 51. Сброс выбора расширения | `inventory-expand-reset` | `music/salvation-breakers-sfx/inventory-expand-reset.wav` | обязательное | есть: 1 | ExpansionController: изменение preview/Confirm |
| 52. Подтверждение расширения | `inventory-expand-confirm` | `music/salvation-breakers-sfx/inventory-expand-confirm.wav` | обязательное | есть: 1 | ExpansionController: изменение preview/Confirm |
| 53. Начало волны | `wave-start` | `music/salvation-breakers-sfx/wave-start.wav` | обязательное | есть: 1 | GameSession/RunProgress: успешное действие/переход |
| 54. Завершение волны | `wave-complete` | `music/salvation-breakers-sfx/wave-complete.wav` | обязательное | есть: 1 | GameSession/RunProgress: успешное действие/переход |
| 55. Новый рекорд | `result-new-record` | `music/salvation-breakers-sfx/result-new-record.wav` | отложено | есть: 1 | GameSession/RunProgress: успешное действие/переход |
| 56. Механика лёгкой перезарядки | `weapon-reload-light-01` | `music/salvation-breakers-sfx/weapon-reload-light-01.wav`<br>`music/salvation-breakers-sfx/weapon-reload-light-02.wav` | отложено | есть: 2 | Battle: фактическая атака/статус |
| 57. Механика тяжёлой перезарядки | `weapon-reload-heavy-01` | `music/salvation-breakers-sfx/weapon-reload-heavy-01.wav`<br>`music/salvation-breakers-sfx/weapon-reload-heavy-02.wav` | отложено | есть: 2 | Battle: фактическая атака/статус |
| 58. Шаг обычного врага | `enemy-step-01` | `music/salvation-breakers-sfx/enemy-step-01.wav`<br>`music/salvation-breakers-sfx/enemy-step-02.wav`<br>`music/salvation-breakers-sfx/enemy-step-03.wav`<br>`music/salvation-breakers-sfx/enemy-step-04.wav` | отложено | есть: 4 | Enemy/Battle: атака, урон, смерть/появление |
| 59. Фоновая атмосфера арены | `ambience-arena-loop` | `music/salvation-breakers-sfx/ambience-arena-loop.wav` | отложено | есть: 1 | GameSession/RunProgress: успешное действие/переход |
| 01. Меню | `music-menu` | `music/salvation-breakers-music/music-menu.ogg` | обязательное | есть: 1 | AudioManager: состояние/фаза сеанса |
| 02. Подготовка, магазин и расширение | `music-preparation` | `music/salvation-breakers-music/music-preparation.ogg` | обязательное | есть: 1 | AudioManager: состояние/фаза сеанса |
| 03. Основной бой | `music-battle-main` | `music/salvation-breakers-music/music-battle-main.ogg` | обязательное | есть: 1 | AudioManager: состояние/фаза сеанса |
| 04. Поздний напряжённый бой | `music-battle-intense` | `music/salvation-breakers-music/music-battle-intense.ogg` | дополнительное | есть: 1 | AudioManager: состояние/фаза сеанса |
| 05. Бой с боссом | `music-boss` | `music/salvation-breakers-music/music-boss.ogg` | дополнительное | есть: 1 | AudioManager: состояние/фаза сеанса |
| 06. Победа в забеге | `music-victory` | `music/salvation-breakers-music/music-victory.ogg` | обязательное | есть: 1 | AudioManager: состояние/фаза сеанса |
| 07. Поражение в забеге | `music-defeat` | `music/salvation-breakers-music/music-defeat.ogg` | обязательное | есть: 1 | AudioManager: состояние/фаза сеанса |
