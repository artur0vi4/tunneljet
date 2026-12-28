# Tunneljet

![Tunneljet — Neon Cyberpunk](brand/social-preview.png)

**Tunneljet** — локальный **MTProto-прокси для Telegram** на Android: один экран, две кнопки, никаких настроек.

Приложение перенаправляет трафик Telegram через защищённые WebSocket-соединения (WSS через Cloudflare или напрямую к веб-релеям Telegram). Под капотом — нативное ядро на Rust и интерфейс на Kotlin / Jetpack Compose.

> Это форк [amurcanov/tg-ws-proxy-android](https://github.com/amurcanov/tg-ws-proxy-android) (ветка `main`, коммит `540e588`), переработанный в **Tunneljet**: собственное имя, иконка и `applicationId`. Что именно изменено относительно оригинала — в [FORK.md](FORK.md).

---

## Что умеет приложение

В v1.1.2 сознательно оставлен только минимум:

- **Запуск прокси** одной большой кнопкой (`127.0.0.1:1443`, секрет создаётся автоматически).
- **«Применить в Telegram»** — открывает ссылку прокси в установленном Telegram-клиенте (обычный Telegram, AyuGram, Plus Messenger, Nekogram и другие поддерживаемые форки). Если клиентов несколько — покажет выбор.
- **«О программе»** — короткая справка и ссылка на репозиторий.
- **«Спасибо»** — ссылка на [Funding.md](docs/RU/Funding.md).
- Проверка обновлений — автоматически, не чаще раза в сутки; при выходе новой версии появится диалог.

Убрано всё лишнее: вкладки, экраны настроек, лог-вьюер, плитка Quick Settings, автозапуск, выбор тем и палитр, ручной ввод DC-адресов. Маршрут, порт, пул соединений и CF-домены зафиксированы в коде.

## Бренд и стили

Tunneljet оформлен в стиле **01 · Neon Cyberpunk** из бренд-системы **NeonLab** (она же знает два альтернативных стиля — «Агит-блок» и «Блок MZ → Знамя»; в приложении реализован базовый неон, остальные — концепты для оформления).

| Личное клеймо автора · **F1 · MZ-7** | Иконка программы по единому правилу NeonLab |
| --- | --- |
| <img src="brand/personal/preview.png" width="440" alt="F1 · MZ-7"> | <img src="design/app-icon-preview.png" width="440" alt="Tunneljet app icon"> |

- **F1 · MZ-7** — гептагон (7 углов), `MZ`, чёрточка, `0x7BE` (1982₁₀), наклон −6°. Живёт в шапке экрана и в «О программе» рядом с подписью `ARTUR0VI4 // JAMURAI`; исходники — [`brand/personal/`](brand/personal/).
- **Иконка программы** — гептагон с неоновым градиентом + ассоциация «туннель-портал с бумажным самолётиком» + чёрточка + `MZ 0x7BE` (вектор, без шрифтов); малая версия 16–32 px — гептагон + ассоциация. Исходник — [`design/app-icon.svg`](design/app-icon.svg), Android-векторы — `ic_launcher_{bg,fg,mono}.xml` и `ic_notification.xml`, PNG 512 — [`brand/icon-512.png`](brand/icon-512.png).
- Дизайн-система и правила — [`docs/DESIGN_SYSTEM.md`](docs/DESIGN_SYSTEM.md).

![Tunneljet × три официальных стиля NeonLab](design/mockups/three-styles/compare.png)

Макеты трёх стилей и исходники — [`design/mockups/three-styles/`](design/mockups/three-styles/).

## Как это работает

```
Telegram Android → локальный MTProto (127.0.0.1:1443) → Tunneljet (Rust) → WSS 443 (Cloudflare / веб-релеи Telegram) → DC Telegram
```

1. Приложение поднимает локальный MTProto-прокси средствами нативного движка на Rust.
2. Перехватывает подключения Telegram через локальный порт и сгенерированный секретный ключ.
3. Извлекает `DC ID` из пакета и устанавливает WebSocket-соединение с нужным датацентром, при необходимости — через Cloudflare (рабочая схема транспорта v1.0.6 — HTTP:80; TLS/WSS-режим с проверкой сертификатов доступен в ядре через `SetDisableSecure(0)`).
4. Использует пул соединений, keepalive и fallback-сценарии (CF-proxy → прямое TCP-подключение) для устойчивости в мобильных сетях.

## Быстрый старт

1. Скачайте актуальный APK со [страницы релизов](https://github.com/artur0vi4/tunneljet/releases).
2. Установите приложение.
3. Откройте **Tunneljet** и нажмите **«Запустить прокси»**.
4. Нажмите **«Применить в Telegram»** и подтвердите подключение прокси в Telegram.

> **Если раньше стояла любая версия до v1.1.1 включительно** (v1.0.2–v1.0.6, оригинальное приложение amurcanov или тестовая сборка) — сначала удалите старую версию: начиная с v1.1.1 приложение подписано новым ключом (SHA-256 `08fa9ecc1861d3809f7f762466747d45368b62a647e2c6024715a9eba3cfe903`), установка «поверх» не встанет. Настройки при этом не теряются (их нет) — после установки просто заново нажмите «Применить в Telegram». Версии v1.1.1, v1.1.2 и все будущие подписаны этим же ключом и обновляются поверх без удаления.

## Сборка из исходников

Нужны Android SDK (compileSdk 35), NDK, JDK 17+ и Rust **1.82+** (`#[unsafe(no_mangle)]`) с таргетами `aarch64-linux-android` и `armv7-linux-androideabi`.

1. `build_so.bat` — собирает нативную библиотеку (`cdylib`) под `arm64-v8a` и `armeabi-v7a` и кладёт `.so` в `app/src/main/jniLibs/`.
2. `build_apk.bat` — собирает три release-APK (universal, arm64, arm32) через Gradle.

Для подписи релиза нужен `release.keystore` и параметры в `local.properties` (оба в `.gitignore`). Без них Gradle соберёт неподписанный release.

## Технологии и заметки

- Ядро: Rust (tokio, rustls с `webpki-roots`, reqwest), `panic = "unwind"` + `catch_unwind` на границе FFI.
- UI: Kotlin, Jetpack Compose, Material 3, неоновая «хакерская» тема в стиле Neon Cyberpunk (вариант B): циан + маджента, глитч-заголовки, срезанные углы, статичная неоновая сетка-пол и CRT-строчки. В шапке экрана и в «О программе» — личное клеймо F1 · MZ-7 (`ic_f1_mz7`). Иконка запуска — по единому правилу NeonLab: гептагон + туннель-портал с самолётиком + чёрточка + `MZ 0x7BE` (`ic_launcher_bg/fg/mono`, `ic_notification`), превью — `design/app-icon-preview.png`.
- Транспорт по умолчанию — как в v1.0.6: `DISABLE_SECURE = true` (HTTP:80 до CF-доменов, устойчивее в сетях с DPI/блокировками TLS). TLS-режим с проверкой сертификатов (`webpki-roots`) и TLS→HTTP fallback остаются в ядре и включаются через `SetDisableSecure(0)`.
- Список CF-доменов обновляется из апстрима Flowseal (с запасной копией в этом репозитории).
- Дизайн-система и бренд зафиксированы: [`docs/DESIGN_SYSTEM.md`](docs/DESIGN_SYSTEM.md) + токены `design/tokens.json` и `design/neon-tokens.css`; правила для агентов — [`AGENTS.md`](AGENTS.md).

## Лицензия

Форк распространяется под лицензией **GPLv3**. Оригинальный код `tg-ws-proxy` от [Flowseal](https://github.com/Flowseal/tg-ws-proxy) доступен под лицензией **MIT**.

## Поддержка

Tunneljet — бесплатный проект с открытым кодом. Если приложение сэкономило тебе время и нервы — можно [сказать спасибо](docs/RU/Funding.md).
