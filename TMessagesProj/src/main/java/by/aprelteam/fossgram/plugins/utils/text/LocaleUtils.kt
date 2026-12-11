/*

 This is the source code of FOSSGRAM for Android.

 Subset of exteraGram's LocaleUtils used by the plugin engine.

*/

package by.aprelteam.fossgram.plugins.utils.text

import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ImageSpan
import androidx.core.content.ContextCompat
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme

object LocaleUtils {

    @JvmStatic
    fun createCopySpan(fragment: BaseFragment): Spannable {
        val copyText = SpannableString(" ")
        val copyIcon = ContextCompat.getDrawable(fragment.parentActivity, R.drawable.msg_copy)?.mutate()
        if (copyIcon != null) {
            copyIcon.colorFilter = PorterDuffColorFilter(
                Theme.getColor(Theme.key_undo_cancelColor, fragment.resourceProvider),
                PorterDuff.Mode.SRC_IN
            )
            val size = AndroidUtilities.dp(22f)
            copyIcon.setBounds(0, 0, size, size)
            copyText.setSpan(
                ImageSpan(copyIcon, ImageSpan.ALIGN_BOTTOM),
                0,
                1,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        return copyText
    }
}
