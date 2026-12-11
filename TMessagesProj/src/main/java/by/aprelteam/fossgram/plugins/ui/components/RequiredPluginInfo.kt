/*

 This is the source code of FOSSGRAM for Android.

 Mirrors exteraGram's required-plugins data holder (the Elyx SDK reads
 `RequiredPluginInfo` to show and act on plugin requirements).

*/

package by.aprelteam.fossgram.plugins.ui.components

class RequiredPluginInfo(@JvmField val id: String) {
    @JvmField
    var name: String? = null

    @JvmField
    var requiredVersion: String? = null

    @JvmField
    var currentVersion: String? = null

    @JvmField
    var downloadUrl: String? = null

    @JvmField
    var state: Int = STATE_MISSING

    val isSatisfied: Boolean
        get() = state == STATE_SATISFIED

    companion object {
        const val STATE_MISSING = 0
        const val STATE_DISABLED = 1
        const val STATE_OUTDATED = 2
        const val STATE_SATISFIED = 3
    }
}
