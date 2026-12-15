package by.aprelteam.fossgram.plugins

import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap

/** Permission keys shared by exteraGram-style and Inugram-style plugins. */
object PluginPermissions {
    const val UI = "ui"
    const val MESSAGES_READ = "messages.read"
    const val MESSAGES_SEND = "messages.send"
    const val NETWORK = "network"
    const val FILES = "files"
    const val FILES_READ = "files.read"
    const val FILES_WRITE = "files.write"
    const val INTENTS = "intents"
    const val SETTINGS = "settings"
    const val HOOKS = "hooks"
    const val NATIVE = "native"
    const val JVM = "jvm"
    const val XPOSED = "xposed"
    const val DEX = "dex"
    const val MEDIA = "media"
    const val NOTIFICATIONS = "notifications"
    const val ACCOUNTS = "accounts"
    const val RPC = "rpc"
    const val RPC_READ = "rpc.read"
    const val RPC_WRITE = "rpc.write"
    const val UPDATES = "updates"
    const val SEND_INTERCEPT = "send.intercept"
    const val RECEIVE_INTERCEPT = "receive.intercept"
    const val STORAGE = "storage"
    const val CLIPBOARD = "clipboard"
    const val BLOBS = "blobs"
    const val FS = "fs"
    const val FETCH = "fetch"
    const val CANVAS = "canvas"
    const val SCREENS = "screens"
    const val ROUTINES = "routines"
    const val TELEGRAM = "telegram"

    val known: List<String> = listOf(
        UI, MESSAGES_READ, MESSAGES_SEND, NETWORK, FILES, FILES_READ, FILES_WRITE,
        INTENTS, SETTINGS, HOOKS, NATIVE, JVM, XPOSED, DEX, MEDIA, NOTIFICATIONS,
        ACCOUNTS, RPC, RPC_READ, RPC_WRITE, UPDATES, SEND_INTERCEPT, RECEIVE_INTERCEPT,
        STORAGE, CLIPBOARD, BLOBS, FS, FETCH, CANVAS, SCREENS, ROUTINES, TELEGRAM,
    )

    val requestable: List<String> = known.filter { it != UI }
    val dangerous: Set<String> = setOf(HOOKS, NATIVE, JVM, XPOSED, DEX, FILES, FILES_WRITE, INTENTS, SETTINGS)

    private fun prefsKey(pluginId: String): String = "plugin_permissions_$pluginId"

    fun isKnown(permission: String?): Boolean = permission in known
    fun isDangerous(permission: String): Boolean = permission in dangerous

    fun sanitize(permissions: Iterable<String>?): List<String> {
        if (permissions == null) return emptyList()
        val set = permissions.toSet()
        return known.filter { it in set }
    }

    fun hasRecord(pluginId: String?): Boolean =
        pluginId != null && preferences.contains(prefsKey(pluginId))

    fun getStored(pluginId: String?): List<String> {
        if (pluginId == null) return emptyList()
        val raw = preferences.getString(prefsKey(pluginId), "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return sanitize(raw.split(',').map { it.trim() })
    }

    fun setGranted(pluginId: String?, permissions: Iterable<String>) {
        if (pluginId.isNullOrBlank()) return
        val clean = sanitize(permissions + listOf(UI)).filter { it != UI }
        preferences.edit().putString(prefsKey(pluginId), clean.joinToString(",")).apply()
        PluginAudit.record(pluginId, "permissions", "settings", "permissions updated", true)
    }

    fun grant(pluginId: String, permission: String) {
        if (!isKnown(permission)) return
        setGranted(pluginId, getStored(pluginId) + permission)
    }

    fun revoke(pluginId: String, permission: String) {
        if (permission == UI) return
        setGranted(pluginId, getStored(pluginId) - permission)
    }

    fun clear(pluginId: String?) {
        if (pluginId == null) return
        preferences.edit().remove(prefsKey(pluginId)).apply()
    }

    fun getEffective(pluginId: String?): List<String> {
        if (pluginId == null) return listOf(UI)
        val stored = if (hasRecord(pluginId)) getStored(pluginId) + UI else listOf(UI)
        val level = PluginTrustLevel.getLevel(pluginId)
        if (level == PluginTrustLevel.ISOLATED) return listOf(UI)
        val result = stored.toMutableList()
        if (level != PluginTrustLevel.TRUSTED) {
            result.remove(HOOKS)
            result.remove(NATIVE)
            result.remove(JVM)
            result.remove(XPOSED)
            result.remove(DEX)
        }
        return result.distinct()
    }

    fun has(pluginId: String?, permission: String): Boolean {
        if (permission == UI) return true
        if (pluginsSafeMode && permission != UI) return false
        return permission in getEffective(pluginId)
    }

    /** Universal fail-closed checkpoint used by plugin runtimes. */
    fun require(pluginId: String?, permission: String, action: String): Boolean {
        val allowed = has(pluginId, permission)
        PluginAudit.record(pluginId, action, permission, if (allowed) "allowed" else "denied", allowed)
        return allowed
    }
}

object PluginTrustLevel {
    const val UNKNOWN = 0
    const val TRUSTED = 1
    const val ISOLATED = 2

