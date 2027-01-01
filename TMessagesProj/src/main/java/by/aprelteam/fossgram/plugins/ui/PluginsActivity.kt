/*

 This is the source code of FOSSGRAM for Android.

 Native plugin manager screen. Lists installed plugins, exposes real engine
 switches, installs plugins from a file and shows the permissions and audit
 trail of every plugin.

*/

package by.aprelteam.fossgram.plugins.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.FileProvider
import by.aprelteam.fossgram.plugins.Plugin
import by.aprelteam.fossgram.plugins.PluginAudit
import by.aprelteam.fossgram.plugins.PluginFormat
import by.aprelteam.fossgram.plugins.PluginPermissions
import by.aprelteam.fossgram.plugins.PluginTrustLevel
import by.aprelteam.fossgram.plugins.PluginsBackup
import by.aprelteam.fossgram.plugins.PluginsBuildConfig
import by.aprelteam.fossgram.plugins.PluginsController
import by.aprelteam.fossgram.plugins.PythonPluginsEngine
import by.aprelteam.fossgram.plugins.catalog.PluginRepositoryLinks
import by.aprelteam.fossgram.plugins.pluginsDevMode
import by.aprelteam.fossgram.plugins.pluginsEngine
import by.aprelteam.fossgram.plugins.pluginsPySdkAutoUpdate
import by.aprelteam.fossgram.plugins.pluginsSafeMode
import by.aprelteam.fossgram.plugins.pluginsUnknownSources
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.LocaleController
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Cells.HeaderCell
import org.telegram.ui.Cells.ShadowSectionCell
import org.telegram.ui.Cells.TextCell
import org.telegram.ui.Cells.TextCheckCell
import org.telegram.ui.Cells.TextInfoPrivacyCell
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.LayoutHelper

class PluginsActivity : BaseFragment(), NotificationCenter.NotificationCenterDelegate {

    companion object {
        private const val REQUEST_RESTORE_BACKUP = 731
        private const val REQUEST_INSTALL_PLUGIN = 732
        private const val MENU_IMPORT = 1
    }

    private var contentLayout: LinearLayout? = null

