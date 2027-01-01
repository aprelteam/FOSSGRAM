/*

 This is the source code of FOSSGRAM for Android.

 Native plugin settings screen. It renders the engine-provided setting models
 (switch / selector / input / text / header / divider / custom view) using the
 standard Telegram cells.

*/

package by.aprelteam.fossgram.plugins.ui

import android.content.Context
import android.text.InputFilter
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import by.aprelteam.fossgram.plugins.Plugin
import by.aprelteam.fossgram.plugins.PluginsConstants
import by.aprelteam.fossgram.plugins.PluginsController
import by.aprelteam.fossgram.plugins.PythonPluginsEngine
import by.aprelteam.fossgram.plugins.models.CustomSetting
import by.aprelteam.fossgram.plugins.models.DividerSetting
import by.aprelteam.fossgram.plugins.models.EditTextSetting
import by.aprelteam.fossgram.plugins.models.HeaderSetting
import by.aprelteam.fossgram.plugins.models.InputSetting
import by.aprelteam.fossgram.plugins.models.SelectorSetting
import by.aprelteam.fossgram.plugins.models.SettingItem
import by.aprelteam.fossgram.plugins.models.SwitchSetting
import by.aprelteam.fossgram.plugins.models.TextSetting
import com.chaquo.python.PyObject
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.FileLog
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
import org.telegram.ui.Components.LayoutHelper

class PluginSettingsActivity : BaseFragment, NotificationCenter.NotificationCenterDelegate {

    private val plugin: Plugin
    private val pageTitle: String?
    private val providedSettings: List<SettingItem>?
    private val linkAlias: String?
    private var settingsLinkPrefix: String? = null

    private var contentLayout: LinearLayout? = null
    private var currentSettings: List<SettingItem>? = null

    constructor(plugin: Plugin) : this(plugin, null, null, null)

    constructor(plugin: Plugin, linkAlias: String) : this(plugin, null, null, linkAlias)

    constructor(
        plugin: Plugin,
        text: String?,
        settings: List<SettingItem>,
        createSubFragmentCallback: PyObject?,
        lastPart: String,
    ) : this(plugin, text, settings, null) {
        @Suppress("UNUSED_PARAMETER")
        val ignoredCallback = createSubFragmentCallback
        @Suppress("UNUSED_PARAMETER")
        val ignoredLastPart = lastPart
    }

    private constructor(
        plugin: Plugin,
        text: String?,
        settings: List<SettingItem>?,
        linkAlias: String?,
    ) {
        this.plugin = plugin
        this.pageTitle = text
        this.providedSettings = settings
        this.linkAlias = linkAlias
    }

    fun setSettingsLinkPrefix(prefix: String?): PluginSettingsActivity {
        settingsLinkPrefix = prefix
        return this
    }