    private const val PREFIX = "plugin_trust_level_"

    fun getLevel(pluginId: String?): Int {
        if (pluginId == null) return UNKNOWN
        return preferences.getInt(PREFIX + pluginId, UNKNOWN)
    }

    fun setLevel(pluginId: String, level: Int) {
        preferences.edit().putInt(PREFIX + pluginId, level.coerceIn(UNKNOWN, ISOLATED)).apply()
    }
}

/** Bounded in-memory plugin activity journal; no plugin can erase its own record. */
object PluginAudit {
    private const val LIMIT = 500

    data class Entry(
        val timestamp: Long,
        val pluginId: String,
        val event: String,
        val category: String,
        val detail: String,
        val allowed: Boolean,
        var count: Int = 1,
    )

    private val entries = ArrayDeque<Entry>(LIMIT)
    private val profile = ConcurrentHashMap<String, ConcurrentHashMap<String, IntArray>>()

    @Synchronized
    fun record(pluginId: String?, event: String, category: String, detail: String = "", allowed: Boolean = true) {
        if (pluginId.isNullOrBlank()) return
        val safeDetail = detail.take(500)
        val last = entries.peekLast()
        if (last != null && last.pluginId == pluginId && last.event == event &&
            last.detail == safeDetail && last.allowed == allowed
        ) {
            last.count++
        } else {
            if (entries.size >= LIMIT) entries.pollFirst()
            entries.addLast(Entry(System.currentTimeMillis(), pluginId, event, category, safeDetail, allowed))
        }
        val perPlugin = profile.getOrPut(pluginId) { ConcurrentHashMap() }
        val counters = perPlugin.getOrPut(category) { intArrayOf(0, 0) }
        counters[if (allowed) 0 else 1]++
    }

    @Synchronized
    fun entries(pluginId: String? = null): List<Entry> =
        entries.filter { pluginId == null || it.pluginId == pluginId }.map { it.copy() }

    @Synchronized
    fun profile(pluginId: String): Map<String, IntArray> =
        profile[pluginId]?.mapValues { it.value.copyOf() }.orEmpty()

    @Synchronized
    fun forget(pluginId: String) {
        entries.removeIf { it.pluginId == pluginId }
        profile.remove(pluginId)
    }
}

/** Conservative source review; it informs users and never silently sandboxes in-process code. */
object PluginCapabilityScan {
    private val rules = listOf(
        Regex("""\b(java|javax|android\.os|android\.content|android\.app|kotlin)\b""") to PluginPermissions.JVM,
        Regex("""\b(Xposed|XC_MethodHook|XposedBridge|hookMethod|hookAllMethods|addXposedHook|xposed)\b""", RegexOption.IGNORE_CASE) to PluginPermissions.XPOSED,
        Regex("""\b(DexClassLoader|InMemoryDexClassLoader|PathClassLoader|DexMaker|dex)\b""", RegexOption.IGNORE_CASE) to PluginPermissions.DEX,
        Regex("""\b(System\.load|System\.loadLibrary|ctypes|CDLL|FFI|native)\b""", RegexOption.IGNORE_CASE) to PluginPermissions.NATIVE,
        Regex("""\b(requests|urllib|urlopen|httpx|fetch|XMLHttpRequest|socket|OkHttp)\b""", RegexOption.IGNORE_CASE) to PluginPermissions.NETWORK,
        Regex("""\b(File|Path|open|readFile|writeFile|unlink|rename|mkdir)\b""", RegexOption.IGNORE_CASE) to PluginPermissions.FILES,
        Regex("""\b(sendMessage|send_message|sendText|deleteMessage|editMessage|messages_send)\b""", RegexOption.IGNORE_CASE) to PluginPermissions.MESSAGES_SEND,
        Regex("""\b(getMessages|readMessages|messages_read|getDialogs|getChat|getUser)\b""", RegexOption.IGNORE_CASE) to PluginPermissions.MESSAGES_READ,
        Regex("""\b(Intent|startActivity|openUrl|openURL|browse)\b""") to PluginPermissions.INTENTS,
        Regex("""\b(SharedPreferences|MessagesController|UserConfig|setGranted|settings)\b""", RegexOption.IGNORE_CASE) to PluginPermissions.SETTINGS,
    )

    fun scan(source: String): List<String> = rules.filter { it.first.containsMatchIn(source) }
        .map { it.second }.distinct().sorted()
}

/** Safe-mode state shared with the existing exteraGram-derived watchdog. */
object PluginSafeMode {
    var enabled: Boolean
        get() = pluginsSafeMode
        set(value) { pluginsSafeMode = value }

    fun checkpoint(pluginId: String?, action: String): Boolean {
        val allowed = !enabled
        PluginAudit.record(pluginId, action, "safe-mode", if (allowed) "allowed" else "denied", allowed)
        return allowed
    }
}
