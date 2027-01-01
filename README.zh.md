<p align="center">
  <img src="metadata/code.svg" width="72" alt="FOSSGRAM">
</p>

<h1 align="center">FOSSGRAM</h1>

<p align="center">
  <b>Aprel Team 开源项目</b><br>
  无 Google 服务、无专有组件的独立 Telegram Android 客户端。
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

<p align="center"><b>Aprel Gram</b> — 基于 FOSSGRAM 构建的我们的客户端。</p>

<p align="center">
  <a href="https://gram.aprelteam.by"><img src="https://img.shields.io/badge/site-gram.aprelteam.by-6e7781?labelColor=6e7781" alt="Aprel Gram website"></a><br>
  <a href="https://aprelteam.by/gram"><img src="https://img.shields.io/badge/profile-aprelteam.by%2Fgram-6e7781?labelColor=6e7781" alt="Aprel Gram profile"></a>
</p>

<p align="center">
  <a href="README.md">🇷🇺 Русский</a> ·
  <a href="README.be.md">🇧🇾 Беларуская</a> ·
  <b>🇨🇳 中文</b> ·
  <a href="README.en.md">🇬🇧 English</a>
</p>

---

**FOSSGRAM** 是由 **Aprel Team** 开发的独立 Telegram Android 客户端。无 Google 服务，无专有依赖。

