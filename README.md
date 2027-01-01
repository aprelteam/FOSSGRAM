<p align="center">
  <img src="metadata/code.svg" width="72" alt="FOSSGRAM">
</p>

<h1 align="center">FOSSGRAM</h1>

<p align="center">
  <b>Открытый проект Aprel Team</b><br>
  Независимый клиент Telegram для Android без Google и проприетарных компонентов.
</p>

<p align="center">
  <a href="https://github.com/aprelteam/FOSSGRAM/releases"><img src="https://img.shields.io/badge/version-13.5.0%20(74949)-6e7781?labelColor=6e7781" alt="version"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--2.0-6e7781?labelColor=6e7781" alt="license"></a>
</p>

<p align="center">
  <a href="https://t.me/aprelgram"><img src="https://img.shields.io/badge/channel-@aprelgram-6e7781?labelColor=6e7781" alt="@aprelgram"></a><br>
  <a href="https://t.me/aprelgramchat"><img src="https://img.shields.io/badge/chat-@aprelgramchat-6e7781?labelColor=6e7781" alt="@aprelgramchat"></a>
</p>

<p align="center">
  <a href="https://fossgram.aprelteam.by"><img src="https://img.shields.io/badge/site-fossgram.aprelteam.by-6e7781?labelColor=6e7781" alt="FOSSGRAM website"></a><br>
  <a href="https://aprelteam.by/fossgram"><img src="https://img.shields.io/badge/profile-aprelteam.by%2Ffossgram-6e7781?labelColor=6e7781" alt="FOSSGRAM profile"></a>
</p>

<p align="center"><b>Aprel Gram</b> — наш клиент, созданный на основе FOSSGRAM.</p>

<p align="center">
  <a href="https://gram.aprelteam.by"><img src="https://img.shields.io/badge/site-gram.aprelteam.by-6e7781?labelColor=6e7781" alt="Aprel Gram website"></a><br>
  <a href="https://aprelteam.by/gram"><img src="https://img.shields.io/badge/profile-aprelteam.by%2Fgram-6e7781?labelColor=6e7781" alt="Aprel Gram profile"></a>
</p>

<p align="center">
  <b>🇷🇺 Русский</b> ·
  <a href="README.be.md">🇧🇾 Беларуская</a> ·
  <a href="README.zh.md">🇨🇳 中文</a> ·
  <a href="README.en.md">🇬🇧 English</a>
</p>

---

**FOSSGRAM** — независимый клиент Telegram для Android от **Aprel Team**. Без Google-сервисов и проприетарных зависимостей.

