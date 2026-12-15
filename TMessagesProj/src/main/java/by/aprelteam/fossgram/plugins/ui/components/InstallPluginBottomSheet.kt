/*

 This is the source code of FOSSGRAM for Android.

 Native plugin installation sheet. It replaces exteraGram's analyzer-driven
 sheet with a compact confirmation dialog while keeping the same engine calls.

*/

package by.aprelteam.fossgram.plugins.ui.components

import android.app.Activity
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import by.aprelteam.fossgram.plugins.Plugin
import by.aprelteam.fossgram.plugins.PluginCapabilityScan
import by.aprelteam.fossgram.plugins.PluginPermissions
import by.aprelteam.fossgram.plugins.PluginsController
import by.aprelteam.fossgram.plugins.pip.PipController
import by.aprelteam.fossgram.plugins.pluginsSafeMode
import by.aprelteam.fossgram.plugins.ui.PluginDialogs
import by.aprelteam.fossgram.plugins.pluginsUnknownSources
import by.aprelteam.fossgram.plugins.utils.chats.ChatUtils
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.LocaleController
import org.telegram.messenger.MessageObject
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.BottomSheet
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Cells.TextCheckCell
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Stories.recorder.ButtonWithCounterView
import java.io.File
import java.util.zip.ZipFile

