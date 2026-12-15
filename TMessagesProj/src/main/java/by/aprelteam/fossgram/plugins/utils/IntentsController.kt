/*

 This is the source code of FOSSGRAM for Android.

 Bridges the exteraGram plugin intent system to FOSSGRAM's own plugin intent
 handling. The Elyx SDK hooks the `handleIntent` entry point by reflection.

*/

package by.aprelteam.fossgram.plugins.utils

import android.content.Intent
import by.aprelteam.fossgram.plugins.ui.PluginIntentHandler
import org.telegram.ui.LaunchActivity

object IntentsController {
    fun handleIntent(activity: android.app.Activity, intent: Intent?): Boolean =
        PluginIntentHandler.handleIntent(activity, intent)

    @JvmStatic
    fun handleIntent(intent: Intent?): Boolean {
        val activity = LaunchActivity.instance ?: return false
        return PluginIntentHandler.handleIntent(activity, intent)
    }
}
