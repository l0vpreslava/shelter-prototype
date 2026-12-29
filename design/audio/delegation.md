# Исполнители аудио — 07.12.2026

Руководитель: Sol. Выбранная модель исполнителей:
**`opencode-go/deepseek-v4.1-flash`**, DeepSeek V4.1 Flash 1017.

Доступность проверена штатным `opencode.models` (provider `opencode-go`,
OpenCode Go). В каталоге также есть бесплатный вариант другого provider
`opencode/deepseek-v4.1-flash-free`; он **не использован**.
Установленный CLI: `opencode v2.4.4`; `opencode run --help` подтверждает
параметр `--model provider/model#variant`. Для этой работы запуск выполнен
не придуманным API или shell-обходом, а штатным инструментом `subagent`
с явным `model: "opencode-go/deepseek-v4.1-flash"`.
Тариф, конфигурация авторизации и ключи не менялись.

| Исполнитель | Сессия | Исключительное владение |
|---|---|---|
| A | `ses_db0fa2fadffeBqADk9s6yXy30S` | `Battle`, `GameSession`, `Enemy`, `Barricade`, `Inventory`, `ExpansionController`, `RunProgress`, новые `GameEvent`/`GameEventSink` |
| B | `ses_db0f9f54cffeG1qHvdT4qubeZe` | новые `audio/**`, `assets/audio/**`, `ShelterPrototype`, `Lwjgl3Launcher`, `AndroidLauncher` |
| C | `ses_db0f8d182ffedc56JCilspk014` | новые `*Audio*Test.java`, `tools/audio-qa/**`, `design/audio/qa-report.md` |
| Sol | текущая | планы, README/QA, таблица наличия, `tools/audio-inventory.py`, `tools/audio-regression.py`, приёмка |

Незакоммиченные исходники — пользовательская база, не мусор для сброса.
Сборки запускаются с `-x exportArt`, чтобы проверка Java/аудио не экспортировала
и не перезаписывала пользовательские рисунки. APK/установка/ADB не выполняются.

Порядок: AUDIO-01 → A/B согласуют события и API без правок → фиксация
контракта → параллельная реализация A/B, подготовка C → независимые тесты,
desktop и упаковка → повтор Sol и Android-компиляция → обновление статусов.
