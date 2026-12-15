/*

 This is the source code of FOSSGRAM for Android.

 Minimal settings-registry replacement: the plugin engine only needs the
 deeplink constants and the "setting not found" bulletin.

*/

package by.aprelteam.fossgram.plugins.preferences.utils

import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.BulletinFactory

object SettingsRegistry {

    const val deeplinkPrefix = "fossgramSettings"
    const val deeplinkPluginIdQueryKey = "p"
    const val deeplinkSettingQueryKey = "s"

    const val SHRUG_MAN = "\uD83E\uDD37\u200D\u2642\uFE0F"

    @JvmStatic
    fun getInstance(): SettingsRegistry = this

    @JvmStatic
    fun onSettingNotFound(fragment: BaseFragment?) {
        if (fragment == null) {
            return
        }
        BulletinFactory.of(fragment)
            .createEmojiBulletin(SHRUG_MAN, LocaleController.getString(R.string.NoSuchSetting))
            .show()
    }
}
