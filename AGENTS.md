# Tunneljet — заметки для агентов и разработчиков

Кратко: что важно знать перед изменениями в проекте.

## Дизайн (зафиксирован)

- Стиль проекта: **Neon Cyberpunk v1.0 (locked)** — см. `docs/DESIGN_SYSTEM.md`.
- Канонические токены: `app/src/main/java/com/amurcanov/tgwsproxy/ui/Theme.kt` (`object Neon`, `NeonTypography`), для веба/макетов — `design/neon-tokens.css` и `design/tokens.json`.
- Не менять палитру, срезы углов (top-end + bottom-start), типографику (Display Black + Monospace) и правила анимации (фон статичен, анимирован только курсор; переходы 200–300 мс) без явного запроса пользователя.
- Новые экраны/диалоги/иконки делать в том же стиле; макеты и превью — `design/` (HTML → PNG через Chrome headless).

## Бренд и личное клеймо

- Личный логотип автора — **только F1 · MZ-7** (`brand/personal/`, канон NeonLab `BRAND.md`; Android-вектор `app/src/main/res/drawable/ic_f1_mz7.xml`). Ставится в шапке экрана и в «О программе» рядом с подписью `ARTUR0VI4 // JAMURAI`.
- Устаревшие личные знаки (A4-печать, J-клинок, «искра»/сигил, комбо-штамп) не используются.
- Иконка приложения Tunneljet — собственная неоновая: кольцо-портал + бумажный самолётик с глитч-слоями (`ic_launcher_bg/fg/mono`, `ic_notification`, `brand/icon-512-*.png`, `design/icon-neon-preview.png`). Правило иконок NeonLab (гептагон + MZ 0x7BE) к Tunneljet не применяем — по решению автора (v1.1.3 откатил v1.1.2).
- Три стиля NeonLab (Агит-блок, Блок MZ → Знамя) — это концепты NeonLab, в Tunneljet не внедрены и в репозитории/README не публикуются; здесь только **Neon Cyberpunk**.

## Приложение

- Один экран: «Запустить прокси» / «Остановить», «Применить в Telegram», «О программе», «Спасибо». Настройки, логи, плитки и лишние экраны не добавлять без запроса.
- Фиксированные параметры: `127.0.0.1:1443`, пул 4, CF-proxy включён, авто-выбор DC (`ProxyController`).
- Транспорт по умолчанию как в v1.0.6: `DISABLE_SECURE = true` (HTTP:80 до CF-доменов). Не включать TLS по умолчанию — это ломало подключение в мобильных сетях с DPI. TLS-режим — только опцией `SetDisableSecure(0)`.
- После изменения Rust-кода пересобрать `.so` под `arm64-v8a` и `armeabi-v7a` и положить в `app/src/main/jniLibs/` (файлы отслеживаются в git).

## Сборка и подпись

- Версия задаётся в `app/build.gradle.kts` (`versionName` / `versionCode`) и `Cargo.toml`.
- `build_so.bat` — Rust-ядро; `build_apk.bat` — APK (universal/arm64/arm32) в `app/release/`.
- Подпись: `release.keystore` в корне + `local.properties` (`KEYSTORE_FILE=../release.keystore`, пароли). Оба файла в `.gitignore` — **никогда не коммитить и не выводить пароли в документацию**. Резервная копия ключа — вне репозитория (`Tunneljet-KEYS-BACKUP`).
- Текущий ключ (v1.1.1+): SHA-256 `08fa9ecc1861d3809f7f762466747d45368b62a647e2c6024715a9eba3cfe903`. Все будущие релизы подписывать только им.
- Релизные APK и `SHA256SUMS` складывать в `release/v<версия>/`; старые APK и заметки — в `Архив/` (gitignored).

## Правила репозитория

- В публичный репозиторий не попадают: `release.keystore`, `local.properties`, `README-KEY.txt`, `Архив/`, APK, временные заметки с паролями.
- Документация: `README.md`, `FORK.md`, `docs/RU/Release-v<версия>.md`.
- История коммитов — осмысленные сообщения; при изменении дизайн-токенов обновлять `docs/DESIGN_SYSTEM.md` и `design/tokens.json`/`neon-tokens.css`.
