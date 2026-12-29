#!/usr/bin/env python3
"""Inventory supplied exports without changing or generating audio."""
import re
import wave
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
BRIEF = (ROOT / "art/AUDIO-BRIEF.md").read_text()
DEFERRED = {
    "currency-gold-gain", "progress-xp-gain", "result-new-record",
    "weapon-reload-light-01", "weapon-reload-heavy-01", "enemy-step-01",
    "ambience-arena-loop",
}
OPTIONAL = {
    "combat-critical-01", "status-slow-apply", "status-stun-apply",
    "status-vulnerable-apply", "hero-pulse-ready",
    "music-battle-intense", "music-boss",
}


def origin(stem):
    if stem.startswith("music-"):
        return "AudioManager: состояние/фаза сеанса"
    if stem.startswith(("weapon-", "explosion-", "combat-", "status-")):
        return "Battle: фактическая атака/статус"
    if stem.startswith(("enemy-", "boss-", "impact-")):
        return "Enemy/Battle: атака, урон, смерть/появление"
    if stem.startswith("barricade-"):
        return "Barricade: потеря HP/первое разрушение"
    if stem.startswith(("hero-", "artifact-")):
        return "GameSession/Battle/Barricade: Pulse/лечение"
    if stem.startswith(("ui-", "inventory-pick")):
        return "ShelterPrototype: подтверждённый ввод"
    if stem.startswith("inventory-expand"):
        return "ExpansionController: изменение preview/Confirm"
    if stem.startswith("inventory-"):
        return "Inventory: успешное размещение/слияние"
    return "GameSession/RunProgress: успешное действие/переход"


rows = []
all_files = []
for title, filename in re.findall(
    r"^###? ([^\n]+)\n(?:(?!^###? ).)*?\*\*Название файла:\*\* `([^`]+)`",
    BRIEF, re.M | re.S,
):
    stem = Path(filename).stem
    directory = ROOT / "music" / (
        "salvation-breakers-music" if filename.endswith(".ogg")
        else "salvation-breakers-sfx"
    )
    pattern = re.sub(r"-01(?=\.)", "-[0-9][0-9]", filename)
    files = sorted(directory.glob(pattern))
    all_files.extend(files)
    requirement = (
        "отложено" if stem in DEFERRED else
        "дополнительное" if stem in OPTIONAL else "обязательное"
    )
    paths = "<br>".join(f"`{p.relative_to(ROOT)}`" for p in files) or "—"
    rows.append(
        f"| {title} | `{stem}` | {paths} | {requirement} | "
        f"{'есть: ' + str(len(files)) if files else 'ОТСУТСТВУЕТ'} | {origin(stem)} |"
    )

bad_wav = []
for path in all_files:
    if path.suffix == ".wav":
        with wave.open(str(path), "rb") as source:
            if (source.getnchannels(), source.getsampwidth(), source.getframerate()) != (1, 2, 48000):
                bad_wav.append(str(path.relative_to(ROOT)))

header = f"""# AUDIO-01: инвентаризация предоставленного аудио

Дата: 07.12.2026. Воспроизвести: `python3 tools/audio-inventory.py`.

До изменений: 159 тестов, 0 failures/errors/skipped.
Команда: `JAVA_HOME=/usr/lib/jvm/java-17-openjdk ANDROID_HOME=/home/viktoria/Android/Sdk GRADLE_USER_HOME=/tmp/shelter-gradle-home ./gradlew --offline :core:test --rerun-tasks -x exportArt`.

Найдено {len(rows)} семейств/треков, {len(all_files)} игровых экспортов.
Все пути ниже — предоставленные исходные экспорты; это наличие, **не заявление об интеграции**.
Мастера `music/salvation-breakers-music/wav-masters/` не нужны runtime.
WAV-проверка mono / PCM16 / 48 kHz: {'OK' if not bad_wav else ', '.join(bad_wav)}.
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
"""
(ROOT / "design/audio/inventory.md").write_text(header + "\n".join(rows) + "\n")
print(f"{len(rows)} families/tracks; {len(all_files)} exports; WAV format exceptions: {len(bad_wav)}")
