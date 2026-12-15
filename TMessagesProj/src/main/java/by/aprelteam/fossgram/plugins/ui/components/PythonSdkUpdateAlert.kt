/*

 This is the source code of FOSSGRAM for Android.

 Native prompt shown when a newer Python plugins SDK is published. It lets the
 user install the update immediately and optionally enable automatic updates.

*/

package by.aprelteam.fossgram.plugins.ui.components

import android.app.Activity
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import by.aprelteam.fossgram.plugins.PythonPluginsEngine
import by.aprelteam.fossgram.plugins.PythonPluginsEngine.Updater.Companion.PythonSdkUpdateInfo
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.FileLog
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.BottomSheet
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Cells.TextCell
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Stories.recorder.ButtonWithCounterView
import java.io.IOException

class PythonSdkUpdateAlert(
    fragment: BaseFragment,
    private val update: PythonSdkUpdateInfo,
) : BottomSheet(fragment.parentActivity, false, fragment.resourceProvider) {

    private var enableAutoUpdate = false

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
            text = LocaleController.getString(R.string.PluginsPySdkUpdate)
        }
        linearLayout.addView(
            title,
            LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT.toFloat(),
                0,
                40f,
                20f,
                40f,
                0f
            )
        )

        val version = TextView(activity).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            typeface = Typeface.DEFAULT
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
            setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText))
            text = LocaleController.formatString(R.string.PluginsPySdkUpdateInfo, update.version ?: "")
        }
        linearLayout.addView(
            version,
            LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT.toFloat(),
                0,
                21f,
                8f,
                21f,
                0f
            )
        )

        val autoUpdateCell = TextCell(activity, resourcesProvider).apply {
            setTextAndCheck(
                LocaleController.getString(R.string.EnableAutoUpdate),
                enableAutoUpdate,
                false
            )
            setOnClickListener {
                enableAutoUpdate = !enableAutoUpdate
                setTextAndCheck(
                    LocaleController.getString(R.string.EnableAutoUpdate),
                    enableAutoUpdate,
                    false
                )
            }
        }
        linearLayout.addView(
            autoUpdateCell,
            LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat(), 0, 8f, 8f, 8f, 0f)
        )

        val updateButton = ButtonWithCounterView(activity, true, resourcesProvider).apply {
            setRound()
            setText(LocaleController.getString(R.string.AppUpdateNow), false)
            setOnClickListener {
                if (enableAutoUpdate) {
                    PythonPluginsEngine.Updater.enableAutoUpdate()
                }
                try {
                    PythonPluginsEngine.Updater.savePythonSdkArchive(update, true)
                } catch (e: IOException) {
                    FileLog.e(
                        "Failed to load python-plugins-sdk file (${update.channel}, message id = ${update.message?.id})",
                        e
                    )
                }
                dismiss()
            }
        }
        linearLayout.addView(
            updateButton,
            LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 48f, 0, 16f, 20f, 16f, 0f)
        )

        val cancelButton = ButtonWithCounterView(activity, false, resourcesProvider).apply {
            setRound()
            setText(LocaleController.getString(R.string.Cancel), false)
            setOnClickListener { dismiss() }
        }
        linearLayout.addView(
            cancelButton,
            LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 48f, 0, 16f, 8f, 16f, 16f)
        )

        setCustomView(frameLayout)
    }
}
