/*

 This is the source code of FOSSGRAM for Android.

 Plugin repository links are opened in the browser. The exteraGram catalog UI is
 not part of FOSSGRAM, so a repository link simply resolves to its public page.

*/

package by.aprelteam.fossgram.plugins.catalog

import android.net.Uri
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import org.telegram.messenger.browser.Browser
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.BulletinFactory

object PluginRepositoryLinks {

    @JvmStatic
    fun build(username: String): String = "https://t.me/$username"

    @JvmStatic
    fun buildGit(url: String): String = url

    @JvmStatic
    fun open(fragment: BaseFragment, username: String) {
        openUrl(fragment, build(username))
    }

    @JvmStatic
    fun openGit(fragment: BaseFragment, url: String) {
        val normalized = normalizeUrl(url)
        if (normalized == null) {
            BulletinFactory.of(fragment)
                .createSimpleBulletin(R.raw.error, LocaleController.getString(R.string.ErrorOccurred))
                .show()
            return
        }
        openUrl(fragment, normalized)
    }

    private fun openUrl(fragment: BaseFragment, url: String) {
        val activity = fragment.parentActivity ?: return
        if (url.isBlank()) {
            return
        }
        try {
            Browser.openUrl(activity, Uri.parse(url))
        } catch (t: Throwable) {
            BulletinFactory.of(fragment)
                .createSimpleBulletin(R.raw.error, LocaleController.getString(R.string.ErrorOccurred))
                .show()
        }
    }

    private fun normalizeUrl(input: String): String? {
        var url = input.trim()
        if (url.isEmpty()) {
            return null
        }
        if (url.startsWith("github.com/") || url.startsWith("gitlab.com/")) {
            url = "https://$url"
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return null
        }
        return url
    }
}
