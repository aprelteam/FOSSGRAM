/*

 This is the source code of FOSSGRAM for Android.

 Native plugin source viewer. Text plugins are shown in a scrollable monospace
 dialog; anything else is handed to the system viewer.

*/

package by.aprelteam.fossgram.plugins.ui.components

import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.TextView
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.FileLog
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.LayoutHelper
import java.io.File

object PluginFileViewer {

    private const val MAX_FILE_SIZE = 512 * 1024
    private const val SNIFF_LENGTH = 8192

    @JvmStatic
    fun canOpen(file: File?): Boolean {
        if (file == null || !file.exists() || !file.isFile || file.length() > MAX_FILE_SIZE) {
            return false
        }
        return isText(file)
    }

    @JvmStatic
    fun openExternally(fragment: BaseFragment?, file: File?, fileName: String? = null): Boolean {
        val activity = fragment?.parentActivity ?: return false
        if (file == null || !file.exists() || !file.isFile) {
            return false
        }
        val name = fileName?.takeIf { it.isNotBlank() } ?: file.name
        return try {
            AndroidUtilities.openForView(file, name, "text/plain", activity, fragment.resourceProvider, false)
        } catch (t: Throwable) {
            FileLog.e(t)
            BulletinFactory.of(fragment)
                .createSimpleBulletin(R.raw.error, LocaleController.getString(R.string.ErrorOccurred))
                .show()
            false
        }
    }

    @JvmStatic
    fun open(fragment: BaseFragment?, file: File?, fileName: String? = null): Boolean {
        val activity = fragment?.parentActivity ?: return false
        if (file == null || !file.exists() || !file.isFile) {
            return false
        }
        if (!canOpen(file)) {
            return openExternally(fragment, file, fileName)
        }

        val text = try {
            file.readText(Charsets.UTF_8)
        } catch (t: Throwable) {
            FileLog.e(t)
            return openExternally(fragment, file, fileName)
        }

        val scrollView = ScrollView(activity)
        val textView = TextView(activity).apply {
            setTextIsSelectable(true)
            setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, fragment.resourceProvider))
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
            typeface = Typeface.MONOSPACE
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(12f), AndroidUtilities.dp(20f), AndroidUtilities.dp(12f))
            setText(text)
        }
        scrollView.addView(
            textView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.START
            )
        )

        val builder = AlertDialog.Builder(activity, fragment.resourceProvider)
            .setTitle(fileName?.takeIf { it.isNotBlank() } ?: file.name)
            .setView(scrollView)
            .setPositiveButton(LocaleController.getString(R.string.Close), null)
        val dialog = builder.create()
        fragment.showDialog(dialog)
        return true
    }

    private fun isText(file: File): Boolean {
        return try {
            file.inputStream().use { stream ->
                val buffer = ByteArray(SNIFF_LENGTH)
                val read = stream.read(buffer)
                read > 0 && buffer.take(read).none { it == 0.toByte() }
            }
        } catch (t: Throwable) {
            FileLog.e(t)
            false
        }
    }
}
