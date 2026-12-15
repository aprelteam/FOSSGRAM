/*
 * FOSSGRAM JavaScript plugin runtime.
 *
 * Per-plugin key/value storage shared by `localStorage`, `inu.storage` and the
 * native settings screen. Keys are namespaced with a separator that cannot
 * appear in a plugin id, so one plugin can never enumerate another's keys.
 */

package by.aprelteam.fossgram.plugins.js

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.FileLog
import org.telegram.messenger.Utilities

internal object JsPluginStorage {
    private const val SEPARATOR = "\u0001"
    private const val PREFS_NAME = "js_plugin_storage"

    private val prefs: SharedPreferences by lazy {
        ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun key(pluginId: String, name: String) = pluginId + SEPARATOR + name

    fun get(pluginId: String, name: String): String? = try {
        prefs.getString(key(pluginId, name), null)
    } catch (t: Throwable) {
        FileLog.e("JS storage read failed for $pluginId/$name", t)
        null
    }

    fun put(pluginId: String, name: String, value: String) {
        try {
            prefs.edit { putString(key(pluginId, name), value) }
        } catch (t: Throwable) {
            FileLog.e("JS storage write failed for $pluginId/$name", t)
        }
    }

    fun remove(pluginId: String, name: String) {
        try {
            prefs.edit { remove(key(pluginId, name)) }
        } catch (t: Throwable) {
            FileLog.e("JS storage delete failed for $pluginId/$name", t)
        }
    }

    fun clear(pluginId: String) {
        try {
            val prefix = pluginId + SEPARATOR
            prefs.edit {
                for (name in prefs.all.keys) {
                    if (name.startsWith(prefix)) remove(name)
                }
            }
        } catch (t: Throwable) {
            FileLog.e("JS storage clear failed for $pluginId", t)
        }
    }

    fun keys(pluginId: String): List<String> {
        return try {
            val prefix = pluginId + SEPARATOR
            prefs.all.keys
                .filter { it.startsWith(prefix) }
                .map { it.substring(prefix.length) }
                .sorted()
        } catch (t: Throwable) {
            FileLog.e("JS storage list failed for $pluginId", t)
            emptyList()
        }
    }

    fun getAll(pluginId: String): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        for (name in keys(pluginId)) {
            val value = get(pluginId, name) ?: continue
            result[name] = value
        }
        return result
    }

    /** Writes a value without blocking the JS thread on disk I/O. */
    fun putAsync(pluginId: String, name: String, value: String) {
        Utilities.globalQueue.postRunnable { put(pluginId, name, value) }
    }
}
