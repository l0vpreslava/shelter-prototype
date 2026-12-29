# Классы игры Shelter

Снимок исходников на 07.12.2026. Все перечисленные Java-типы находятся в пакете `org.l0vpre.shelter`. Диаграммы показывают выбранные поля и операции, а не полный состав классов. Обозначения `control` и `entity` — аналитические роли для описания проекта, не Java-аннотации. `+` — public, `−` — private. `List` и `ArrayList` относятся к `java.util`.

## Основные классы

- **GameSession** управляет состоянием и переходами забега. Поля: `state: State`, ссылки `battle: Battle`, `wave: WaveController`, `inventory: Inventory`, `progress: RunProgress`, `supply: SupplyController`. Операции: `startWave(): boolean`, `update(float delta, float spawnY): void`, `getProgress(): RunProgress`, `getBackpack(): Backpack`. До начала игры ссылки на объекты забега могут быть `null`.
- **WaveController** управляет появлением противников и окончанием волны. Поля: `battle: Battle`, `waveNumber: int`, `spawned: int`, `spawnTimer: float`. Операции: `update(float delta, float spawnY): void`, `getRemainingSpawns(): int`, `isComplete(): boolean`.
- **Battle** обрабатывает бой, атаки и список противников. Поле `enemies: ArrayList<Enemy>`; операции `update(float delta): void` и `getDamage(ItemInstance item): float`.
- **Inventory** управляет находками, размещением и слиянием. Поля `backpack: Backpack`, `finds: ArrayList<ItemInstance>`; операции `getFinds(): List<ItemInstance>`, `canMerge(ItemInstance source, ItemInstance target): boolean`, `merge(ItemInstance source, ItemInstance target): boolean`, `toBackpack(ItemInstance item, int row, int column): boolean`.
- **Backpack** хранит сетку и размещения. Поля `open: boolean[][]`, `placements: ArrayList<Placement>`; операции `getPlacements(): List<Placement>`, `canPlace(ItemInstance item, int row, int column): boolean`, `itemAt(int row, int column): ItemInstance`, `getWeaponCount(): int`.
- **Placement** — Java `record`, объединяющий предмет и координаты. Компоненты: `item: ItemInstance`, `row: int`, `column: int`; одноимённые методы доступа создаются для record.
- **ItemInstance** представляет конкретный предмет. Поля `definition: ItemDefinition`, `quality: int`; операции `getDefinition(): ItemDefinition`, `getQuality(): int`.
- **ItemDefinition** описывает вид предмета, форму и атаку. Поля `id: String`, `name: String`, `cells: List<Cell>`, `weapon: boolean`, `damage: float`, `interval: float`, `range: float`, `attack: AttackBehavior`; операции `getId(): String`, `getCells(): List<Cell>`, `getAttack(): AttackBehavior`, `getDamage(): float`.
- **RunProgress** хранит прогресс забега. Поля `level: int`, `xp: double`, `gold: int`, `goldSpent: int`; операции `getLevel(): int`, `getXp(): double`, `spendGold(int amount): boolean`, `applyTrait(TraitOffer offer): void`, `damageMultiplier(AttackCategory category): float`.
- **SupplyController** создаёт находки. Поле `random: Random`; операция `addFinds(Inventory inventory): void`.
- **Barricade** хранит здоровье защиты. Поля `hp: int`, `maxHp: int`, `baseMaxHp: int`; операции `getHp(): int`, `takeDamage(int damage): void`, `heal(int amount): void`.
- **Enemy** — абстрактный противник. Поля `x: float`, `y: float`, `hp: float`, `speed: float`; операции `update(float delta, float stopY): void`, `attack(float delta, float stopY, Barricade barricade): void`, `takeDamage(float damage): void`; абстрактные `getStopY(float barricadeStopY): float` и `getAttackInterval(): float`.
- **AttackBehavior** — интерфейс поведения оружия. Операции `attack(Enemy target, List<Enemy> enemies, float damage, float originX, float originY, float range): void`, `getEffectRadius(): float`, `getCategory(): AttackCategory`.

## Наследование и стратегии

`MeleeEnemy` и `RangedEnemy` наследуют `Enemy`; `BossEnemy` наследует `MeleeEnemy`. `SingleAttack`, `AreaAttack`, `PierceAttack` и `ConeAttack` реализуют `AttackBehavior`. `AreaAttack` хранит `radius: float`, `PierceAttack` определяет константу `STRIP_WIDTH: float`, `ConeAttack` — `width: float` и `category: AttackCategory`.

Закрашенный ромб означает композицию: `Inventory` создаёт собственный `Backpack`, а `Backpack` хранит записи `Placement`. Ассоциации показывают ссылки и коллекции; предмет может перемещаться между находками и рюкзаком, поэтому связь с `ItemInstance` не представлена композицией. Кратность `0..1` у объектов сессии учитывает состояние до начала забега. Параметры, записанные как `...` на компактной диаграмме, полностью приведены в описании интерфейса выше.