    override fun onFragmentCreate(): Boolean {
        NotificationCenter.getGlobalInstance()
            .addObserver(this, NotificationCenter.pluginSettingsRegistered)
        NotificationCenter.getGlobalInstance()
            .addObserver(this, NotificationCenter.pluginSettingsUnregistered)
        if (providedSettings == null) {
            val cached = PluginsController.getInstance().settings[plugin.getId()]
            if (cached != null) {
                currentSettings = cached
            } else {
                PluginsController.getInstance().loadPluginSettings(plugin.getId())
            }
        } else {
            currentSettings = providedSettings
        }
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.pluginSettingsRegistered)
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.pluginSettingsUnregistered)
        super.onFragmentDestroy()
    }

    override fun didReceivedNotification(id: Int, account: Int, vararg args: Any?) {
        if (id == NotificationCenter.pluginSettingsRegistered || id == NotificationCenter.pluginSettingsUnregistered) {
            if (providedSettings != null) {
                return
            }
            val changedId = args.firstOrNull() as? String
            if (changedId != null && changedId != plugin.getId()) {
                return
            }
            currentSettings = PluginsController.getInstance().settings[plugin.getId()]
            rebuild()
        }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(pageTitle ?: plugin.getName())
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) {
                    finishFragment()
                }
            }
        })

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
        layout.removeAllViews()
        val activity = parentActivity ?: return
        val settings = currentSettings
        if (settings.isNullOrEmpty()) {
            addInfo(
                layout,
                activity,
                LocaleController.formatString(R.string.PluginHasNoSettings, plugin.getName() ?: "")
            )
            return
        }
        if (settingsLinkPrefix == null) {
            // nothing
        }
        for (setting in settings) {
            addSetting(layout, activity, setting)
        }
        addInfo(layout, activity, "")
    }

    private fun addSetting(layout: LinearLayout, context: Context, setting: SettingItem) {
        when (setting) {
            is HeaderSetting -> {
                val cell = HeaderCell(context, resourceProvider)
                cell.setText(setting.text ?: "")
                layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
            }
            is DividerSetting -> {
                val text = setting.text
                if (!text.isNullOrEmpty()) {
                    val cell = TextCell(context, resourceProvider)
                    cell.setText(text, false)
                    layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
                } else {
                    layout.addView(
                        ShadowSectionCell(context, 12, resourceProvider),
                        LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT)
                    )
                }
            }
            is SwitchSetting -> addSwitch(layout, context, setting)
            is SelectorSetting -> addSelector(layout, context, setting)
            is InputSetting -> addInput(layout, context, setting)
            is EditTextSetting -> addEditText(layout, context, setting)
            is TextSetting -> addText(layout, context, setting)
            is CustomSetting -> addCustom(layout, setting)
        }
    }

    private fun keepDefault(pluginId: String, key: String, defaultValue: Any) {
        if (pluginId != "ExteraMax" || !Regex("^fe\\d+_").containsMatchIn(key)) {
            return
        }
        val controller = PluginsController.getInstance()
        val stored = controller.getPluginSettingsPreferences(pluginId) ?: return
        val missing = (defaultValue is String || defaultValue is Boolean) && !stored.containsKey(key)
        if (missing) {
            controller.setPluginSettingAndTriggerOnChange(pluginId, key, defaultValue, null)
        }
    }

    private fun addSwitch(layout: LinearLayout, context: Context, setting: SwitchSetting) {
        val key = setting.key ?: return
        keepDefault(plugin.getId(), key, setting.defaultValue)
        val cell = TextCell(context, 23, false, true, resourceProvider)
        val checked = PluginsController.getInstance()
            .getPluginSettingBoolean(plugin.getId(), key, setting.defaultValue)
        cell.setTextAndCheck(setting.text ?: "", checked, false)
        cell.setOnClickListener {
            val newValue = !PluginsController.getInstance()
                .getPluginSettingBoolean(plugin.getId(), key, setting.defaultValue)
            PluginsController.getInstance()
                .setPluginSettingAndTriggerOnChange(plugin.getId(), key, newValue, setting.onChangeCallback)
            cell.setTextAndCheck(setting.text ?: "", newValue, false)
        }
        attachLongClick(cell, setting)
        layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
    }

    private fun addSelector(layout: LinearLayout, context: Context, setting: SelectorSetting) {
        val key = setting.key ?: return
        val cell = TextCell(context, resourceProvider)
        var selected = PluginsController.getInstance()
            .getPluginSettingInt(plugin.getId(), key, setting.defaultValue)
        val items = setting.items
        if (selected < 0 || selected >= items.size) {
            selected = setting.defaultValue.coerceIn(0, (items.size - 1).coerceAtLeast(0))
        }
        cell.setTextAndValue(setting.text ?: "", items.getOrElse(selected) { "" }, false)
        cell.setOnClickListener {
            val activity = parentActivity ?: return@setOnClickListener
            val builder = AlertDialog.Builder(activity, resourceProvider)
            builder.setTitle(setting.text ?: "")
            builder.setItems(items) { _, which ->
                selected = which
                cell.setTextAndValue(setting.text ?: "", items.getOrElse(which) { "" }, true)
                PluginsController.getInstance()
                    .setPluginSettingAndTriggerOnChange(plugin.getId(), key, which, setting.onChangeCallback)
            }
            showDialog(builder.create())
        }
        attachLongClick(cell, setting)
        layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
    }

    private fun addInput(layout: LinearLayout, context: Context, setting: InputSetting) {
        val key = setting.key ?: return
        val defaultValue = setting.defaultValue ?: ""
        keepDefault(plugin.getId(), key, defaultValue)
        val cell = TextCell(context, resourceProvider)
        var current = PluginsController.getInstance()
            .getPluginSettingString(plugin.getId(), key, defaultValue) ?: ""
        cell.setTextAndValue(setting.text ?: "", current, false)
        cell.setOnClickListener {
            val activity = parentActivity ?: return@setOnClickListener
            showTextInput(activity, setting.text ?: "", current) { value ->
                current = value
                cell.setTextAndValue(setting.text ?: "", value, true)
                PluginsController.getInstance()
                    .setPluginSettingAndTriggerOnChange(plugin.getId(), key, value, setting.onChangeCallback)
            }
        }
        attachLongClick(cell, setting)
        layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
    }

    private fun addEditText(layout: LinearLayout, context: Context, setting: EditTextSetting) {
        val key = setting.key ?: return
        val cell = TextCell(context, resourceProvider)
        val current = PluginsController.getInstance()
            .getPluginSettingString(plugin.getId(), key, setting.defaultValue)
        cell.setTextAndValue(setting.hint ?: "", current ?: "", false)
        cell.setOnClickListener {
            val activity = parentActivity ?: return@setOnClickListener
            showTextInput(
                activity,
                setting.hint ?: "",
                current ?: "",
                setting.multiline,
                setting.maxLength,
                setting.mask
            ) { value ->
                cell.setTextAndValue(setting.hint ?: "", value, true)
                PluginsController.getInstance()
                    .setPluginSettingAndTriggerOnChange(plugin.getId(), key, value, setting.onChangeCallback)
            }
        }
        attachLongClick(cell, setting)
        layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
    }

    private fun addText(layout: LinearLayout, context: Context, setting: TextSetting) {
        val cell = TextCell(context, resourceProvider)
        if (setting.subtext.isNullOrEmpty()) {
            cell.setText(setting.text ?: "", false)
        } else {
            cell.setTextAndValue(setting.text ?: "", setting.subtext ?: "", false)
        }
        cell.setOnClickListener {
            val subFragmentCallback = setting.createSubFragmentCallback
            if (subFragmentCallback != null) {
                openSubSettings(setting.text, subFragmentCallback)
                return@setOnClickListener
            }
            try {
                val cb = setting.onClickCallback
                if (cb != null) {
                    try {
                        cb.call(cell)
                    } catch (_: Throwable) {
                        cb.call()
                    }
                }
            } catch (e: Exception) {
                FileLog.e(e)
            }
        }
        attachLongClick(cell, setting)
        layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
    }

    private fun addCustom(layout: LinearLayout, setting: CustomSetting) {
        val view = setting.item?.view
        if (view != null) {
            layout.addView(view, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
            view.setOnClickListener {
                try {
                    val cb = setting.onClickCallback
                    if (cb != null) {
                        try {
                            cb.call(view)
                        } catch (_: Throwable) {
                            cb.call()
                        }
                    }
                } catch (e: Exception) {
                    FileLog.e(e)
                }
            }
            attachLongClick(view, setting)
        }
    }

    private fun attachLongClick(view: View, setting: SettingItem) {
        val callback = setting.onLongClickCallback ?: return
        view.setOnLongClickListener {
            try {
                try {
                    callback.call(it)
                } catch (_: Throwable) {
                    callback.call()
                }
            } catch (e: Exception) {
                FileLog.e(e)
            }
            true
        }
    }

    private fun openSubSettings(text: String?, callback: PyObject) {
        try {
            val pyList = callback.call()
            val engine = PluginsController.getEngines()[PluginsConstants.PYTHON] as? PythonPluginsEngine
                ?: return
            val subSettings = engine.parsePySettingDefinitions(pyList.asList())
            presentFragment(PluginSettingsActivity(plugin, text, subSettings, callback, ""))
        } catch (e: Exception) {
            FileLog.e(e)
        }
    }

    private fun showTextInput(
        activity: android.app.Activity,
        title: String,
        value: String,
        multiline: Boolean = false,
        maxLength: Int = 0,
        mask: String? = null,
        onDone: (String) -> Unit,
    ) {
        val editText = EditText(activity).apply {
            setText(value)
            setSelection(text.length)
            setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourceProvider))
            setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText, resourceProvider))
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f)
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(8f), AndroidUtilities.dp(20f), AndroidUtilities.dp(8f))
            if (multiline) {
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                maxLines = 8
                gravity = Gravity.TOP or Gravity.START
            } else {
                inputType = InputType.TYPE_CLASS_TEXT
            }
            if (maxLength > 0) {
                filters = arrayOf(InputFilter.LengthFilter(maxLength))
            }
            if (!mask.isNullOrEmpty()) {
                // Mask semantics are plugin-defined; a simple length guard is applied.
                filters = filters + InputFilter.LengthFilter(mask.length)
            }
        }
        val builder = AlertDialog.Builder(activity, resourceProvider)
            .setTitle(title)
            .setView(editText)
            .setPositiveButton(LocaleController.getString(R.string.Done)) { _, _ ->
                onDone(editText.text?.toString() ?: "")
            }
            .setNegativeButton(LocaleController.getString(R.string.Cancel), null)
        showDialog(builder.create())
    }

    private fun addInfo(layout: LinearLayout, context: Context, text: String) {
        if (text.isBlank()) {
            layout.addView(
                View(context),
                LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 12)
            )
            return
        }
        val info = TextView(context).apply {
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
