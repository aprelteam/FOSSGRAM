/*
 * FOSSGRAM JavaScript plugin settings.
 *
 * Inugram plugins describe their settings page declaratively. The runtime
 * serializes those descriptors to JSON and this fragment renders them with the
 * standard Telegram cells, sending interactions back into QuickJS by element
 * id. Nothing in this screen depends on the Python SDK.
 */

package by.aprelteam.fossgram.plugins.ui

import android.content.Context
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import by.aprelteam.fossgram.plugins.Plugin
import by.aprelteam.fossgram.plugins.PluginsController
import by.aprelteam.fossgram.plugins.js.JavaScriptPluginsEngine
import org.json.JSONArray
import org.json.JSONObject
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.FileLog
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import org.telegram.messenger.Utilities
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Cells.HeaderCell
import org.telegram.ui.Cells.ShadowSectionCell
import org.telegram.ui.Cells.TextCell
import org.telegram.ui.Components.LayoutHelper

class JsPluginSettingsActivity(private val plugin: Plugin) : BaseFragment() {
    private var contentLayout: LinearLayout? = null
    private val observer: () -> Unit = { refresh() }

    private val engine: JavaScriptPluginsEngine?
        get() = PluginsController.getInstance().getPluginEngine(plugin.getId()) as? JavaScriptPluginsEngine

    override fun onFragmentCreate(): Boolean {
        engine?.addSettingsObserver(plugin.getId(), observer)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        engine?.removeSettingsObserver(plugin.getId(), observer)
        super.onFragmentDestroy()
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(plugin.getName())
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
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
        refresh()
        return scrollView
    }

    private fun refresh() {
        val currentEngine = engine ?: return
        Utilities.globalQueue.postRunnable {
            val json = currentEngine.settingsSnapshot(plugin.getId())
            AndroidUtilities.runOnUIThread {
                if (!isFinished) render(json)
            }
        }
    }

    private fun render(json: String) {
        val layout = contentLayout ?: return
        val context = parentActivity ?: return
        layout.removeAllViews()

        val page = try {
            JSONObject(json)
        } catch (t: Throwable) {
            FileLog.e("Invalid JavaScript settings page for ${plugin.getId()}", t)
            JSONObject()
        }

        val items = page.optJSONArray("items") ?: JSONArray()
        if (items.length() == 0) {
            addInfo(layout, context, LocaleController.getString(R.string.PluginHasNoSettings))
            return
        }

        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            try {
                addItem(layout, context, item)
            } catch (t: Throwable) {
                FileLog.e("Cannot render JavaScript setting ${item.optString("t")}", t)
            }
        }

        val bottomText = page.optString("bottomText")
        if (bottomText.isNotEmpty()) {
            val cell = TextCell(context, resourceProvider)
            cell.setText(bottomText, true)
            cell.setOnClickListener {
                dispatch(engine, "", "click", null)
            }
            layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        }

