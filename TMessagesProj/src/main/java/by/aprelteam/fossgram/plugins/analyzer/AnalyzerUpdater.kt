/*

 This is the source code of FOSSGRAM for Android.

 Static-analysis updates are not published for FOSSGRAM yet, so the automatic
 analyzer updater is intentionally a no-op. The engine itself still validates
 plugins before installation.

*/

package by.aprelteam.fossgram.plugins.analyzer

internal object AnalyzerUpdater {

    @JvmStatic
    fun check() {
        // No remote analyzer bundle for FOSSGRAM.
    }

    @JvmStatic
    fun check(force: Boolean) {
        // No remote analyzer bundle for FOSSGRAM.
    }
}
