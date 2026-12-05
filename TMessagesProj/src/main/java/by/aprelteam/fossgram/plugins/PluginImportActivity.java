package by.aprelteam.fossgram.plugins;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

/**
 * Exported entry point so a plugin file (`.plugin`, `.meow`, `.elyx`, `.eaf`,
 * `.elyx.zip`, `.eaf.zip`, `.meow.zip`, `.plugin.zip`, `.jar`, `.zip`) can be
 * opened from a file manager / share sheet. `.meow` is an alias for every
 * supported plugin format.
 */
public class PluginImportActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        handle(getIntent());
        finish();
    }

    private void handle(Intent intent) {
        if (intent == null) return;
        Plugins.init(getApplicationContext());
        try {
            Uri uri = null;
            String action = intent.getAction();
            if (Intent.ACTION_SEND.equals(action)) {
                Object extra = intent.getParcelableExtra(Intent.EXTRA_STREAM);
                if (extra instanceof Uri) uri = (Uri) extra;
            } else if (Intent.ACTION_VIEW.equals(action)) {
                uri = intent.getData();
            }
            if (uri == null) return;

            String name = queryDisplayName(uri);
            // scheme "file"
            if ("file".equals(uri.getScheme()) && uri.getPath() != null) {
                java.io.File f = new java.io.File(uri.getPath());
                if (name == null) name = f.getName();
                PluginRegistry.Entry e = Plugins.install(getApplicationContext(), f);
                toast(e != null);
                return;
            }
            try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                if (in == null) { toast(false); return; }
                PluginRegistry.Entry e = Plugins.installFromStream(getApplicationContext(), in, name != null ? name : "plugin.plugin");
                toast(e != null);
            }
        } catch (Throwable t) {
            toast(false);
        }
    }

    private void toast(boolean ok) {
        // No string-resource dependency: avoid Resources.NotFoundException under resource shrinking.
        String msg = ok ? "Плагин установлен" : "Не удалось установить плагин";
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private String queryDisplayName(Uri uri) {
        try (android.database.Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) return c.getString(idx);
            }
        } catch (Throwable ignored) {}
        return null;
    }
}
