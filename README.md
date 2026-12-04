# FOSSGRAM

[![Version](https://img.shields.io/badge/version-13.4.4%20(74079)-2ea44f)](https://github.com/aprelteam/FOSSGRAM)
[![License](https://img.shields.io/badge/license-GPL--2.0-blue)](LICENSE)
[<img src="metadata/code.svg" width="16" alt="code"> Source code](https://github.com/aprelteam/FOSSGRAM)

**Aprel Team** · 🇷🇺 [Русский](#русский) · 🇬🇧 [English](#english) · 🇨🇳 [中文](#中文)

---

## Русский

FOSSGRAM — наш независимый форк Telegram для Android.  
**Цель проекта — полностью отказаться от Google и проприетарных компонентов.**

Версия **13.4.4 (74079)**. Все FOSS-правки применены. Проект разрабатывается **Aprel Team**. Лицензия — GPL-2.0.  
Имя приложения — **FOSSGRAM**, `applicationId` — `by.aprelteam.fossgram`.

### Что сделано

- Вместо Firebase Cloud Messaging — собственный push-сервис Telegram, соединение keep-alive включено по умолчанию.
- Вместо Google Maps / Fused Location — OpenStreetMap (osmdroid) и `LocationManager`.
- Вместо Google Play Services Vision — ZXing для QR и штрихкодов.
- Вместо ML Kit — локальный эвристический определитель языка.
- Google Play Billing заменён локальной заглушкой: покупки идут через Telegram-инвойсы.
- Удалены Firebase, Play Integrity, SafetyNet, reCAPTCHA, Google Sign-In, FPNV, Google Pay / Wallet, Chromecast, HockeyApp, Huawei-зависимости.
- Нативные библиотеки (BoringSSL, FFmpeg, libvpx, libwebp и др.) собираются из исходных подмодулей, а не поставляются готовыми бинарниками.
- Пакет эмодзи пересобран с artwork Noto/Twemoji, без зависимостей Google.
- Никаких ограничений контента.

### Чего нет намеренно

Chromecast, Google Pay, распознавание лиц, сегментация объектов, капча reCAPTCHA и FPNV отключены — это FOSS-заглушки, а не ошибки. Остальной интерфейс работает штатно.

### Сообщество и ссылки

- [Discord](https://discord.aprelteam.by)
- [Matrix](https://matrix.aprelteam.by)
- [Telegram](https://t.me/aprelteam)
- [Чат Telegram](https://t.me/aprelteamchat)
- [Aprel Gram](https://t.me/aprelgram) — клиент на нашей основе
- [Чат Aprel Gram](https://t.me/aprelgramchat)
- [<img src="metadata/code.svg" width="14" alt="code"> Исходный код](https://github.com/aprelteam/FOSSGRAM) — наш репозиторий

### Поддержать проект

[![Donate](https://img.shields.io/badge/donate-aprelteam.by-04242A?style=for-the-badge)](https://donate.aprelteam.by)

### Сборка

Нужны Android Studio 2025.1.4+, Android SDK 36, build-tools 36.0.0, NDK 27.2.12479018, CMake 3.22.1 и JDK 17.

1. Клонируйте репозиторий **вместе с подмодулями**:
   ```bash
   git clone --recursive https://github.com/aprelteam/FOSSGRAM.git
   ```
   Если клонировали без `--recursive`:
   ```bash
   git submodule update --init --recursive --depth=1 --jobs 4
   ```
2. Укажите SDK: создайте `local.properties` с `sdk.dir=/path/to/Android/Sdk` или задайте `ANDROID_HOME`.
3. Создайте `TMessagesProj/API_KEYS` со **своими** ключами (файл обязателен для сборки):
   ```
   APP_ID = 12345
   APP_HASH = aaaaaaaabbbbbbccccccfffffff001122
   ```
   Без файла сборка завершится ошибкой. Публичный `api_id = 4` намеренно запрещён: Telegram отвечает на него `API_ID_PUBLISHED_FLOOD`. Ключи можно получить на https://core.telegram.org/api/obtaining_api_id.
4. Откройте проект в Android Studio (Open, не Import) или соберите из консоли:
   ```bash
   ./gradlew :TMessagesProj_App:assembleAfatDebug
   ```
   Для release-сборки — `./gradlew :TMessagesProj_App:assembleAfatRelease` и keystore `TMessagesProj/config/release.keystore` с параметрами `RELEASE_*` в `gradle.properties`.

APK появится в `TMessagesProj_App/build/outputs/apk/afat/`.

### Сборка на GitHub

Workflow [`.github/workflows/release.yml`](.github/workflows/release.yml) собирает `afatRelease` по pushes тега `v*` или вручную (Actions → Run workflow).

В настройках репозитория нужны secrets:

- `RELEASE_KEYSTORE_BASE64` — keystore в base64 (`base64 -w0 TMessagesProj/config/release.keystore`);
- `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_PASSWORD`, `RELEASE_KEY_ALIAS` — параметры keystore;
- `TELEGRAM_API_ID`, `TELEGRAM_API_HASH` — собственные ключи приложения (`api_id` не должен быть `4`).

Workflow сам создаёт `TMessagesProj/API_KEYS` из этих секретов и падает, если они не заданы или содержат публичные ключи Telegram. Готовый APK появляется в artifacts запуска и в GitHub Release.

### Полезное

- [Telegram API](https://core.telegram.org/api)
- [MTProto](https://core.telegram.org/mtproto)
- История изменений — [Changelog.md](Changelog.md), заметки об обновлениях — [Update.md](Update.md), уведомления — [Notifications.md](Notifications.md).

---

## English

FOSSGRAM is our independent Telegram fork for Android.  
**The goal of this project is to get rid of Google and proprietary components entirely.**

Version **13.4.4 (74079)** with all FOSS patches applied. The project is developed by **Aprel Team**. License: GPL-2.0.  
App name: **FOSSGRAM**; `applicationId`: `by.aprelteam.fossgram`.

### What is different

- Telegram's own push service instead of Firebase Cloud Messaging; keep-alive connection enabled by default.
- OpenStreetMap (osmdroid) and `LocationManager` instead of Google Maps / Fused Location.
- ZXing instead of Google Play Services Vision for QR and barcode scanning.
- A local heuristic language detector instead of ML Kit.
- A local no-op billing shim: purchases go through Telegram invoice billing.
- Firebase, Play Integrity, SafetyNet, reCAPTCHA, Google Sign-In, FPNV, Google Pay / Wallet, Chromecast, HockeyApp and Huawei dependencies are removed.
- Native libraries (BoringSSL, FFmpeg, libvpx, libwebp, etc.) are built from source submodules instead of shipping prebuilt binaries.
- The emoji pack has been rebuilt with Noto/Twemoji artwork, with no Google emoji dependencies.
- No content restrictions.

### Deliberately unavailable

Chromecast, Google Pay, face detection, subject segmentation, reCAPTCHA and FPNV are disabled — these are FOSS stubs, not bugs. The rest of the UI works as usual.

### Community and links

- [Discord](https://discord.aprelteam.by)
- [Matrix](https://matrix.aprelteam.by)
- [Telegram](https://t.me/aprelteam)
- [Telegram chat](https://t.me/aprelteamchat)
- [Aprel Gram](https://t.me/aprelgram) — a client based on our fork
- [Aprel Gram chat](https://t.me/aprelgramchat)
- [<img src="metadata/code.svg" width="14" alt="code"> Source code](https://github.com/aprelteam/FOSSGRAM) — our repository

### Support the project

[![Donate](https://img.shields.io/badge/donate-aprelteam.by-04242A?style=for-the-badge)](https://donate.aprelteam.by)

### Building

You need Android Studio 2025.1.4+, Android SDK 36, build-tools 36.0.0, NDK 27.2.12479018, CMake 3.22.1 and JDK 17.

1. Clone the repository **with submodules**:
   ```bash
   git clone --recursive https://github.com/aprelteam/FOSSGRAM.git
   ```
   If you forgot `--recursive`:
   ```bash
   git submodule update --init --recursive --depth=1 --jobs 4
   ```
2. Point the build to your SDK: create `local.properties` with `sdk.dir=/path/to/Android/Sdk`, or set `ANDROID_HOME`.
3. Create `TMessagesProj/API_KEYS` with **your own** credentials (required for the build):
   ```
   APP_ID = 12345
   APP_HASH = aaaaaaaabbbbbbccccccfffffff001122
   ```
   The build fails without this file. Telegram's public `api_id = 4` is rejected with `API_ID_PUBLISHED_FLOOD`, so it is blocked. Get your own at https://core.telegram.org/api/obtaining_api_id.
4. Open the project in Android Studio (Open, not Import), or build from the command line:
   ```bash
   ./gradlew :TMessagesProj_App:assembleAfatDebug
   ```
   For a release build use `./gradlew :TMessagesProj_App:assembleAfatRelease` together with `TMessagesProj/config/release.keystore` and the `RELEASE_*` values in `gradle.properties`.

The APK will appear in `TMessagesProj_App/build/outputs/apk/afat/`.

### GitHub build

The [`.github/workflows/release.yml`](.github/workflows/release.yml) workflow builds `afatRelease` on every `v*` tag push or manually (Actions → Run workflow).

Repository secrets required:

- `RELEASE_KEYSTORE_BASE64` — the keystore as base64 (`base64 -w0 TMessagesProj/config/release.keystore`);
- `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_PASSWORD`, `RELEASE_KEY_ALIAS` — keystore credentials;
- `TELEGRAM_API_ID`, `TELEGRAM_API_HASH` — your own app credentials (`api_id` must not be `4`).

The workflow creates `TMessagesProj/API_KEYS` from these secrets and fails if they are missing or contain Telegram's public credentials. The signed APK is published to the GitHub Release and uploaded as a build artifact.

### Useful links

- [Telegram API](https://core.telegram.org/api)
- [MTProto](https://core.telegram.org/mtproto)
- Changelog — [Changelog.md](Changelog.md), update notes — [Update.md](Update.md), notifications — [Notifications.md](Notifications.md).

---

## 中文

FOSSGRAM 是 Aprel Team 开发的独立 Telegram Android 分支。  
**项目目标是完全摆脱 Google 和专有组件。**

版本 **13.4.4（74079）**，已应用全部 FOSS 修改。项目由 **Aprel Team** 维护，许可证为 GPL-2.0。  
应用名称：**FOSSGRAM**；`applicationId`：`by.aprelteam.fossgram`。

### 主要更改

- 使用 Telegram 自带推送服务替代 Firebase Cloud Messaging，默认启用 keep-alive 长连接。
- 使用 OpenStreetMap（osmdroid）和 `LocationManager` 替代 Google Maps / Fused Location。
- 使用 ZXing 扫描二维码和条码，替代 Google Play Services Vision。
- 使用本地启发式语言检测器替代 ML Kit。
- Google Play Billing 已替换为本地空实现：购买通过 Telegram 发票完成。
- 已移除 Firebase、Play Integrity、SafetyNet、reCAPTCHA、Google 登录、FPNV、Google Pay / Wallet、Chromecast、HockeyApp 和华为依赖。
- 原生库（BoringSSL、FFmpeg、libvpx、libwebp 等）由源码子模块编译，不附带预编译二进制文件。
- 表情包已使用 Noto/Twemoji 素材重新构建，不依赖 Google 表情资源。
- 无内容限制。

### 有意不支持

Chromecast、Google Pay、人脸检测、对象分割、reCAPTCHA 和 FPNV 已禁用 —— 这些是 FOSS 存根，不是错误。其余界面正常工作。

### 社区与链接

- [Discord](https://discord.aprelteam.by)
- [Matrix](https://matrix.aprelteam.by)
- [Telegram](https://t.me/aprelteam)
- [Telegram 聊天](https://t.me/aprelteamchat)
- [Aprel Gram](https://t.me/aprelgram) —— 基于我们分支的客户端
- [Aprel Gram 聊天](https://t.me/aprelgramchat)
- [<img src="metadata/code.svg" width="14" alt="code"> 源代码](https://github.com/aprelteam/FOSSGRAM) —— 我们的仓库

### 支持项目

[![Donate](https://img.shields.io/badge/donate-aprelteam.by-04242A?style=for-the-badge)](https://donate.aprelteam.by)

### 构建

需要 Android Studio 2025.1.4+、Android SDK 36、build-tools 36.0.0、NDK 27.2.12479018、CMake 3.22.1 和 JDK 17。

1. 克隆仓库 **包含子模块**：
   ```bash
   git clone --recursive https://github.com/aprelteam/FOSSGRAM.git
   ```
   如果忘记使用 `--recursive`：
   ```bash
   git submodule update --init --recursive --depth=1 --jobs 4
   ```
2. 指定 SDK：创建 `local.properties` 并写入 `sdk.dir=/path/to/Android/Sdk`，或设置 `ANDROID_HOME`。
3. 创建 `TMessagesProj/API_KEYS` 填入**自己的**凭据（构建必需）：
   ```
   APP_ID = 12345
   APP_HASH = aaaaaaaabbbbbbccccccfffffff001122
   ```
   没有该文件时构建会失败。Telegram 公共 `api_id = 4` 会被服务器以 `API_ID_PUBLISHED_FLOOD` 拒绝，因此已禁用。可在 https://core.telegram.org/api/obtaining_api_id 获取自己的凭据。
4. 用 Android Studio 打开项目（Open，不是 Import），或使用命令行：
   ```bash
   ./gradlew :TMessagesProj_App:assembleAfatDebug
   ```
   发布版使用 `./gradlew :TMessagesProj_App:assembleAfatRelease`，并准备好 `TMessagesProj/config/release.keystore` 与 `gradle.properties` 中的 `RELEASE_*` 参数。

APK 位于 `TMessagesProj_App/build/outputs/apk/afat/`。

### GitHub 构建

[`.github/workflows/release.yml`](.github/workflows/release.yml) 会在推送 `v*` 标签或手动触发（Actions → Run workflow）时构建 `afatRelease`。

需要仓库 Secrets：

- `RELEASE_KEYSTORE_BASE64` —— base64 编码的 keystore（`base64 -w0 TMessagesProj/config/release.keystore`）；
- `RELEASE_STORE_PASSWORD`、`RELEASE_KEY_PASSWORD`、`RELEASE_KEY_ALIAS` —— keystore 凭据；
- `TELEGRAM_API_ID`、`TELEGRAM_API_HASH` —— 自己的应用凭据（`api_id` 不能是 `4`）。

Workflow 会用这些 Secrets 生成 `TMessagesProj/API_KEYS`，缺失或包含 Telegram 公共凭据时构建失败。签名 APK 会发布到 GitHub Release 并作为构建产物上传。

### 有用链接

- [Telegram API](https://core.telegram.org/api)
- [MTProto](https://core.telegram.org/mtproto)
- 变更记录 —— [Changelog.md](Changelog.md)，更新说明 —— [Update.md](Update.md)，通知说明 —— [Notifications.md](Notifications.md)。


---

## Verifying releases / Проверка релиза / 验证发布

```bash
apksigner verify --print-certs "FOSSGRAM v13.4.4 (74079).apk"
sha256sum "FOSSGRAM v13.4.4 (74079).apk"
```

The APK is signed with the Android release keystore; the signer certificate must be
`CN=Oleg Aprel, O=Aprel Team`. No GPG signatures are used.