    override fun onFragmentCreate(): Boolean {
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.pluginsUpdated)
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.pluginsPySdkInfoChanged)
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.pluginIsNotResponding)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.pluginsUpdated)
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.pluginsPySdkInfoChanged)
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.pluginIsNotResponding)
        super.onFragmentDestroy()
    }

    override fun didReceivedNotification(id: Int, account: Int, vararg args: Any?) {
        rebuild()
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(LocaleController.getString(R.string.Plugins))
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                when (id) {
                    -1 -> finishFragment()
                    MENU_IMPORT -> pickPluginFile()
                }
            }
        })
        actionBar.createMenu().addItem(MENU_IMPORT, R.drawable.menu_add_stories)

        val scrollView = ScrollView(context)
        scrollView.setFillViewport(true)
        val linearLayout = LinearLayout(context)
        linearLayout.orientation = LinearLayout.VERTICAL
        scrollView.addView(
            linearLayout,
            LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT.toFloat()
            )
        )
        contentLayout = linearLayout
        fragmentView = scrollView
        rebuild()
        return scrollView
    }

    private fun rebuild() {
        val layout = contentLayout ?: return
        val activity = parentActivity ?: return
        layout.removeAllViews()

        if (!PluginsBuildConfig.enabled) {
            addInfo(layout, LocaleController.getString(R.string.PluginEngineNotCompiledIn))
            return
        }

        if (pluginsSafeMode) {
            addSafeModeBanner(layout)
        }

        addHeader(layout, LocaleController.getString(R.string.PluginsSettings))

        addSwitchRow(
            layout,
            LocaleController.getString(R.string.PluginsEnable),
            pluginsEngine
        ) { value ->
            pluginsEngine = value
            if (value) {
                PluginsController.getInstance().restart(pluginsSafeMode)
            } else {
                PluginsController.getInstance().shutdown(null)
            }
        }

        addSwitchRow(
            layout,
            LocaleController.getString(R.string.PluginsUnknownSources),
            pluginsUnknownSources
        ) { value -> pluginsUnknownSources = value }

        addSwitchRow(
            layout,
            LocaleController.getString(R.string.PluginsSafeMode),
            pluginsSafeMode
        ) { value ->
            pluginsSafeMode = value
            PluginsController.getInstance().restart(value)
        }

        addSwitchRow(
            layout,
            LocaleController.getString(R.string.PluginsPySdkAutoUpdate),
            pluginsPySdkAutoUpdate
        ) { value -> pluginsPySdkAutoUpdate = value }

        addSwitchRow(
            layout,
            LocaleController.getString(R.string.PluginsDevMode),
            pluginsDevMode
        ) { value -> pluginsDevMode = value }

        val sdkError = PythonPluginsEngine.getLastSdkError()
        if (!sdkError.isNullOrBlank()) {
            val errorCell = TextCell(activity, resourceProvider)
            val firstLine = sdkError.lineSequence().firstOrNull()?.take(120).orEmpty()
            errorCell.setTextAndValue(
                LocaleController.getString(R.string.PluginsPySdkErrorDetails),
                firstLine,
                false,
            )
            errorCell.setOnClickListener {
                PluginDialogs.showError(
                    this,
                    sdkError,
                    LocaleController.getString(R.string.PluginsPySdkErrorDetails),
                )
            }
            layout.addView(errorCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        }

        val importCell = TextCell(activity, resourceProvider)
        importCell.setTextAndValue(
            LocaleController.getString(R.string.PluginsImport),
            PluginFormat.supportedFormatsText,
            false,
        )
        importCell.setOnClickListener { pickPluginFile() }
        layout.addView(importCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        addInfo(layout, LocaleController.getString(R.string.PluginsSupportedFormats) + " " + PluginFormat.supportedFormatsText)

        addShadow(layout)

        val channelCell = TextCell(activity, resourceProvider)
        channelCell.setTextAndValue(
            LocaleController.getString(R.string.PluginsChannel),
            "@aprelplugins",
            false,
        )
        channelCell.setOnClickListener { PluginRepositoryLinks.open(this, "aprelplugins") }
        layout.addView(channelCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val backupCell = TextCell(activity, resourceProvider)
        backupCell.setText(LocaleController.getString(R.string.PluginsBackup), false)
        backupCell.setOnClickListener { shareBackup() }
        layout.addView(backupCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val restoreCell = TextCell(activity, resourceProvider)
        restoreCell.setText(LocaleController.getString(R.string.PluginsRestore), false)
        restoreCell.setOnClickListener { chooseRestoreBackup() }
        layout.addView(restoreCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        addShadow(layout)

        val plugins = PluginsController.getInstance().plugins.values
            .sortedWith(compareByDescending<Plugin> { PluginsController.isPluginPinned(it.getId()) }
                .thenBy { it.getName().lowercase() })

        addHeader(layout, LocaleController.getString(R.string.PluginsInstalled))

        if (plugins.isEmpty()) {
            addInfo(layout, LocaleController.getString(R.string.PluginsEmpty))
            return
        }

        for (plugin in plugins) {
            addPluginRow(layout, activity, plugin)
        }

        addInfo(layout, "")
    }

    private fun addSafeModeBanner(layout: LinearLayout) {
        val activity = parentActivity ?: return
        val cell = TextCell(activity, resourceProvider)
        cell.setTextAndValue(
            LocaleController.getString(R.string.PluginsSafeMode),
            LocaleController.getString(R.string.PluginsSafeModeDisable),
            false
        )
        cell.setOnClickListener {
            pluginsSafeMode = false
            PluginsController.getInstance().restart(false)
        }
        layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        addInfo(layout, LocaleController.getString(R.string.PluginsSafeModeInfo))
        addShadow(layout)
    }

    private fun addHeader(layout: LinearLayout, title: String) {
        val activity = parentActivity ?: return
        val header = HeaderCell(activity, resourceProvider)
        header.setText(title)
        layout.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
    }

    private fun addShadow(layout: LinearLayout) {
        val activity = parentActivity ?: return
        layout.addView(
            ShadowSectionCell(activity, 12, resourceProvider),
            LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT)
        )
    }

    private fun addSwitchRow(
        layout: LinearLayout,
        title: String,
        checked: Boolean,
        onChanged: (Boolean) -> Unit,
    ) {
        val activity = parentActivity ?: return
        val cell = TextCheckCell(activity, resourceProvider)
        cell.setTextAndCheck(title, checked, false)
        cell.setOnClickListener {
            val newValue = !cell.isChecked
            cell.isChecked = newValue
            onChanged(newValue)
        }
        layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
    }

    private fun addPluginRow(layout: LinearLayout, activity: Activity, plugin: Plugin) {
        val cell = TextCheckCell(activity, resourceProvider)
        val title = buildString {
            append(plugin.getName())
            val version = plugin.getVersion()
            if (!version.isNullOrEmpty()) {
                append(" ")
                append(version)
            }
            val engineId = plugin.getEngine()
            if (!engineId.isNullOrBlank()) {
                append(" [")
                append(engineId)
                append("]")
            }
            if (PluginsController.isPluginPinned(plugin.getId())) {
                append(" \uD83D\uDCCC")
            }
        }
        val subtitle = when {
            plugin.hasError() -> plugin.getError()?.message ?: plugin.getError()?.javaClass?.simpleName.orEmpty()
            plugin.isNotResponding() -> LocaleController.formatString(R.string.PluginIsNotRespondingAlert, plugin.getName())
            !plugin.getAuthor().isNullOrBlank() -> LocaleController.formatString(R.string.PluginAuthorInfo, plugin.getAuthor())
            else -> plugin.getDescription().orEmpty()
        }
        cell.setTextAndValueAndCheck(title, subtitle, plugin.isEnabled(), false, false)
        cell.setOnClickListener { togglePlugin(plugin) }
        cell.setOnLongClickListener {
            showPluginMenu(plugin)
            true
        }
        layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
    }

    private fun openPlugin(plugin: Plugin) {
        val engine = PluginsController.getInstance().getPluginEngine(plugin.getId())
        if (engine != null && PluginsController.getInstance().hasPluginSettings(plugin.getId())) {
            engine.openPluginSettings(plugin, this)
        } else {
            togglePlugin(plugin)
        }
    }

    private fun togglePlugin(plugin: Plugin) {
        val newValue = !plugin.isEnabled()
        PluginsController.getInstance().setPluginEnabled(plugin.getId(), newValue) { error ->
            AndroidUtilities.runOnUIThread {
                if (error != null) {
                    PluginDialogs.showError(this, error, plugin.getName())
                }
                rebuild()
            }
        }
    }

    private fun pickPluginFile() {
        val activity = parentActivity ?: return
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                putExtra(
                    Intent.EXTRA_MIME_TYPES,
                    arrayOf(
                        "application/octet-stream",
                        "application/zip",
                        "application/x-zip-compressed",
                        "application/java-archive",
                        "text/plain",
                        "text/x-python",
                        "application/javascript",
                    )
                )
            }
            activity.startActivityForResult(intent, REQUEST_INSTALL_PLUGIN)
        } catch (t: Throwable) {
            BulletinFactory.of(this)
                .createSimpleBulletin(R.raw.error, LocaleController.getString(R.string.ErrorOccurred))
                .show()
        }
    }

    private fun shareBackup() {
        val activity = parentActivity ?: return
        try {
            val backup = PluginsBackup.export() ?: throw IllegalStateException("Backup export failed")
            val uri = FileProvider.getUriForFile(
                activity,
                ApplicationLoader.getApplicationId() + ".provider",
                backup,
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, uri)
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
            activity.startActivity(Intent.createChooser(shareIntent, LocaleController.getString(R.string.PluginsBackup)))
        } catch (t: Throwable) {
            BulletinFactory.of(this)
                .createSimpleBulletin(R.raw.error, LocaleController.getString(R.string.ErrorOccurred))
                .show()
        }
    }

    private fun chooseRestoreBackup() {
        val activity = parentActivity ?: return
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                putExtra(Intent.EXTRA_TITLE, "plugins${PluginsBackup.EXTENSION}")
            }
            activity.startActivityForResult(intent, REQUEST_RESTORE_BACKUP)
        } catch (t: Throwable) {
            BulletinFactory.of(this)
                .createSimpleBulletin(R.raw.error, LocaleController.getString(R.string.ErrorOccurred))
                .show()
        }
    }

    override fun onActivityResultFragment(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResultFragment(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK) return
        val activity = parentActivity ?: return
        val uri = data?.data ?: return
        when (requestCode) {
            REQUEST_RESTORE_BACKUP, REQUEST_INSTALL_PLUGIN -> {
                val intent = Intent(Intent.ACTION_VIEW, uri)
                PluginIntentHandler.handleIntent(activity, intent)
            }
        }
    }

    private fun showPluginMenu(plugin: Plugin) {
        val activity = parentActivity ?: return
        val items = arrayListOf<CharSequence>()
        val actions = arrayListOf<() -> Unit>()

        items.add(LocaleController.getString(if (plugin.isEnabled()) R.string.Disable else R.string.Enable))
        actions.add { togglePlugin(plugin) }

        if (PluginsController.getInstance().hasPluginSettings(plugin.getId())) {
            items.add(LocaleController.getString(R.string.Settings))
            actions.add {
                PluginsController.getInstance().getPluginEngine(plugin.getId())
                    ?.openPluginSettings(plugin, this)
            }
        }

        items.add(LocaleController.getString(R.string.PluginPermissions))
        actions.add { showPermissions(plugin) }

        val engine = PluginsController.getInstance().getPluginEngine(plugin.getId())
        if (engine != null) {
            items.add(LocaleController.getString(R.string.PluginShareAction))
            actions.add { engine.sharePlugin(plugin.getId()) }
        }

        items.add(
            LocaleController.getString(
                if (PluginsController.isPluginPinned(plugin.getId())) R.string.PluginUnpin else R.string.PluginPin
            )
        )
        actions.add {
            PluginsController.setPluginPinned(plugin.getId(), !PluginsController.isPluginPinned(plugin.getId()))
            rebuild()
        }

        items.add(LocaleController.getString(R.string.Delete))
        actions.add { confirmDelete(plugin) }

        val builder = AlertDialog.Builder(activity, resourceProvider)
        builder.setTitle(plugin.getName())
        builder.setItems(items.toTypedArray()) { _, which ->
            actions.getOrNull(which)?.invoke()
        }
        showDialog(builder.create())
    }

    private fun showPermissions(plugin: Plugin) {
        val activity = parentActivity ?: return
        val id = plugin.getId()
        val granted = PluginPermissions.getEffective(id)
        val trust = when (PluginTrustLevel.getLevel(id)) {
            PluginTrustLevel.TRUSTED -> LocaleController.getString(R.string.PluginTrustTrusted)
            PluginTrustLevel.ISOLATED -> LocaleController.getString(R.string.PluginTrustIsolated)
            else -> LocaleController.getString(R.string.PluginTrustUnknown)
        }
        val message = buildString {
            append(LocaleController.formatString(R.string.PluginTrustLevel, trust))
            append("\n\n")
            append(LocaleController.getString(R.string.PluginPermissions))
            append(": ")
            append(if (granted.isEmpty()) LocaleController.getString(R.string.PluginNoPermissions) else granted.joinToString(", "))
            val audit = PluginAudit.entries(id)
            if (audit.isNotEmpty()) {
                append("\n\n")
                append(LocaleController.getString(R.string.PluginAuditLog))
                append(":\n")
                audit.takeLast(8).forEach { entry ->
                    append(if (entry.allowed) "✓ " else "✕ ")
                    append(entry.event)
                    if (entry.detail.isNotEmpty()) {
                        append(" · ")
                        append(entry.detail)
                    }
                    if (entry.count > 1) {
                        append(" ×")
                        append(entry.count)
                    }
                    append("\n")
                }
            }
        }
        val builder = AlertDialog.Builder(activity, resourceProvider)
            .setTitle(plugin.getName())
            .setMessage(message)
            .setPositiveButton(LocaleController.getString(R.string.Done), null)
        showDialog(builder.create())
    }

    private fun confirmDelete(plugin: Plugin) {
        val activity = parentActivity ?: return
        val builder = AlertDialog.Builder(activity, resourceProvider)
            .setTitle(LocaleController.getString(R.string.Delete))
            .setMessage(
                LocaleController.formatString(
                    R.string.PluginDeleteConfirm,
                    plugin.getName()
                )
            )
            .setPositiveButton(LocaleController.getString(R.string.Delete)) { _, _ ->
                PluginsController.getInstance().deletePlugin(plugin.getId()) { error ->
                    AndroidUtilities.runOnUIThread {
                        if (error != null) {
                            PluginDialogs.showError(this, error, plugin.getName())
                        }
                        rebuild()
                    }
                }
            }
            .setNegativeButton(LocaleController.getString(R.string.Cancel), null)
        showDialog(builder.create())
    }

    private fun addInfo(layout: LinearLayout, text: String) {
        val activity = parentActivity ?: return
        val info = TextView(activity).apply {
            setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, resourceProvider))
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
            gravity = Gravity.CENTER
            setPadding(
                AndroidUtilities.dp(21f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(21f),
                AndroidUtilities.dp(16f)
            )
            this.text = text
        }
        layout.addView(info, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
    }
}
