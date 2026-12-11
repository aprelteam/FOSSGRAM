# Notifications

**Languages:** [🇷🇺 Русский](Notifications.md) · [🇧🇾 Беларуская](Notifications.be.md) · [🇨🇳 中文](Notifications.zh.md) · <b>🇬🇧 English</b>

On Android 8.0+, the system may restrict background work. To keep the Telegram connection active, FOSSGRAM may show a **persistent notification**. Without a background connection, Android may delay or suspend new messages.

FOSSGRAM uses Telegram's own push-notification mechanism and a FOSSGRAM background connection; Google services are not required. The persistent notification may be needed as a fallback way to keep the app process alive.

## Hiding or lowering priority

1. Long-press the FOSSGRAM notification or open its notification-channel settings.
2. Lower the channel priority / importance, or hide the channel.
3. Android may show a system warning that the app uses battery. That warning can usually be disabled too.

Hiding the notification does not guarantee background operation: Android may stop FOSSGRAM if the notification or background work is not allowed. [Android background-work documentation](https://developer.android.com/about/versions/oreo/background#services).
