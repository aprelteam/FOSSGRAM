# 通知

**语言：** [🇷🇺 Русский](Notifications.md) · [🇧🇾 Беларуская](Notifications.be.md) · <b>🇨🇳 中文</b> · [🇬🇧 English](Notifications.en.md)

在 Android 8.0+ 上，系统可能限制应用的后台运行。为保持 Telegram 连接，FOSSGRAM 可能显示**常驻通知**。没有后台连接时，Android 可能延迟或暂停新消息。

FOSSGRAM 使用 Telegram 自带的推送通知机制和 FOSSGRAM 后台连接，不需要 Google 服务。常驻通知可能是保持应用进程运行的备用方式。

## 隐藏或降低优先级

1. 长按 FOSSGRAM 通知，或打开它的通知渠道设置。
2. 降低渠道优先级 / 重要性，或隐藏该渠道。
3. Android 可能显示“应用正在使用电池”的系统提示，通常也可以禁用该提示。

隐藏通知不保证后台运行：如果通知或后台工作不被允许，Android 可能停止 FOSSGRAM。[Android 后台运行文档](https://developer.android.com/about/versions/oreo/background#services)。
