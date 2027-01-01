/*
 * FOSSGRAM JavaScript plugin engine.
 *
 * Loads `.js` / `.inu.js` plugins from the shared plugins directory and runs
 * each enabled plugin in its own QuickJS context on a single, dedicated JS
 * thread. The engine deliberately owns no Telegram internals: everything a
 * plugin can do is expressed through the `inu` prelude and the JSON host
 * bridge in InuRuntime.
 */

package by.aprelteam.fossgram.plugins.js

import android.content.Context
import androidx.core.content.edit
import by.aprelteam.fossgram.plugins.Plugin
import by.aprelteam.fossgram.plugins.PluginFormat
import by.aprelteam.fossgram.plugins.PluginPackage
import by.aprelteam.fossgram.plugins.PluginsConstants
import by.aprelteam.fossgram.plugins.PluginsController
import by.aprelteam.fossgram.plugins.hooks.PluginsHooks
import by.aprelteam.fossgram.plugins.models.SettingItem
import by.aprelteam.fossgram.plugins.pip.PipController
import by.aprelteam.fossgram.plugins.pluginsSafeMode
import by.aprelteam.fossgram.plugins.ui.JsPluginSettingsActivity
import by.aprelteam.fossgram.plugins.ui.PluginDialogs
import by.aprelteam.fossgram.plugins.ui.components.InstallPluginBottomSheet
import by.aprelteam.fossgram.plugins.ui.components.PluginFileViewer
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.BuildVars
import org.telegram.messenger.FileLog
import org.telegram.messenger.LocaleController
import org.telegram.messenger.MessageObject
import org.telegram.messenger.R
import org.telegram.messenger.SendMessagesHelper
import org.telegram.messenger.Utilities
import org.telegram.tgnet.TLObject
import org.telegram.tgnet.TLRPC
import org.telegram.tlgen.*
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.LaunchActivity
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArraySet

class JavaScriptPluginsEngine : PluginsController.PluginsEngine {

    companion object {
        const val SDK_VERSION = "1.0.0"

        private const val FILE_SUFFIX = ".inu.js"
        private const val GENERIC_SUFFIX = ".js"
        private const val DATA_DIR = "plugins-data"

        private val JS_SUFFIXES = setOf(".js", ".mjs", ".cjs", ".inu.js")

        private val prefs by lazy {
            ApplicationLoader.applicationContext.getSharedPreferences(
                "js_plugin_state",
                android.content.Context.MODE_PRIVATE
            )
        }

        fun pluginDataDir(pluginId: String): File {
            val dir = File(ApplicationLoader.getFilesDirFixed(), "$DATA_DIR${File.separator}$pluginId")
            if (!dir.exists()) dir.mkdirs()
            return dir
        }

        private fun enabledKey(pluginId: String) = "enabled_$pluginId"
    }

    private val lock = Any()
    private var thread: JsThread? = null
    private val runtimes = ConcurrentHashMap<String, InuRuntime>()
    private val fileNames = ConcurrentHashMap<String, String>()
    private val settingsObservers =
        ConcurrentHashMap<String, MutableSet<() -> Unit>>()

    // ------------------------------------------------------------- lifecycle

    override fun isPlugin(file: File?, messageObject: MessageObject?): Boolean {
        if (file == null) return false
        val name = (messageObject?.documentName ?: file.name).lowercase(Locale.ROOT)
        val suffix = PluginFormat.matchingSupportedSuffix(name)
            ?: if (PluginFormat.isAlias(name)) PluginFormat.aliasTargetSuffix(name, "") else null
        if (!suffix.isNullOrEmpty()) {
            if (suffix in JS_SUFFIXES || suffix == ".js.zip") return true
            if (suffix == ".plugin" || suffix == ".py" || suffix == ".elyx") return false
        }
        return try {
            PluginPackage.detectKind(file) == PluginPackage.Kind.JAVASCRIPT
        } catch (_: Throwable) {
            false
        }
    }

