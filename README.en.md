<p align="center">
  <img src="metadata/code.svg" width="72" alt="FOSSGRAM">
</p>

<h1 align="center">FOSSGRAM</h1>

<p align="center">
  <b>An open-source project by Aprel Team</b><br>
  An independent Telegram client for Android without Google or proprietary components.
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

<p align="center"><b>Aprel Gram</b> — our client, built on FOSSGRAM.</p>

<p align="center">
  <a href="https://gram.aprelteam.by"><img src="https://img.shields.io/badge/site-gram.aprelteam.by-6e7781?labelColor=6e7781" alt="Aprel Gram website"></a><br>
  <a href="https://aprelteam.by/gram"><img src="https://img.shields.io/badge/profile-aprelteam.by%2Fgram-6e7781?labelColor=6e7781" alt="Aprel Gram profile"></a>
</p>

<p align="center">
  <a href="README.md">🇷🇺 Русский</a> ·
  <a href="README.be.md">🇧🇾 Беларуская</a> ·
  <a href="README.zh.md">🇨🇳 中文</a> ·
  <b>🇬🇧 English</b>
</p>

---

**FOSSGRAM** is an independent Telegram client for Android by **Aprel Team**. No Google services or proprietary dependencies.

| | |
|---|---|
| **Version** | 13.5.0 (74949) |
| **Package** | `by.aprelteam.fossgram` |
| **License** | GPL-2.0 |
| **Minimum Android** | 7.0 (API 24) |
| **Official channel** | <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelgram](https://t.me/aprelgram) |
| **Official chat** | <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelgramchat](https://t.me/aprelgramchat) |
| **Plugins channel** | <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelplugins](https://t.me/aprelplugins) |

### FOSSGRAM in 2 variants

Both builds have the same name, version and `applicationId`; it is the same FOSSGRAM. The second version differs only by plugin support.

| Build | Plugins | Release file |
|---|---|---|
| **Standard** | no | `FOSSGRAM.v13.5.0.74949.apk` |
| **Plugins** | yes | `FOSSGRAM.v13.5.0.74949.Plugins.Test.apk` |

Both are built from the same source. The Standard build does not include Python SDK, hook libraries or the plugin manager.

### Replaced and removed

- **Firebase Cloud Messaging** → Telegram's own push service, keep-alive enabled by default.
- **Google Maps / Fused Location** → OpenStreetMap (osmdroid) and the system `LocationManager`.
- **Google Play Services Vision** → ZXing for QR codes and barcodes.
- **ML Kit** → local heuristic language detection.
- **Google Play Billing** → local FOSS shim; purchases go through Telegram invoice billing.
- **Google Sign-In, Play Integrity, SafetyNet, reCAPTCHA, FPNV, Google Pay / Wallet, Chromecast, HockeyApp, Huawei Push** — removed completely.
- **Proprietary prebuilt libraries** → BoringSSL, FFmpeg, libvpx, libwebp and others are built from source.
- **Google emoji** → Noto/Twemoji artwork.
- **Ads, analytics and hidden Google network calls** — none.
- **Artificial content restrictions** — none.

### Honest limitations

- Chromecast, Google Pay, face detection, subject segmentation, reCAPTCHA and FPNV are **deliberately unavailable**: these are FOSS stubs, not bugs.
- The plugins build supports only `armeabi-v7a` and `arm64-v8a`, because the hook libraries (FOSSHOOK / LSPlant) have no x86 builds.
- Telegram API keys are not shipped with the source: a self-built APK needs your own `api_id` and `api_hash`.

### Plugins

The plugins build includes a full plugin manager: installed list, real switches, settings, permissions, quarantine and file installation directly inside FOSSGRAM.

Supported formats:

- **Python plugins** — `.plugin`, `.plugin.zip`, `.py`, `.py.zip`.
- **Elyx archives** — `.elyx`, `.eaf`, `.elyx.zip`, `.eaf.zip`.
- **JavaScript plugins** — `.js`, `.mjs`, `.cjs`, `.js.zip`, `.inu.js` (recognized, checked and installed into isolated storage).
- **Java / DEX / Xposed** — `.jar`, `.dex`, `.xposed`, `.xposed.jar`, `.xposed.dex` (recognized and checked; execution depends on the available runtime).
- **Aliases** — `.meow`, `.aptm`, `.meow.zip`, `.aptm.zip`; contents are never rewritten, the format is detected by signature.

You can install a plugin:

1. In FOSSGRAM: **Settings → Plugins → Install from file**.
2. Open a plugin file in a file manager or tap it in a chat — FOSSGRAM accepts `VIEW`/`SEND` intents.
3. Send the file to a chat and tap “Install”.

Before installation FOSSGRAM:

- reads metadata and validates `id`, app version and SDK version;
- inspects archive contents and rejects unsafe paths (zip-slip, absolute paths, oversized files);
- performs static capability analysis (network, files, hooks, JVM, DEX, Xposed);
- shows requested permissions and grants them only after confirmation;
- keeps a tamper-resistant plugin audit log;
- supports trust levels `unknown` / `trusted` / `isolated` and safe mode;
- blocks installs from unknown sources until the user explicitly allows them.

### Notifications

Persistent notification, background work and hiding the channel: [Notifications.en.md](Notifications.en.md).

### Community

- <img src="metadata/telegram.svg" width="16" height="16" alt=""> **Official channel** — [t.me/aprelgram](https://t.me/aprelgram)
- <img src="metadata/telegram.svg" width="16" height="16" alt=""> **Official chat** — [t.me/aprelgramchat](https://t.me/aprelgramchat)
- <img src="metadata/telegram.svg" width="16" height="16" alt=""> **Plugins channel** — [t.me/aprelplugins](https://t.me/aprelplugins)
- <img src="metadata/fa-discord.svg" width="16" height="16" alt=""> [Discord](https://discord.aprelteam.by)
- <img src="metadata/fa-matrix.svg" width="16" height="16" alt=""> [Matrix](https://matrix.aprelteam.by)
- <img src="metadata/fa-code.svg" width="16" height="16" alt=""> [Aprel Code](https://code.aprelteam.by/aprelkun/fossgram)
- <img src="metadata/fa-bug.svg" width="16" height="16" alt=""> [Aprel Forum](https://forum.aprelteam.by/mur/fossgram/?id=1014)
- <img src="metadata/globe.svg" width="16" height="16" alt=""> [FOSSGRAM website](https://fossgram.aprelteam.by)
- <img src="metadata/cat-paw.svg" width="16" height="16" alt=""> [FOSSGRAM profile](https://aprelteam.by/fossgram)

### Aprel Gram

**Aprel Gram** is created on top of FOSSGRAM. It shares the same official channel and chat:

- <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelgram](https://t.me/aprelgram)
- <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelgramchat](https://t.me/aprelgramchat)
- <img src="metadata/globe.svg" width="16" height="16" alt=""> [Aprel Gram website](https://gram.aprelteam.by)
- <img src="metadata/cat-paw.svg" width="16" height="16" alt=""> [Aprel Gram profile](https://aprelteam.by/gram)


### Support the project

[![Donate](https://img.shields.io/badge/donate-aprelteam.by-6e7781?style=for-the-badge&labelColor=6e7781)](https://donate.aprelteam.by)

### Building

Requirements: Android Studio 2025.1.4+, Android SDK 36, build-tools 36.0.0, NDK **29.0.14206865** (LLVM 21 is required for LSPlant), CMake 3.22.1, JDK 17.

1. Clone the repository with submodules:
   ```bash
   git clone --recursive https://github.com/aprelteam/FOSSGRAM.git
   ```
   If you forgot `--recursive`:
   ```bash
   git submodule update --init --recursive --depth=1 --jobs 4
   ```
2. Create `local.properties` with `sdk.dir=/path/to/Android/Sdk`, or set `ANDROID_HOME`.
3. Create `TMessagesProj/API_KEYS` with your own credentials (required):
   ```
   APP_ID = 12345
   APP_HASH = aaaaaaaabbbbbbccccccfffffff001122
   ```
   Telegram's public `api_id = 4` is blocked (`API_ID_PUBLISHED_FLOOD`). Get your own at https://core.telegram.org/api/obtaining_api_id.
4. Build the variant you need:
   ```bash
   # Standard
   ./gradlew :TMessagesProj_App:assembleAfatRelease

   # Plugins
   ./gradlew :TMessagesProj_App:assembleAfatPluginsRelease
   ```

The APK appears in `TMessagesProj_App/build/outputs/apk/afat/` or `.../afatPlugins/`.

A release build needs `TMessagesProj/config/release.keystore` and the `RELEASE_*` values in `gradle.properties`.

### GitHub build

The [`.github/workflows/release.yml`](.github/workflows/release.yml) workflow builds both APKs on every `v*` tag push or manually (Actions → Run workflow). Required secrets:

- `RELEASE_KEYSTORE_BASE64` — the keystore as base64 (`base64 -w0 TMessagesProj/config/release.keystore`);
- `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_PASSWORD`, `RELEASE_KEY_ALIAS` — keystore credentials;
- `TELEGRAM_API_ID`, `TELEGRAM_API_HASH` — your own app credentials (`api_id` must not be `4`).

### Verifying a release

```bash
apksigner verify --print-certs "FOSSGRAM.v13.5.0.74949.apk"
sha256sum "FOSSGRAM.v13.5.0.74949.apk"
```

The APK is signed with the project's release keystore; the certificate must contain
`CN=Oleg Aprel, O=Aprel Team`. No GPG signatures are used.

