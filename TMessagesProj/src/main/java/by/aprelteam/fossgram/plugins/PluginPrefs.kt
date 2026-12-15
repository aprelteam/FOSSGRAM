/*

 This is the source code of FOSSGRAM for Android.

 Plugin engine preferences. Replaces exteraGram's global ExteraConfig storage:
 only the keys the plugin engine itself needs are kept here.

*/

package by.aprelteam.fossgram.plugins

import android.content.Context
import android.content.SharedPreferences
import org.telegram.messenger.ApplicationLoader

/**
 * Whether the plugin subsystem was compiled into this APK. Set from the app
 * module (BuildConfig.PLUGINS_ENABLED) before ApplicationLoader.onCreate().
 */
object PluginsBuildConfig {
    @JvmStatic
    var enabled: Boolean = false
}

val preferences: SharedPreferences by lazy {
    ApplicationLoader.applicationContext.getSharedPreferences(
        "fossgram_plugins",
        Context.MODE_PRIVATE
    )
}

val editor: SharedPreferences.Editor get() = preferences.edit()

private fun getBoolean(key: String, defaultValue: Boolean): Boolean =
    preferences.getBoolean(key, defaultValue)

private fun setBoolean(key: String, value: Boolean) {
    preferences.edit().putBoolean(key, value).apply()
}

var pluginsEngine: Boolean
    get() = PluginsBuildConfig.enabled && getBoolean("pluginsEngine", true)
    set(value) = setBoolean("pluginsEngine", value)

var pluginsDevMode: Boolean
    get() = getBoolean("pluginsDevMode", false)
    set(value) = setBoolean("pluginsDevMode", value)

var pluginsSafeMode: Boolean
    get() = getBoolean("pluginsSafeMode", false)
    set(value) = setBoolean("pluginsSafeMode", value)

var pluginsCompactView: Boolean
    get() = getBoolean("pluginsCompactView", false)
    set(value) = setBoolean("pluginsCompactView", value)

var pluginsPySdkAutoUpdate: Boolean
    get() = getBoolean("pluginsPySdkAutoUpdate", false)
    set(value) = setBoolean("pluginsPySdkAutoUpdate", value)

var pluginsPySdkBetaVersions: Boolean
    get() = getBoolean("pluginsPySdkBetaVersions", false)
    set(value) = setBoolean("pluginsPySdkBetaVersions", value)

var pluginsDisableArtOpts: Boolean
    get() = getBoolean("pluginsDisableArtOpts", false)
    set(value) = setBoolean("pluginsDisableArtOpts", value)

var pluginsUnknownSources: Boolean
    get() = getBoolean("pluginsUnknownSources", false)
    set(value) = setBoolean("pluginsUnknownSources", value)

var pluginsStaticAnalysis: Boolean
    get() = getBoolean("pluginsStaticAnalysis", true)
    set(value) = setBoolean("pluginsStaticAnalysis", value)

var pinnedPlugins: Set<String>
    get() = preferences.getStringSet("pinnedPlugins", emptySet()) ?: emptySet()
    set(value) {
        preferences.edit().putStringSet("pinnedPlugins", HashSet(value)).apply()
    }

var sdkUpdateScheduleTimestamp: Long
    get() = preferences.getLong("sdkUpdateScheduleTimestamp", 0L)
    set(value) {
        preferences.edit().putLong("sdkUpdateScheduleTimestamp", value).apply()
    }