    override fun parsePluginMetadata(filePath: String?): Map<String, String>? {
        if (filePath.isNullOrEmpty()) return null
        val file = File(filePath)
        if (!file.isFile) return null
        val metadata = InuMetadata.parse(file) ?: return null
        val map = LinkedHashMap<String, String>()
        map["id"] = metadata.id
        map["name"] = metadata.name
        metadata.author?.let { map["author"] = it }
        metadata.version?.let { map["version"] = it }
        metadata.description?.let { map["description"] = it }
        metadata.icon?.let { map["icon"] = it }
        if (metadata.grants.isNotEmpty()) map["requirements"] = metadata.grants.joinToString(", ")
        map["app_version"] = ">=$BUILD_VERSION_SNAPSHOT"
        map["sdk_version"] = ">=$SDK_VERSION"
        return map
    }

    override fun isEngineAvailable(): Boolean {
        // The JS thread is only created by init, which itself only runs when
        // the plugins feature is enabled.
        val t = thread
        return t != null && t.isAlive
    }

    override fun init(callback: Runnable) {
        val js = ensureThread()
        js.post {
            try {
                scanPlugins()
            } catch (t: Throwable) {
                FileLog.e("JavaScript plugin scan failed", t)
            }
            PluginsController.getInstance().notifyPluginsChanged()
            AndroidUtilities.runOnUIThread(callback)
        }
    }

    private fun ensureThread(): JsThread {
        synchronized(lock) {
            val current = thread
            if (current != null && current.isAlive) return current
            val created = JsThread("fossgram-inu")
            thread = created
            return created
        }
    }

    private fun scanPlugins() {
        val controller = PluginsController.getInstance()
        val dir = controller.pluginsDir
        if (!dir.exists()) dir.mkdirs()
        val files = dir.listFiles { file ->
            file.isFile && isJsFile(file.name)
        } ?: return

        val seen = HashSet<String>()
        for (file in files.sortedBy { it.name.lowercase(Locale.ROOT) }) {
            val metadata = try {
                InuMetadata.parse(file) ?: InuMetadata.fallback(file.name)
            } catch (t: Throwable) {
                FileLog.e("Cannot parse JavaScript plugin ${file.name}", t)
                continue
            }
            if (!isValidId(metadata.id)) {
                FileLog.e("Skipping JavaScript plugin ${file.name}: invalid id '${metadata.id}'")
                continue
            }
            if (!seen.add(metadata.id)) {
                FileLog.w("Skipping duplicate JavaScript plugin id '${metadata.id}'")
                continue
            }
            fileNames[metadata.id] = file.name
            val plugin = buildPlugin(metadata)
            val previous = controller.plugins.put(metadata.id, plugin)
            if (previous != null && previous.getEngine() != PluginsConstants.JAVASCRIPT) {
                controller.plugins[metadata.id] = previous
                fileNames.remove(metadata.id)
                FileLog.w("JavaScript plugin '${metadata.id}' conflicts with an existing plugin")
                continue
            }

            val enabled = prefs.getBoolean(enabledKey(metadata.id), false)
            if (pluginsSafeMode) {
                plugin.setEnabled(false)
                continue
            }
            if (enabled) {
                try {
                    startPlugin(plugin, file)
                } catch (t: Throwable) {
                    FileLog.e("Failed to start JavaScript plugin ${metadata.id}", t)
                    plugin.setError(t)
                    prefs.edit { putBoolean(enabledKey(metadata.id), false) }
                }
            } else {
                plugin.setEnabled(false)
            }
        }
    }

    private fun buildPlugin(metadata: InuMetadata): Plugin {
        return Plugin(metadata.id, metadata.name).apply {
            setEngine(PluginsConstants.JAVASCRIPT)
            setAuthor(metadata.author ?: LocaleController.getString(R.string.PluginNoAuthor))
            setDescription(
                metadata.description ?: LocaleController.getString(R.string.PluginNoDescription)
            )
            setVersion(metadata.version ?: "1.0")
            setIcon(metadata.icon)
            setAppVersion(">=$BUILD_VERSION_SNAPSHOT")
            setSdkVersion(">=$SDK_VERSION")
        }
    }

