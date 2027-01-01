<p align="center">
  <img src="metadata/code.svg" width="72" alt="FOSSGRAM">
</p>

<h1 align="center">FOSSGRAM</h1>

<p align="center">
  <b>Адкрыты праект Aprel Team</b><br>
  Незалежны кліент Telegram для Android без Google-сэрвісаў і прапрыетарных кампанентаў.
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

<p align="center"><b>Aprel Gram</b> — наш кліент, створаны на аснове FOSSGRAM.</p>

<p align="center">
  <a href="https://gram.aprelteam.by"><img src="https://img.shields.io/badge/site-gram.aprelteam.by-6e7781?labelColor=6e7781" alt="Aprel Gram website"></a><br>
  <a href="https://aprelteam.by/gram"><img src="https://img.shields.io/badge/profile-aprelteam.by%2Fgram-6e7781?labelColor=6e7781" alt="Aprel Gram profile"></a>
</p>

<p align="center">
  <a href="README.md">🇷🇺 Русский</a> ·
  <b>🇧🇾 Беларуская</b> ·
  <a href="README.zh.md">🇨🇳 中文</a> ·
  <a href="README.en.md">🇬🇧 English</a>
</p>

---

**FOSSGRAM** — незалежны кліент Telegram для Android ад **Aprel Team**. Без Google-сэрвісаў і прапрыетарных залежнасцей.