| | |
|---|---|
| **Версия** | 13.5.0 (74949) |
| **Пакет** | `by.aprelteam.fossgram` |
| **Лицензия** | GPL-2.0 |
| **Минимальная версия Android** | 7.0 (API 24) |
| **Официальный канал** | <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelgram](https://t.me/aprelgram) |
| **Официальный чат** | <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelgramchat](https://t.me/aprelgramchat) |
| **Канал плагинов** | <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelplugins](https://t.me/aprelplugins) |

### FOSSGRAM в 2 вариантах

Обе сборки имеют одинаковые имя, версию и `applicationId`, один и тот же FOSSGRAM. Вторая версия отличается только наличием поддержки плагинов.

| Сборка | Плагины | Файл релиза |
|---|---|---|
| **Standard** | нет | `FOSSGRAM.v13.5.0.74949.apk` |
| **Plugins** | есть | `FOSSGRAM.v13.5.0.74949.Plugins.Test.apk` |

Обе собираются из одного исходного кода. Standard-сборка не содержит Python SDK, hook-библиотек и плагин-менеджера.

### Что заменено и удалено

- **Firebase Cloud Messaging** → собственный push-сервис Telegram, keep-alive включён по умолчанию.
- **Google Maps / Fused Location** → OpenStreetMap (osmdroid) и системный `LocationManager`.
- **Google Play Services Vision** → ZXing для QR-кодов и штрихкодов.
- **ML Kit** → локальный эвристический определитель языка.
- **Google Play Billing** → локальная FOSS-заглушка, оплата через счёт Telegram.
- **Google Sign-In, Play Integrity, SafetyNet, reCAPTCHA, FPNV, Google Pay / Wallet, Chromecast, HockeyApp, Huawei Push** — удалены полностью.
- **Проприетарные прекомпилированные библиотеки** → BoringSSL, FFmpeg, libvpx, libwebp и другие собираются из исходников.
- **Эмодзи Google** → набор Noto/Twemoji.
- **Реклама, аналитика и скрытые сетевые вызовы Google** — отсутствуют.
- **Искусственные контентные ограничения** — не применяются.

### Честные ограничения

- Chromecast, Google Pay, распознавание лиц и сегментация объектов, reCAPTCHA и FPNV **намеренно недоступны**: это FOSS-заглушки, а не ошибки.
- В plugins-сборке поддерживаются только `armeabi-v7a` и `arm64-v8a`, потому что hook-библиотеки (FOSSHOOK / LSPlant) не имеют x86-сборок.
- API-ключи Telegram не поставляются с исходниками: для собственной сборки нужны свои `api_id` и `api_hash`.

### Плагины

Plugins-сборка содержит полноценный менеджер плагинов: список установленных, настоящие переключатели, настройки, разрешения, карантин и установку из файла прямо из FOSSGRAM.

Поддерживаемые источники и форматы:

- **Python-плагины** — `.plugin`, `.plugin.zip`, `.py`, `.py.zip`.
- **Elyx-архивы** — `.elyx`, `.eaf`, `.elyx.zip`, `.eaf.zip`.
- **JavaScript-плагины** — `.js`, `.mjs`, `.cjs`, `.js.zip`, `.inu.js` (распознаются, проверяются и устанавливаются в изолированное хранилище).
- **Java / DEX / Xposed** — `.jar`, `.dex`, `.xposed`, `.xposed.jar`, `.xposed.dex` (распознаются и проверяются; запуск зависит от доступного runtime).
- **Псевдонимы** — `.meow`, `.aptm`, `.meow.zip`, `.aptm.zip`; содержимое не переписывается, формат определяется по сигнатуре.

Установить плагин можно тремя способами:

1. Из самого FOSSGRAM: **Настройки → Плагины → Установить из файла**.
2. Открыть файл плагина в файловом менеджере или нажать на него в чате — FOSSGRAM примет `VIEW`/`SEND`-intent.
3. Отправить файл в чат и нажать «Установить».

Перед установкой FOSSGRAM:

- читает метаданные и проверяет `id`, версию приложения и версию SDK;
- проверяет содержимое архива и отклоняет небезопасные пути (zip-slip, абсолютные пути, слишком большие файлы);
- выполняет статический анализ возможностей (сеть, файлы, хуки, JVM, DEX, Xposed);
- показывает запрашиваемые разрешения и выдаёт их только после подтверждения;
- ведёт журнал действий плагина (audit log), который плагин не может очистить;
- поддерживает уровни доверия `unknown` / `trusted` / `isolated` и безопасный режим (safe mode);
- блокирует установку из неизвестных источников, пока пользователь явно не разрешит её в настройках.

### Уведомления

Постоянное уведомление, фоновая работа и скрытие канала: [Notifications.md](Notifications.md).

### Сообщество

- <img src="metadata/telegram.svg" width="16" height="16" alt=""> **Официальный канал** — [t.me/aprelgram](https://t.me/aprelgram)
- <img src="metadata/telegram.svg" width="16" height="16" alt=""> **Официальный чат** — [t.me/aprelgramchat](https://t.me/aprelgramchat)
- <img src="metadata/telegram.svg" width="16" height="16" alt=""> **Канал плагинов** — [t.me/aprelplugins](https://t.me/aprelplugins)
- <img src="metadata/fa-discord.svg" width="16" height="16" alt=""> [Discord](https://discord.aprelteam.by)
- <img src="metadata/fa-matrix.svg" width="16" height="16" alt=""> [Matrix](https://matrix.aprelteam.by)
- <img src="metadata/fa-code.svg" width="16" height="16" alt=""> [Aprel Code](https://code.aprelteam.by/aprelkun/fossgram)
- <img src="metadata/fa-bug.svg" width="16" height="16" alt=""> [Aprel Forum](https://forum.aprelteam.by/mur/fossgram/?id=1014)
- <img src="metadata/globe.svg" width="16" height="16" alt=""> [FOSSGRAM — официальный сайт](https://fossgram.aprelteam.by)
- <img src="metadata/cat-paw.svg" width="16" height="16" alt=""> [FOSSGRAM — визитка](https://aprelteam.by/fossgram)

### Aprel Gram

**Aprel Gram** создан на основе FOSSGRAM. Канал и чат у проекта те же:

- <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelgram](https://t.me/aprelgram)
- <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelgramchat](https://t.me/aprelgramchat)
- <img src="metadata/globe.svg" width="16" height="16" alt=""> [Aprel Gram — официальный сайт](https://gram.aprelteam.by)
- <img src="metadata/cat-paw.svg" width="16" height="16" alt=""> [Aprel Gram — визитка](https://aprelteam.by/gram)


### Поддержать проект

[![Donate](https://img.shields.io/badge/donate-aprelteam.by-6e7781?style=for-the-badge&labelColor=6e7781)](https://donate.aprelteam.by)

### Сборка

Требования: Android Studio 2025.1.4+, Android SDK 36, build-tools 36.0.0, NDK **29.0.14206865** (нужен LLVM 21 для LSPlant), CMake 3.22.1, JDK 17.

1. Клонируйте репозиторий вместе с подмодулями:
   ```bash
   git clone --recursive https://github.com/aprelteam/FOSSGRAM.git
   ```
   Если забыли `--recursive`:
   ```bash
   git submodule update --init --recursive --depth=1 --jobs 4
   ```
2. Создайте `local.properties` с `sdk.dir=/path/to/Android/Sdk` или задайте `ANDROID_HOME`.
3. Создайте `TMessagesProj/API_KEYS` со своими ключами (файл обязателен):
   ```
   APP_ID = 12345
   APP_HASH = aaaaaaaabbbbbbccccccfffffff001122
   ```
   Публичный `api_id = 4` заблокирован: Telegram отвечает на него `API_ID_PUBLISHED_FLOOD`. Ключи можно получить на https://core.telegram.org/api/obtaining_api_id.
4. Соберите нужный вариант:
   ```bash
   # Standard
   ./gradlew :TMessagesProj_App:assembleAfatRelease

   # Plugins
   ./gradlew :TMessagesProj_App:assembleAfatPluginsRelease
   ```

APK появится в `TMessagesProj_App/build/outputs/apk/afat/` или `.../afatPlugins/`.

Для release-сборки нужен `TMessagesProj/config/release.keystore` и параметры `RELEASE_*` в `gradle.properties`.

### Сборка на GitHub

Workflow [`.github/workflows/release.yml`](.github/workflows/release.yml) собирает обе сборки по тегу `v*` или вручную (Actions → Run workflow). Нужны secrets:

- `RELEASE_KEYSTORE_BASE64` — keystore в base64 (`base64 -w0 TMessagesProj/config/release.keystore`);
- `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_PASSWORD`, `RELEASE_KEY_ALIAS` — параметры keystore;
- `TELEGRAM_API_ID`, `TELEGRAM_API_HASH` — собственные ключи приложения (не `4`).

### Проверка релиза

```bash
apksigner verify --print-certs "FOSSGRAM.v13.5.0.74949.apk"
sha256sum "FOSSGRAM.v13.5.0.74949.apk"
```

APK подписан релизным keystore проекта; сертификат должен содержать
`CN=Oleg Aprel, O=Aprel Team`. GPG-подписи не используются.