    private fun startPlugin(plugin: Plugin, file: File) {
        val source = file.readText(Charsets.UTF_8)
        val runtime = InuRuntime(
            pluginId = plugin.getId(),
            pluginName = plugin.getName(),
            pluginAuthor = plugin.getAuthor(),
            pluginVersion = plugin.getVersion(),
            pluginDescription = plugin.getDescription(),
            fileName = file.name,
            thread = ensureThread(),
            onSettingsChanged = { id -> notifySettingsChanged(id) },
        )
        runtime.start(source)
        runtimes.put(plugin.getId(), runtime)?.close()
        plugin.setError(null)
        plugin.setEnabled(true)
        if (runtime.hasSettingsPage) {
            PluginsController.getInstance().loadPluginSettings(plugin.getId())
        } else {
            PluginsController.getInstance().invalidatePluginSettings(plugin.getId())
        }
    }

    override fun checkDevServer() {
        // JavaScript plugins have no dev server; reloads happen through the
        // normal enable/disable path.
    }

    override fun shutdown(callback: Runnable) {
        val js = thread
        if (js == null) {
            runtimes.clear()
            callback.run()
            return
        }
        js.post {
            for (id in ArrayList(runtimes.keys)) {
                runCatching { runtimes.remove(id)?.close() }
                    .onFailure { FileLog.e("Failed to close JavaScript plugin $id", it) }
            }
            runtimes.clear()
            fileNames.clear()
            js.stop()
            synchronized(lock) {
                if (thread === js) thread = null
            }
            AndroidUtilities.runOnUIThread(callback)
        }
    }

    override fun setPluginEnabled(
        pluginId: String,
        enabled: Boolean,
        callback: Utilities.Callback<String>?,
    ) {
        val js = ensureThread()
        js.post {
            var error: String? = null
            try {
                val controller = PluginsController.getInstance()
                val plugin = controller.plugins[pluginId]
                    ?: throw IllegalStateException("Plugin not found: $pluginId")
                if (enabled) {
                    val file = pluginFile(pluginId)
                        ?: throw IllegalStateException("Plugin file not found: $pluginId")
                    startPlugin(plugin, file)
                    prefs.edit { putBoolean(enabledKey(pluginId), true) }
                } else {
                    runtimes.remove(pluginId)?.close()
                    plugin.setEnabled(false)
                    prefs.edit { putBoolean(enabledKey(pluginId), false) }
                    controller.invalidatePluginSettings(pluginId)
                }
                controller.notifyPluginsChanged()
            } catch (t: Throwable) {
                FileLog.e("Failed to ${if (enabled) "enable" else "disable"} JavaScript plugin $pluginId", t)
                error = t.message ?: t.javaClass.simpleName
            }
            if (callback != null) {
                AndroidUtilities.runOnUIThread { callback.run(error) }
            }
        }
    }

    override fun deletePlugin(pluginId: String, callback: Utilities.Callback<String>?) {
        val js = ensureThread()
        js.post {
            var error: String? = null
            try {
                runtimes.remove(pluginId)?.close()
                fileNames.remove(pluginId)
                val file = pluginFile(pluginId)
                if (file != null && file.exists() && !file.delete()) {
                    error = "Could not delete ${file.name}"
                }
                prefs.edit { remove(enabledKey(pluginId)) }
                JsPluginStorage.clear(pluginId)
                pluginDataDir(pluginId).deleteRecursively()
                val controller = PluginsController.getInstance()
                controller.invalidatePluginSettings(pluginId)
                controller.clearPluginSettingsPreferences(pluginId, true)
                controller.plugins.remove(pluginId)
                controller.notifyPluginsChanged()
            } catch (t: Throwable) {
                FileLog.e("Failed to delete JavaScript plugin $pluginId", t)
                error = t.message ?: t.javaClass.simpleName
            }
            if (callback != null) {
                AndroidUtilities.runOnUIThread { callback.run(error) }
            }
        }
    }