class InstallPluginBottomSheet(
    private val fragment: BaseFragment,
    validationResult: PluginsController.PluginValidationResult,
    private val params: PluginInstallParams,
) : BottomSheet(fragment.parentActivity, false, fragment.resourceProvider) {

    private val plugin: Plugin = requireNotNull(validationResult.plugin)
    private var enableAfterInstallation = true
    private var installing = false
    private var cancellationRequested = false

    private val requestedPermissions = inferRequestedPermissions(File(params.filePath))
    private val grantedPermissions = requestedPermissions
        .filterNot { PluginPermissions.isDangerous(it) }
        .toMutableSet()

    private lateinit var installButton: ButtonWithCounterView

    init {
        val activity = fragment.parentActivity as Activity

        fixNavigationBar()

        val frameLayout = FrameLayout(activity)
        val linearLayout = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
        }
        frameLayout.addView(linearLayout)

        val title = TextView(activity).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText))
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20f)
            typeface = AndroidUtilities.bold()
            text = plugin.getName()
        }
        linearLayout.addView(
            title,
            LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT.toFloat(),
                0,
                24f,
                20f,
                24f,
                0f
            )
        )

        val meta = buildString {
            val author = plugin.getAuthor()
            val version = plugin.getVersion()
            if (!author.isNullOrEmpty()) {
                append(LocaleController.formatString(R.string.PluginAuthorInfo, author))
            }
            if (!version.isNullOrEmpty()) {
                if (isNotEmpty()) append('\n')
                append(LocaleController.formatString(R.string.PluginVersionInfo, version))
            }
        }
        if (meta.isNotEmpty()) {
            val metaView = TextView(activity).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                typeface = Typeface.DEFAULT
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText))
                text = meta
            }
            linearLayout.addView(
                metaView,
                LayoutHelper.createFrame(
                    LayoutHelper.MATCH_PARENT,
                    LayoutHelper.WRAP_CONTENT.toFloat(),
                    0,
                    21f,
                    6f,
                    21f,
                    0f
                )
            )
        }

        val description = plugin.getDescription()
        if (!description.isNullOrEmpty()) {
            val descriptionView = TextView(activity).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                typeface = Typeface.DEFAULT
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
                setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText))
                text = description
            }
            linearLayout.addView(
                descriptionView,
                LayoutHelper.createFrame(
                    LayoutHelper.MATCH_PARENT,
                    LayoutHelper.WRAP_CONTENT.toFloat(),
                    0,
                    21f,
                    12f,
                    21f,
                    0f
                )
            )
        }

        val blocked = !params.trusted && !pluginsUnknownSources
        if (blocked) {
            val warning = TextView(activity).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                typeface = Typeface.DEFAULT
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
                setTextColor(getThemedColor(Theme.key_text_RedRegular))
                text = LocaleController.getString(R.string.PluginUnknownSourceWarning)
            }
            linearLayout.addView(
                warning,
                LayoutHelper.createFrame(
                    LayoutHelper.MATCH_PARENT,
                    LayoutHelper.WRAP_CONTENT.toFloat(),
                    0,
                    21f,
                    12f,
                    21f,
                    0f
                )
            )
        }

        val enableCell = TextCheckCell(activity, resourcesProvider).apply {
            setTextAndCheck(
                LocaleController.getString(R.string.EnableAfterInstallation),
                enableAfterInstallation,
                false
            )
            setOnClickListener {
                if (installing) {
                    return@setOnClickListener
                }
                enableAfterInstallation = !isChecked
                isChecked = enableAfterInstallation
            }
        }
        linearLayout.addView(
            enableCell,
            LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat(), 0, 8f, 12f, 8f, 0f)
        )

        val permissionsTitle = TextView(activity).apply {
            setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText))
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            typeface = AndroidUtilities.bold()
            setPadding(
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(12f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(4f),
            )
            text = LocaleController.getString(R.string.PluginPermissions)
        }
        linearLayout.addView(
            permissionsTitle,
            LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat())
        )

        if (requestedPermissions.isEmpty()) {
            val none = TextView(activity).apply {
                setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText))
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(4f), AndroidUtilities.dp(16f), AndroidUtilities.dp(8f))
                text = LocaleController.getString(R.string.PluginNoPermissions)
            }
            linearLayout.addView(
                none,
                LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat())
            )
        } else {
            for (permission in requestedPermissions) {
                val permissionCell = TextCheckCell(activity, resourcesProvider).apply {
                    val title = permission + if (PluginPermissions.isDangerous(permission)) " ⚠" else ""
                    setTextAndCheck(title, permission in grantedPermissions, false)
                    setOnClickListener {
                        if (installing) return@setOnClickListener
                        val newValue = !isChecked
                        isChecked = newValue
                        if (newValue) grantedPermissions.add(permission) else grantedPermissions.remove(permission)
                    }
                }
                linearLayout.addView(
                    permissionCell,
                    LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat())
                )
            }
        }

        installButton = ButtonWithCounterView(activity, true, resourcesProvider).apply {
            setRound()
            setText(
                LocaleController.getString(if (blocked) R.string.PluginUnknownSourceBlocked else R.string.Install),
                false
            )
            isEnabled = !blocked
            setOnClickListener {
                if (installing) {
                    cancellationRequested = true
                    setText(LocaleController.getString(R.string.Cancel), true)
                    return@setOnClickListener
                }
                if (blocked) {
                    return@setOnClickListener
                }
                startInstall()
            }
        }
        linearLayout.addView(
            installButton,
            LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 48f, 0, 16f, 20f, 16f, 0f)
        )

        val cancelButton = ButtonWithCounterView(activity, false, resourcesProvider).apply {
            setRound()
            setText(LocaleController.getString(R.string.Cancel), false)
            setOnClickListener {
                if (installing) {
                    cancellationRequested = true
                } else {
                    dismiss()
                }
            }
        }
        linearLayout.addView(
            cancelButton,
            LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 48f, 0, 16f, 8f, 16f, 16f)
        )

        setCustomView(frameLayout)
    }

    private fun startInstall() {
        val engine = PluginsController.getPluginEngine(File(params.filePath)) ?: run {
            showError(LocaleController.formatString(R.string.PluginInstallError, File(params.filePath).name))
            return
        }

        installing = true
        cancellationRequested = false
        installButton.setLoading(true)

        PluginPermissions.setGranted(plugin.getId(), grantedPermissions)

        engine.loadPluginFromFile(
            params.filePath,
            plugin,
            { loadError ->
                AndroidUtilities.runOnUIThread {
                    installButton.setLoading(false)
                    installing = false
                    if (cancellationRequested) {
                        cancellationRequested = false
                        return@runOnUIThread
                    }
                    if (loadError != null) {
                        if (!loadError.contains("Installation cancelled")) {
                            showError(loadError)
                        }
                        return@runOnUIThread
                    }
                    if (enableAfterInstallation && !pluginsSafeMode) {
                        installing = true
                        installButton.setLoading(true)
                        PluginsController.getInstance().setPluginEnabled(plugin.getId(), true) { enableError ->
                            AndroidUtilities.runOnUIThread {
                                installButton.setLoading(false)
                                installing = false
                                if (enableError != null) {
                                    showError(enableError)
                                    return@runOnUIThread
                                }
                                dismiss()
                                showSuccess()
                            }
                        }
                        return@runOnUIThread
                    }
                    dismiss()
                    showSuccess()
                }
            },
            object : PipController.InstallerDelegate {
                override fun onProgress(text: String) {
                    AndroidUtilities.runOnUIThread {
                        if (cancellationRequested) {
                            return@runOnUIThread
                        }
                        installButton.setLoading(false)
                        installButton.setText(LocaleController.getString(R.string.Cancel), true)
                        installButton.setSubText(text, true)
                    }
                }

                override fun isCancelled(): Boolean = cancellationRequested
            }
        )
    }

    private fun readSome(input: java.io.InputStream, limit: Int): ByteArray {
        if (limit <= 0) return ByteArray(0)
        val buffer = ByteArray(limit)
        var total = 0
        while (total < limit) {
            val read = input.read(buffer, total, limit - total)
            if (read <= 0) break
            total += read
        }
        return buffer.copyOf(total)
    }

    private fun inferRequestedPermissions(file: File): List<String> {
        if (!file.isFile) return emptyList()
        val source = readScannableContent(file)
        val scanned = PluginCapabilityScan.scan(source).toMutableSet()
        // Also honor explicit permission declarations when a plugin ships them.
        val explicit = Regex("""(?m)^\s*(?:__permissions__\s*=\s*|permissions:\s*)\[?(.*?)?\]?\s*$""")
            .find(source)?.groupValues?.getOrNull(1).orEmpty()
        explicit.split(',', ' ', '\n')
            .map { it.trim().trim('"', '\'', '[', ']', '-', ' ') }
            .filter { it in PluginPermissions.requestable }
            .forEach { scanned.add(it) }
        return PluginPermissions.requestable.filter { it in scanned }
    }

    private fun readScannableContent(file: File): String {
        val chunks = ArrayList<String>()
        try {
            val header = file.inputStream().use { readSome(it, 4) }
            val isZip = header.size >= 4 && header[0] == 0x50.toByte() && header[1] == 0x4b.toByte() &&
                header[2] == 3.toByte() && header[3] == 4.toByte()
            if (isZip) {
                ZipFile(file).use { zip ->
                    val enumeration = zip.entries()
                    var scanned = 0L
                    while (enumeration.hasMoreElements() && scanned < 1024L * 1024L) {
                        val entry = enumeration.nextElement()
                        if (entry.isDirectory) continue
                        val lower = entry.name.lowercase()
                        if (!lower.endsWith(".py") && !lower.endsWith(".js") && !lower.endsWith(".mjs") &&
                            !lower.endsWith(".cjs") && !lower.endsWith(".yaml") && !lower.endsWith(".yml") &&
                            !lower.endsWith(".json") && !lower.endsWith(".metainfo")
                        ) {
                            continue
                        }
                        val remaining = 1024L * 1024L - scanned
                        val bytes = zip.getInputStream(entry).use { readSome(it, remaining.toInt()) }
                        scanned += bytes.size
                        chunks.add(String(bytes, Charsets.UTF_8))
                    }
                }
            } else {
                val bytes = file.inputStream().use { readSome(it, 512 * 1024) }
                chunks.add(String(bytes, Charsets.UTF_8))
            }
        } catch (t: Throwable) {
            runCatching { chunks.add(file.readText(Charsets.UTF_8).take(512 * 1024)) }
        }
        return chunks.joinToString("\n")
    }

    private fun showError(message: String) {
        installButton.setLoading(false)
        installButton.setText(LocaleController.getString(R.string.Install), true)
        if (TextUtils.isEmpty(message)) {
            return
        }
        PluginDialogs.showError(
            fragment,
            message,
            LocaleController.getString(R.string.PluginsImportFailed),
        )
    }

    private fun showSuccess() {
        BulletinFactory.of(fragment)
            .createSimpleBulletin(
                R.raw.contact_check,
                LocaleController.formatString(R.string.PluginInstalled, plugin.getName())
            )
            .show()
    }

    class PluginInstallParams(
        var filePath: String,
        source: MessageObject?,
    ) {
        @JvmOverloads
        constructor(filePath: String, @Suppress("UNUSED_PARAMETER") trusted: Boolean = false) :
                this(filePath, null as MessageObject?)

        val trusted: Boolean = source != null && isTrustedSource(source)

        var iconDrawable: Drawable? = null

        var requiredPlugins: List<RequiredPluginInfo>? = null
        var bundledPackages: List<String>? = null

        var blockedTitle: String? = null
        var blockedSubtitle: String? = null

        companion object {
            @JvmStatic
            @JvmOverloads
            fun of(messageObject: MessageObject, path: String? = null): PluginInstallParams =
                PluginInstallParams(path ?: ChatUtils.getInstance().getPathToMessage(messageObject) ?: "", messageObject)

            @JvmStatic
            fun untrusted(filePath: String): PluginInstallParams = PluginInstallParams(filePath)

            private fun isTrustedSource(@Suppress("UNUSED_PARAMETER") messageObject: MessageObject): Boolean {
                // No trusted plugin channels are configured for FOSSGRAM.
                return false
            }
        }
    }
}
