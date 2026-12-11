/*

 This is the source code of FOSSGRAM for Android.

 Native safe-mode sheet shown when the plugin engine previously crashed.

*/

package by.aprelteam.fossgram.plugins.ui.components

import android.app.Activity
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import by.aprelteam.fossgram.plugins.PluginsController
import by.aprelteam.fossgram.plugins.pluginsSafeMode
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.BottomSheet
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Stories.recorder.ButtonWithCounterView

class SafeModeBottomSheet(fragment: BaseFragment) :
    BottomSheet(fragment.parentActivity, false, fragment.resourceProvider) {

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
            text = LocaleController.getString(R.string.PluginsSafeMode)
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

        val description = TextView(activity).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            typeface = Typeface.DEFAULT
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
            setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText))
            text = LocaleController.getString(R.string.PluginsSafeModeInfo)
        }
        linearLayout.addView(
            description,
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

        val button = ButtonWithCounterView(activity, true, resourcesProvider).apply {
            setRound()
            setText(LocaleController.getString(R.string.Disable), false)
            setOnClickListener {
                dismiss()
                pluginsSafeMode = false
                PluginsController.getInstance().restart(false)
            }
        }
        linearLayout.addView(
            button,
            LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 48f, 0, 16f, 28f, 16f, 16f)
        )

        setCustomView(frameLayout)
    }
}