    override fun getPluginPath(id: String): String? {
        return pluginFile(id)?.absolutePath
    }

    override fun canOpenInExternalApp(): Boolean = true

    override fun openInExternalApp(id: String) {
        val fragment = LaunchActivity.getSafeLastFragment() ?: return
        val file = pluginFile(id) ?: return
        if (file.exists()) {
            try {
                PluginFileViewer.open(fragment, file, id + FILE_SUFFIX)
            } catch (t: Throwable) {
                FileLog.e("Failed to open JavaScript plugin $id", t)
            }
        }
    }

    override fun sharePlugin(id: String) {
        val fragment = LaunchActivity.getSafeLastFragment() ?: return
        val context = fragment.parentActivity ?: return
        val source = pluginFile(id) ?: return
        try {
            val tempDir = File(ApplicationLoader.getFilesDirFixed(), "temp").apply { mkdirs() }
            val tempFile = File(tempDir, id + FILE_SUFFIX)
            source.copyTo(tempFile, overwrite = true)
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                ApplicationLoader.getApplicationId() + ".provider",
                tempFile
            )
            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/javascript"
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(android.content.Intent.createChooser(intent, null))
        } catch (t: Throwable) {
            FileLog.e("Failed to share JavaScript plugin $id", t)
        }
    }

    override fun loadPluginSettings(id: String): List<SettingItem>? {
        val runtime = runtimes[id] ?: return null
        return if (runtime.hasSettingsPage) emptyList() else null
    }

    override fun hasPluginSettings(id: String): Boolean {
        return runtimes[id]?.hasSettingsPage == true
    }

    override fun getPluginSetting(pluginId: String, key: String, defaultValue: Any?): Any? {
        val raw = JsPluginStorage.get(pluginId, key) ?: return defaultValue
        return when (defaultValue) {
            is Boolean -> raw.toBoolean()
            is Int -> raw.toIntOrNull() ?: defaultValue
            is Long -> raw.toLongOrNull() ?: defaultValue
            is Float -> raw.toFloatOrNull() ?: defaultValue
            is Double -> raw.toDoubleOrNull() ?: defaultValue
            else -> raw
        }
    }

    override fun setPluginSetting(pluginId: String, key: String, value: Any?) {
        JsPluginStorage.put(pluginId, key, value?.toString() ?: "")
    }

    override fun clearPluginSettings(pluginId: String) {
        JsPluginStorage.clear(pluginId)
    }

    override fun getAllPluginSettings(pluginId: String): Map<String, *>? {
        return JsPluginStorage.getAll(pluginId).ifEmpty { null }
    }

    override fun executeOnAppEvent(eventType: String) {
        val visible = when (eventType) {
            PluginsConstants.APP_RESUME -> true
            PluginsConstants.APP_PAUSE, PluginsConstants.APP_STOP -> false
            else -> return
        }
        for (runtime in runtimes.values) {
            runCatching { runtime.dispatchAppVisibility(visible) }
                .onFailure { FileLog.e("Failed to dispatch app event to JavaScript plugin", it) }
        }
    }

    override fun executePreRequestHook(
        requestName: String,
        account: Int,
        request: TLObject?,
        pluginId: String,
    ): PluginsController.HookResult<TLObject> = neutral()

    override fun executePostRequestHook(
        requestName: String,
        account: Int,
        response: TLObject?,
        error: TLRPC.TL_error?,
        pluginId: String,
    ): PluginsController.HookResult<PluginsHooks.PostRequestResult> = neutral()

    override fun executeUpdateHook(
        updateName: String,
        account: Int,
        update: TLGen_Update?,
        pluginId: String,
    ): PluginsController.HookResult<TLGen_Update> = neutral()

    override fun executeUpdatesHook(
        containerName: String,
        account: Int,
        updates: TLGen_Updates?,
        pluginId: String,
    ): PluginsController.HookResult<TLGen_Updates> = neutral()

    override fun executeSendMessageHook(
        account: Int,
        params: SendMessagesHelper.SendMessageParams?,
        pluginId: String,
    ): PluginsController.HookResult<SendMessagesHelper.SendMessageParams> = neutral()

    private fun <T> neutral() = PluginsController.HookResult<T>(null, false, false)

    override fun showInstallDialog(
        fragment: BaseFragment,
        params: InstallPluginBottomSheet.PluginInstallParams,
    ) {
        val activity = fragment.parentActivity ?: return
        val account = fragment.currentAccount
        PluginsController.runOnPluginsQueue {
            val validation = validatePlugin(params.filePath)
            AndroidUtilities.runOnUIThread {
                if (fragment.isFinished || fragment.isPaused || fragment.parentActivity !== activity ||
                    fragment.currentAccount != account || !AndroidUtilities.isActivityRunning(activity)
                ) {
                    return@runOnUIThread
                }
                if (validation.plugin != null) {
                    InstallPluginBottomSheet(fragment, validation, params).show()
                } else {
                    val detail = validation.error
                    PluginDialogs.showError(
                        fragment,
                        if (detail.isNullOrBlank()) {
                            LocaleController.formatString(
                                R.string.PluginInstallError,
                                File(params.filePath).name
                            )
                        } else {
                            LocaleController.formatString(
                                R.string.PluginInstallError,
                                File(params.filePath).name
                            ) + "\n\n" + detail
                        },
                        LocaleController.getString(R.string.PluginsImportFailed),
                    )
                }
            }
        }
    }

    override fun loadPluginFromFile(
        filePath: String,
        pluginMetadata: Plugin?,
        callback: Utilities.Callback<String>?,
        delegate: PipController.InstallerDelegate?,
    ) {
        PluginsController.runOnPluginsQueue {
            var error: String? = null
            try {
                val validation = if (pluginMetadata == null) validatePlugin(filePath) else null
                if (validation != null && validation.error != null) {
                    throw IllegalStateException(validation.error)
                }
                val plugin = pluginMetadata ?: requireNotNull(validation?.plugin)
                val id = plugin.getId()
                val controller = PluginsController.getInstance()
                val existing = controller.plugins[id]
                if (existing != null && existing.getEngine() != PluginsConstants.JAVASCRIPT) {
                    throw IllegalStateException("Plugin id '$id' is already used by another engine")
                }
                val source = File(filePath)
                if (!source.isFile) throw IOException("Plugin file not found")
                val targetName = id + FILE_SUFFIX
                val target = File(controller.pluginsDir, targetName)
                val wasEnabled = prefs.getBoolean(enabledKey(id), false) || existing?.isEnabled() == true

                val js = ensureThread()
                js.sync { runtimes.remove(id)?.close() }
                source.copyTo(target, overwrite = true)
                fileNames[id] = targetName

                plugin.setEngine(PluginsConstants.JAVASCRIPT)
                plugin.setEnabled(false)
                controller.plugins[id] = plugin
                controller.invalidatePluginSettings(id)

                if (wasEnabled && !pluginsSafeMode) {
                    js.sync { startPlugin(plugin, target) }
                    prefs.edit { putBoolean(enabledKey(id), true) }
                }
                controller.notifyPluginsChanged()
            } catch (t: Throwable) {
                FileLog.e("Failed to install JavaScript plugin from $filePath", t)
                error = t.message ?: t.javaClass.simpleName
            }
            if (callback != null) {
                AndroidUtilities.runOnUIThread { callback.run(error) }
            }
        }
    }

    // --------------------------------------------------------------- settings

    fun addSettingsObserver(pluginId: String, observer: () -> Unit) {
        settingsObservers.computeIfAbsent(pluginId) { CopyOnWriteArraySet() }.add(observer)
    }

    fun removeSettingsObserver(pluginId: String, observer: () -> Unit) {
        settingsObservers[pluginId]?.remove(observer)
    }

    private fun notifySettingsChanged(pluginId: String) {
        AndroidUtilities.runOnUIThread {
            for (observer in settingsObservers[pluginId].orEmpty()) {
                runCatching { observer() }.onFailure { FileLog.e(it) }
            }
        }
    }

    fun settingsSnapshot(pluginId: String): String {
        return runtimes[pluginId]?.settingsSnapshot() ?: "{\"title\":\"\",\"items\":[],\"bottomText\":null}"
    }

    fun dispatchSettingsEvent(
        pluginId: String,
        elementId: String,
        event: String,
        valueJson: String,
    ): Boolean {
        return runtimes[pluginId]?.dispatchSettingsEvent(elementId, event, valueJson) == true
    }

    fun dispatchSettingsBottom(pluginId: String): Boolean {
        return runtimes[pluginId]?.dispatchSettingsBottomButton() == true
    }

    override fun openPluginSettings(id: String, fragment: BaseFragment) {
        val plugin = PluginsController.getInstance().plugins[id] ?: return
        openPluginSettings(plugin, fragment)
    }

    override fun openPluginSettings(plugin: Plugin, fragment: BaseFragment) {
        AndroidUtilities.runOnUIThread {
            fragment.presentFragment(JsPluginSettingsActivity(plugin))
        }
    }

    override fun openPluginSetting(plugin: Plugin, linkAlias: String, fragment: BaseFragment) {
        openPluginSettings(plugin, fragment)
    }

    override fun openPluginSetting(pluginId: String, linkAlias: String, fragment: BaseFragment) {
        openPluginSettings(pluginId, fragment)
    }

    // ----------------------------------------------------------------- helpers

    private fun validatePlugin(filePath: String): PluginsController.PluginValidationResult {
        val file = File(filePath)
        if (!file.isFile) return PluginsController.PluginValidationResult(null, "Plugin file not found")
        val metadata = InuMetadata.parse(file) ?: InuMetadata.fallback(file.name)
        if (!isValidId(metadata.id)) {
            return PluginsController.PluginValidationResult(
                null,
                "Invalid plugin id '${metadata.id}': use 1-64 latin letters, digits, '.', '_' or '-' and start with a letter."
            )
        }
        val plugin = buildPlugin(metadata)
        val controller = PluginsController.getInstance()
        val existing = controller.plugins[metadata.id]
        if (existing != null && existing.getEngine() != PluginsConstants.JAVASCRIPT) {
            return PluginsController.PluginValidationResult(
                null,
                "Plugin id '${metadata.id}' is already used by another engine"
            )
        }
        return PluginsController.PluginValidationResult(plugin, null)
    }

    private fun isValidId(id: String): Boolean {
        if (id.length !in 1..64) return false
        if (!id[0].isLetter()) return false
        return id.all { it.isLetterOrDigit() || it == '.' || it == '_' || it == '-' }
    }

    private fun isJsFile(name: String): Boolean {
        val lower = name.lowercase(Locale.ROOT)
        return lower.endsWith(".js") && !lower.endsWith(".js.zip")
    }

    private fun pluginFile(pluginId: String): File? {
        val controller = PluginsController.getInstance()
        val name = fileNames[pluginId]
        if (name != null) {
            val file = File(controller.pluginsDir, name)
            if (file.isFile) return file
        }
        for (candidate in listOf(pluginId + FILE_SUFFIX, pluginId + GENERIC_SUFFIX)) {
            val file = File(controller.pluginsDir, candidate)
            if (file.isFile) {
                fileNames[pluginId] = candidate
                return file
            }
        }
        return null
    }

    private val BUILD_VERSION_SNAPSHOT: String
        get() = BuildVars.BUILD_VERSION_STRING
}
