/*

  This is the source code of FOSSGRAM for Android.

  Shared plugin error UI. Every install / enable / runtime error can be copied
  to the clipboard, both from a full dialog and from the compact bulletin used
  in tight screens.

*/

package by.aprelteam.fossgram.plugins.ui

import android.text.TextUtils
import by.aprelteam.fossgram.plugins.utils.text.LocaleUtils
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.BulletinFactory

object PluginDialogs {

    /** Full dialog with a "Copy" action for the complete message. */
    @JvmStatic
    @JvmOverloads
    fun showError(
        fragment: BaseFragment?,
        message: CharSequence?,
        title: CharSequence? = null,
    ) {
        if (fragment == null || TextUtils.isEmpty(message)) {
            return
        }
        val activity = fragment.parentActivity ?: return
        if (!AndroidUtilities.isActivityRunning(activity)) {
            return
        }
        val text = message.toString()
        val builder = AlertDialog.Builder(activity, fragment.resourceProvider)
            .setTitle(title ?: LocaleController.getString(R.string.ErrorOccurred))
            .setMessage(text)
            .setPositiveButton(LocaleController.getString(R.string.Close), null)
            .setNeutralButton(LocaleController.getString(R.string.Copy)) { _, _ ->
                if (AndroidUtilities.addToClipboard(text)) {
                    BulletinFactory.of(fragment)
                        .createCopyBulletin(LocaleController.getString(R.string.TextCopied))
                        .show()
                }
            }
        try {
            fragment.showDialog(builder.create())
        } catch (t: Throwable) {
            BulletinFactory.of(fragment)
                .createSimpleBulletin(R.raw.error, text)
                .show()
        }
    }

    /** Compact bulletin that still lets the user copy the underlying error. */
    @JvmStatic
    fun showErrorBulletin(fragment: BaseFragment?, message: CharSequence?) {
        if (fragment == null || TextUtils.isEmpty(message)) {
            return
        }
        val text = message.toString()
        try {
            BulletinFactory.of(fragment)
                .createSimpleBulletin(
                    R.raw.error,
                    text,
                    LocaleUtils.createCopySpan(fragment),
                ) {
                    if (AndroidUtilities.addToClipboard(text)) {
                        BulletinFactory.of(fragment)
                            .createCopyBulletin(LocaleController.getString(R.string.TextCopied))
                            .show()
                    }
                }
                .show()
        } catch (t: Throwable) {
            BulletinFactory.of(fragment)
                .createSimpleBulletin(R.raw.error, text)
                .show()
        }
    }
}
