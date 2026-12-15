/*

 This is the source code of FOSSGRAM for Android.

 Map provider picker shared by LocationActivity and the attach sheet.

*/

package by.aprelteam.fossgram.maps;

import android.app.Activity;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;

public final class MapProviderDialog {

    private MapProviderDialog() {}

    public static void show(Activity activity, Theme.ResourcesProvider resourcesProvider, Runnable onChanged) {
        if (activity == null || !AndroidUtilities.isActivityRunning(activity)) {
            return;
        }
        CharSequence[] raw = FossMapProviders.getNames();
        final CharSequence[] items = new CharSequence[raw.length];
        int checked = FossMapProviders.getSelected();
        for (int i = 0; i < raw.length; i++) {
            items[i] = (i == checked ? "✓ " : "   ") + raw[i];
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, resourcesProvider);
        builder.setTitle(LocaleController.getString(R.string.MapProvider));
        builder.setItems(items, (dialog, which) -> {
            FossMapProviders.setSelected(which);
            if (onChanged != null) {
                onChanged.run();
            }
            dialog.dismiss();
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        AlertDialog dialog = builder.create();
        dialog.show();
    }
}