| | |
|---|---|
| **版本** | 13.5.0 (74949) |
| **包名** | `by.aprelteam.fossgram` |
| **许可证** | GPL-2.0 |
| **最低 Android 版本** | 7.0 (API 24) |
| **官方频道** | <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelgram](https://t.me/aprelgram) |
| **官方聊天** | <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelgramchat](https://t.me/aprelgramchat) |
| **插件频道** | <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelplugins](https://t.me/aprelplugins) |

### FOSSGRAM 两个版本

两个构建版本拥有相同的名称、版本和 `applicationId`，是同一个 FOSSGRAM。第二个版本仅在插件支持上有所不同。

| 构建 | 插件 | 发布文件 |
|---|---|---|
| **Standard** | 无 | `FOSSGRAM.v13.5.0.74949.apk` |
| **Plugins** | 有 | `FOSSGRAM.v13.5.0.74949.Plugins.Test.apk` |

两者均从同一份源代码构建。Standard 构建不包含 Python SDK、hook 库或插件管理器。

### 替换与移除的组件

- **Firebase Cloud Messaging** → Telegram 自有推送服务，默认启用 keep-alive 长连接。
- **Google Maps / Fused Location** → OpenStreetMap（osmdroid）和系统 `LocationManager`。
- **Google Play Services Vision** → ZXing 二维码和条形码扫描。
- **ML Kit** → 本地启发式语言检测。
- **Google Play Billing** → 本地 FOSS 空实现，通过 Telegram 账单支付。
- **Google Sign-In、Play Integrity、SafetyNet、reCAPTCHA、FPNV、Google Pay / Wallet、Chromecast、HockeyApp、Huawei Push** — 已完全移除。
- **专有预编译库** → BoringSSL、FFmpeg、libvpx、libwebp 等全部从源码编译。
- **Google 表情** → Noto/Twemoji 表情集。
- **广告、分析和隐藏的 Google 网络请求** — 不存在。
- **人为内容限制** — 不适用。

### 明确的限制

- Chromecast、Google Pay、人脸识别、对象分割、reCAPTCHA 和 FPNV **有意不可用**：这是 FOSS 空实现，不是错误。
- Plugins 构建仅支持 `armeabi-v7a` 和 `arm64-v8a`，因为 hook 库（FOSSHOOK / LSPlant）没有 x86 版本。
- 源码不附带 Telegram API 密钥：自行构建需要自己的 `api_id` 和 `api_hash`。

### 插件

Plugins 构建包含完整的插件管理器：已安装列表、真正的开关、设置、权限、隔离区，以及直接从 FOSSGRAM 安装文件。

支持的格式：

- **Python 插件** — `.plugin`、`.plugin.zip`、`.py`、`.py.zip`。
- **Elyx 归档** — `.elyx`、`.eaf`、`.elyx.zip`、`.eaf.zip`。
- **JavaScript 插件** — `.js`、`.mjs`、`.cjs`、`.js.zip`、`.inu.js`（可识别、检查并安装到隔离存储）。
- **Java / DEX / Xposed** — `.jar`、`.dex`、`.xposed`、`.xposed.jar`、`.xposed.dex`（可识别和检查；执行取决于可用的 runtime）。
- **别名** — `.meow`、`.aptm`、`.meow.zip`、`.aptm.zip`；不重写内容，通过文件签名识别格式。

安装方式：

1. 在 FOSSGRAM 中打开 **设置 → 插件 → 从文件安装**。
2. 在文件管理器中打开插件文件，或在聊天中点击它 — FOSSGRAM 接收 `VIEW`/`SEND` intent。
3. 将文件发送到聊天并点击“安装”。

安装前 FOSSGRAM 会：

- 读取元数据并检查 `id`、应用版本和 SDK 版本；
- 检查归档内容并拒绝不安全路径（zip-slip、绝对路径、过大的文件）；
- 静态分析插件能力（网络、文件、hook、JVM、DEX、Xposed）；
- 显示请求的权限，仅在确认后授予；
- 记录插件操作审计日志，插件无法清除；
- 支持信任级别 `unknown` / `trusted` / `isolated` 和安全模式；
- 在用户明确允许前阻止未知来源安装。

### 通知

常驻通知、后台运行和隐藏通知渠道：[Notifications.zh.md](Notifications.zh.md)。

### 社区

- <img src="metadata/telegram.svg" width="16" height="16" alt=""> **官方频道** — [t.me/aprelgram](https://t.me/aprelgram)
- <img src="metadata/telegram.svg" width="16" height="16" alt=""> **官方聊天** — [t.me/aprelgramchat](https://t.me/aprelgramchat)
- <img src="metadata/telegram.svg" width="16" height="16" alt=""> **插件频道** — [t.me/aprelplugins](https://t.me/aprelplugins)
- <img src="metadata/fa-discord.svg" width="16" height="16" alt=""> [Discord](https://discord.aprelteam.by)
- <img src="metadata/fa-matrix.svg" width="16" height="16" alt=""> [Matrix](https://matrix.aprelteam.by)
- <img src="metadata/fa-code.svg" width="16" height="16" alt=""> [Aprel Code](https://code.aprelteam.by/aprelkun/fossgram)
- <img src="metadata/fa-bug.svg" width="16" height="16" alt=""> [Aprel Forum](https://forum.aprelteam.by/mur/fossgram/?id=1014)
- <img src="metadata/globe.svg" width="16" height="16" alt=""> [FOSSGRAM 官方网站](https://fossgram.aprelteam.by)
- <img src="metadata/cat-paw.svg" width="16" height="16" alt=""> [FOSSGRAM 名片](https://aprelteam.by/fossgram)

### Aprel Gram

**Aprel Gram** 基于 FOSSGRAM 创建。项目沿用同一个官方频道和聊天：

- <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelgram](https://t.me/aprelgram)
- <img src="metadata/telegram.svg" width="16" height="16" alt=""> [@aprelgramchat](https://t.me/aprelgramchat)
- <img src="metadata/globe.svg" width="16" height="16" alt=""> [Aprel Gram 官方网站](https://gram.aprelteam.by)
- <img src="metadata/cat-paw.svg" width="16" height="16" alt=""> [Aprel Gram 名片](https://aprelteam.by/gram)


### 支持项目

[![Donate](https://img.shields.io/badge/donate-aprelteam.by-6e7781?style=for-the-badge&labelColor=6e7781)](https://donate.aprelteam.by)

### 构建

需要 Android Studio 2025.1.4+、Android SDK 36、build-tools 36.0.0、NDK **29.0.14206865**（LSPlant 需要 LLVM 21）、CMake 3.22.1、JDK 17。

1. 克隆仓库并包含子模块：
   ```bash
   git clone --recursive https://github.com/aprelteam/FOSSGRAM.git
   ```
2. 创建 `local.properties`，写入 `sdk.dir=/path/to/Android/Sdk`，或设置 `ANDROID_HOME`。
3. 创建 `TMessagesProj/API_KEYS` 并填入自己的密钥（构建必需）：
   ```
   APP_ID = 12345
   APP_HASH = aaaaaaaabbbbbbccccccfffffff001122
   ```
   公共 `api_id = 4` 已被禁用。可在 https://core.telegram.org/api/obtaining_api_id 获取密钥。
4. 构建所需版本：
   ```bash
   ./gradlew :TMessagesProj_App:assembleAfatRelease
   ./gradlew :TMessagesProj_App:assembleAfatPluginsRelease
   ```

### GitHub 构建

[`.github/workflows/release.yml`](.github/workflows/release.yml) 会在推送 `v*` 标签或手动触发时构建两个版本。需要以下 secrets：

- `RELEASE_KEYSTORE_BASE64`、`RELEASE_STORE_PASSWORD`、`RELEASE_KEY_PASSWORD`、`RELEASE_KEY_ALIAS`；
- `TELEGRAM_API_ID`、`TELEGRAM_API_HASH` — 自己的密钥（不能是 `4`）。

### 验证发布

```bash
apksigner verify --print-certs "FOSSGRAM.v13.5.0.74949.apk"
sha256sum "FOSSGRAM.v13.5.0.74949.apk"
```

APK 使用项目发布 keystore 签名；证书应包含 `CN=Oleg Aprel, O=Aprel Team`。