        addInfo(layout, context, "")
    }

    private fun addItem(layout: LinearLayout, context: Context, item: JSONObject) {
        when (item.optString("t")) {
            "header" -> {
                val cell = HeaderCell(context, resourceProvider)
                cell.setText(item.optString("text"))
                layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
            }

            "separator" -> {
                val text = item.optString("text")
                if (text.isNotEmpty()) {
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

            "check" -> addCheck(layout, context, item)
            "button" -> addButton(layout, context, item)
            "select" -> addSelect(layout, context, item)
            "slider" -> addSlider(layout, context, item)
        }
    }

    private fun addCheck(layout: LinearLayout, context: Context, item: JSONObject) {
        val cell = TextCell(context, resourceProvider)
        var checked = item.optBoolean("checked", false)
        val text = item.optString("text")
        cell.setTextAndCheck(text, checked, false)
        cell.setOnClickListener {
            checked = !checked
            cell.setTextAndCheck(text, checked, false)
            dispatch(engine, item.optString("id"), "change", checked)
        }
        layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
    }

    private fun addButton(layout: LinearLayout, context: Context, item: JSONObject) {
        val cell = TextCell(context, resourceProvider)
        val text = item.optString("text")
        val subtitle = item.optString("subtitle")
        val value = item.optString("value")
        if (subtitle.isNotEmpty()) {
            cell.setTextAndValue(text, subtitle, false)
        } else if (value.isNotEmpty()) {
            cell.setTextAndValue(text, value, false)
        } else {
            cell.setText(text, true)
        }
        cell.setOnClickListener {
            dispatch(engine, item.optString("id"), "click", null)
        }
        layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
    }

    private fun addSelect(layout: LinearLayout, context: Context, item: JSONObject) {
        val cell = TextCell(context, resourceProvider)
        val text = item.optString("text")
        val labels = ArrayList<String>()
        val items = item.optJSONArray("items") ?: JSONArray()
        for (i in 0 until items.length()) {
            val entry = items.optJSONObject(i)
            labels.add(entry?.optString("text") ?: items.optString(i))
        }
        var selected = item.optInt("selected", 0).coerceIn(0, (labels.size - 1).coerceAtLeast(0))
        cell.setTextAndValue(text, labels.getOrElse(selected) { "" }, false)
        cell.setOnClickListener {
            val activity = parentActivity ?: return@setOnClickListener
            val builder = AlertDialog.Builder(activity, resourceProvider)
            builder.setTitle(text)
            builder.setItems(labels.toTypedArray()) { _, which ->
                selected = which
                cell.setTextAndValue(text, labels.getOrElse(which) { "" }, true)
                dispatch(engine, item.optString("id"), "change", which)
            }
            showDialog(builder.create())
        }
        layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
    }

    private fun addSlider(layout: LinearLayout, context: Context, item: JSONObject) {
        val cell = TextCell(context, resourceProvider)
        val text = item.optString("text")
        val min = item.optDouble("min", 0.0)
        val max = item.optDouble("max", 100.0)
        val step = item.optDouble("step", 1.0).coerceAtLeast(0.0001)
        val current = item.optDouble("value", min)
        cell.setTextAndValue(text, formatNumber(current), false)
        cell.setOnClickListener {
            val activity = parentActivity ?: return@setOnClickListener
            val steps = ((max - min) / step).toInt().coerceAtLeast(1)
            val seekBar = SeekBar(activity)
            seekBar.max = steps
            seekBar.progress = (((current - min) / step).toInt()).coerceIn(0, steps)
            val container = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(8f), AndroidUtilities.dp(20f), 0)
                addView(seekBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
            }
            val valueView = TextView(activity).apply {
                setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourceProvider))
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f)
                gravity = Gravity.CENTER
                this.text = formatNumber(current)
            }
            container.addView(valueView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
            seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    valueView.text = formatNumber(min + progress * step)
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
            AlertDialog.Builder(activity, resourceProvider)
                .setTitle(text)
                .setView(container)
                .setPositiveButton(LocaleController.getString(R.string.Done)) { _, _ ->
                    val value = min + seekBar.progress * step
                    cell.setTextAndValue(text, formatNumber(value), true)
                    dispatch(engine, item.optString("id"), "change", value)
                }
                .setNegativeButton(LocaleController.getString(R.string.Cancel), null)
                .show()
        }
        layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
    }

    private fun formatNumber(value: Double): String {
        return if (value == value.toLong().toDouble()) value.toLong().toString() else String.format("%.2f", value)
    }

    private fun dispatch(engine: JavaScriptPluginsEngine?, id: String, event: String, value: Any?) {
        if (engine == null) return
        Utilities.globalQueue.postRunnable {
            val handled = if (id.isEmpty() && event == "click") {
                engine.dispatchSettingsBottom(plugin.getId())
            } else {
                engine.dispatchSettingsEvent(plugin.getId(), id, event, encode(value))
            }
            if (handled) {
                AndroidUtilities.runOnUIThread { if (!isFinished) refresh() }
            }
        }
    }

    private fun encode(value: Any?): String = when (value) {
        null -> "null"
        is String -> JSONObject.quote(value)
        is Number, is Boolean -> value.toString()
        else -> JSONObject.quote(value.toString())
    }

    private fun addInfo(layout: LinearLayout, context: Context, text: String) {
        if (text.isBlank()) {
            layout.addView(View(context), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 12))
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

    @Suppress("unused")
    private fun prompt(activity: android.app.Activity, title: String, value: String, done: (String) -> Unit) {
        val editText = EditText(activity).apply {
            setText(value)
            inputType = InputType.TYPE_CLASS_TEXT
        }
        AlertDialog.Builder(activity, resourceProvider)
            .setTitle(title)
            .setView(editText)
            .setPositiveButton(LocaleController.getString(R.string.Done)) { _, _ ->
                done(editText.text?.toString() ?: "")
            }
            .setNegativeButton(LocaleController.getString(R.string.Cancel), null)
            .show()
    }
}
