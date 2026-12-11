/*

 This is the source code of FOSSGRAM for Android.

 The plugin info screen is not ported in full. The Elyx plugin SDK only needs
 the target of the info-screen hooks, so a stub with the hooked surface is used.

*/

package by.aprelteam.fossgram.plugins.ui

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.UniversalAdapter
import org.telegram.ui.Components.UItem

class PluginsInfoActivity : BaseFragment() {
    class PreferenceItem {
        companion object {
            @JvmStatic
            fun getEntries(): ArrayList<UItem> = ArrayList()
        }
    }

    override fun createView(context: Context): View = FrameLayout(context)

    open fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {}

    open fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {}
}