| | |
|---|---|
| **Версія** | 13.5.0 (74949) |
| **Пакет** | `by.aprelteam.fossgram` |
| **Ліцэнзія** | GPL-2.0 |
| **Мінімальная версія Android** | 7.0 (API 24) |
| **Афіцыйны канал** | <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelgram](https://t.me/aprelgram) |
| **Афіцыйны чат** | <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelgramchat](https://t.me/aprelgramchat) |
| **Канал плагінаў** | <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelplugins](https://t.me/aprelplugins) |

### FOSSGRAM у 2 варыянтах

Абедзве зборкі маюць аднолькавыя імя, версію і `applicationId`, адзін і той жа FOSSGRAM. Другая версія адрозніваецца толькі наяўнасцю падтрымкі плагінаў.

| Зборка | Плагіны | Файл рэлізу |
|---|---|---|
| **Standard** | не | `FOSSGRAM.v13.5.0.74949.apk` |
| **Plugins** | так | `FOSSGRAM.v13.5.0.74949.Plugins.Test.apk` |

Абедзве збіраюцца з аднаго зыходнага кода. Standard-зборка не ўтрымлівае Python SDK, hook-бібліятэк і мэнэджар плагінаў.

### Што заменена і выдалена

- **Firebase Cloud Messaging** → уласны push-сэрвіс Telegram, keep-alive уключаны па змаўчанні.
- **Google Maps / Fused Location** → OpenStreetMap (osmdroid) і сістэмны `LocationManager`.
- **Google Play Services Vision** → ZXing для QR-кодаў і штрыхкодаў.
- **ML Kit** → лакальны эўрыстычны вызначнік мовы.
- **Google Play Billing** → лакальная FOSS-заглушка, аплата праз рахунак Telegram.
- **Google Sign-In, Play Integrity, SafetyNet, reCAPTCHA, FPNV, Google Pay / Wallet, Chromecast, HockeyApp, Huawei Push** — выдалены цалкам.
- **Прапрыетарныя пракампіляваныя бібліятэкі** → BoringSSL, FFmpeg, libvpx, libwebp і іншыя збіраюцца з зыходнікаў.
- **Эмодзі Google** → набор Noto/Twemoji.
- **Рэклама, аналітыка і схаваныя выклікі Google** — адсутнічаюць.
- **Штучныя абмежаванні кантэнту** — не ўжываюцца.

### Сумленныя абмежаванні

- Chromecast, Google Pay, распазнаванне асоб і сегментацыя аб'ектаў, reCAPTCHA і FPNV **наўмысна недаступныя**: гэта FOSS-заглушкі, а не памылкі.
- У plugins-зборцы падтрымліваюцца толькі `armeabi-v7a` і `arm64-v8a`, бо hook-бібліятэкі (FOSSHOOK / LSPlant) не маюць x86-зборак.
- API-ключы Telegram не пастаўляюцца з зыходнікамі: для ўласнай зборкі патрэбны свае `api_id` і `api_hash`.

### Плагіны

Plugins-зборка змяшчае паўнавартасны мэнэджар плагінаў: спіс усталяваных, сапраўдныя перамыкачы, налады, дазволы, каранцін і ўсталяванне з файла прама з FOSSGRAM.

Падтрымліваныя фарматы:

- **Python-плагіны** — `.plugin`, `.plugin.zip`, `.py`, `.py.zip`.
- **Elyx-архівы** — `.elyx`, `.eaf`, `.elyx.zip`, `.eaf.zip`.
- **JavaScript-плагіны** — `.js`, `.mjs`, `.cjs`, `.js.zip`, `.inu.js` (распазнаюцца, правяраюцца і ўсталёўваюцца ў ізаляванае сховішча).
- **Java / DEX / Xposed** — `.jar`, `.dex`, `.xposed`, `.xposed.jar`, `.xposed.dex` (распазнаюцца і правяраюцца; запуск залежыць ад даступнага runtime).
- **Псеўданімы** — `.meow`, `.aptm`, `.meow.zip`, `.aptm.zip`; змесціва не перапісваецца, фармат вызначаецца па сігнатуры.

Усталяваць плагін можна:

1. З FOSSGRAM: **Налады → Плагіны → Усталяваць з файла**.
2. Адкрыць файл плагіна ў файлавым мэнэджары або націснуць на яго ў чаце — FOSSGRAM прыме `VIEW`/`SEND`-intent.
3. Адправіць файл у чат і націснуць «Усталяваць».

Перад усталяваннем FOSSGRAM:

- чытае метаданыя і правярае `id`, версію праграмы і версію SDK;
- правярае змесціва архіва і адхіляе небяспечныя шляхі (zip-slip, абсалютныя шляхі, занадта вялікія файлы);
- выконвае статычны аналіз магчымасцяў (сетка, файлы, хукі, JVM, DEX, Xposed);
- паказвае запытаныя дазволы і выдае іх толькі пасля пацверджання;
- вядзе журнал дзеянняў плагіна (audit log), які плагін не можа ачысціць;
- падтрымлівае ўзроўні даверу `unknown` / `trusted` / `isolated` і бяспечны рэжым (safe mode);
- блакуе ўсталяванне з невядомых крыніц, пакуль карыстальнік явна не дазволіць гэта ў наладах.

### Апавяшчэнні

Пастаяннае апавяшчэнне, фонавая праца і схаванне канала: [Notifications.be.md](Notifications.be.md).

### Супольнасць

- <img src="metadata/telegram.svg" width="16" height="16" alt=""> **Афіцыйны канал** — [t.me/aprelgram](https://t.me/aprelgram)
- <img src="metadata/telegram.svg" width="16" height="16" alt=""> **Афіцыйны чат** — [t.me/aprelgramchat](https://t.me/aprelgramchat)
- <img src="metadata/telegram.svg" width="16" height="16" alt=""> **Канал плагінаў** — [t.me/aprelplugins](https://t.me/aprelplugins)
- <img src="metadata/fa-discord.svg" width="16" height="16" alt=""> [Discord](https://discord.aprelteam.by)
- <img src="metadata/fa-matrix.svg" width="16" height="16" alt=""> [Matrix](https://matrix.aprelteam.by)
- <img src="metadata/fa-code.svg" width="16" height="16" alt=""> [Aprel Code](https://code.aprelteam.by/aprelkun/fossgram)
- <img src="metadata/fa-bug.svg" width="16" height="16" alt=""> [Aprel Forum](https://forum.aprelteam.by/mur/fossgram/?id=1014)
- <img src="metadata/globe.svg" width="16" height="16" alt=""> [FOSSGRAM — афіцыйны сайт](https://fossgram.aprelteam.by)
- <img src="metadata/cat-paw.svg" width="16" height="16" alt=""> [FOSSGRAM — візітка](https://aprelteam.by/fossgram)

### Aprel Gram

**Aprel Gram** створаны на аснове FOSSGRAM. Канал і чат у праекта тыя ж:

- <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelgram](https://t.me/aprelgram)
- <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelgramchat](https://t.me/aprelgramchat)
- <img src="metadata/globe.svg" width="16" height="16" alt=""> [Aprel Gram — афіцыйны сайт](https://gram.aprelteam.by)
- <img src="metadata/cat-paw.svg" width="16" height="16" alt=""> [Aprel Gram — візітка](https://aprelteam.by/gram)


### Падтрымаць праект

[![Donate](https://img.shields.io/badge/donate-aprelteam.by-6e7781?style=for-the-badge&labelColor=6e7781)](https://donate.aprelteam.by)

### Зборка

Патрабуецца: Android Studio 2025.1.4+, Android SDK 36, build-tools 36.0.0, NDK **29.0.14206865** (патрэбны LLVM 21 для LSPlant), CMake 3.22.1, JDK 17.

1. Скапіруйце рэпазіторый разам з падмодулямі:
   ```bash
   git clone --recursive https://github.com/aprelteam/FOSSGRAM.git
   ```
2. Стварыце `local.properties` з `sdk.dir=/path/to/Android/Sdk` або задайце `ANDROID_HOME`.
3. Стварыце `TMessagesProj/API_KEYS` са сваімі ключамі (файл абавязковы):
   ```
   APP_ID = 12345
   APP_HASH = aaaaaaaabbbbbbccccccfffffff001122
   ```
   Публічны `api_id = 4` заблакаваны. Ключы можна атрымаць на https://core.telegram.org/api/obtaining_api_id.
4. Збярыце патрэбны варыянт:
   ```bash
   ./gradlew :TMessagesProj_App:assembleAfatRelease
   ./gradlew :TMessagesProj_App:assembleAfatPluginsRelease
   ```

### Зборка на GitHub

Workflow [`.github/workflows/release.yml`](.github/workflows/release.yml) збірае абедзве зборкі па тэгу `v*` або ўручную. Патрэбны secrets:

- `RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_PASSWORD`, `RELEASE_KEY_ALIAS`;
- `TELEGRAM_API_ID`, `TELEGRAM_API_HASH` — свае ключы (не `4`).

### Праверка рэлізу

```bash
apksigner verify --print-certs "FOSSGRAM.v13.5.0.74949.apk"
sha256sum "FOSSGRAM.v13.5.0.74949.apk"
```

APK падпісаны рэлізным keystore праекта; сертыфікат мусіць змяшчаць
`CN=Oleg Aprel, O=Aprel Team`.

