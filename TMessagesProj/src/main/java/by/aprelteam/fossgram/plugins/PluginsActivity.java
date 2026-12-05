package by.aprelteam.fossgram.plugins;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

import java.io.InputStream;
import java.util.List;

/**
 * «Плагины» / Plugins settings screen.
 *
 * <p>One master toggle enables/disables plugin support; below it the list of
 * installed plugins, an import button, and the supported formats. Lives in
 * {@code by.aprelteam.fossgram.plugins}; no vendor branding.</p>
 */
public class PluginsActivity extends BaseFragment {

    private static final int REQUEST_IMPORT = 501;

    private LinearLayout content;
    private ScrollView scroll;
    private Switch masterSwitch;

    @Override
    protected boolean useSimpleActionBar() { return true; }

    @Override
    public boolean isSupportEdgeToEdge() { return true; }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setTitle(LocaleController.getString(R.string.Plugins));
        simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) { if (id == -1) finishFragment(); }
        });

        scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(12), dp(12), dp(12), dp(24));
        scroll.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        fragmentView = scroll;

        rebuild();
        return fragmentView;
    }

    private void rebuild() {
        Context context = getContext();
        if (context == null || content == null) return;
        content.removeAllViews();

        int textColor = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int subColor = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);

        // Master toggle
        LinearLayout masterRow = row(context);
        TextView masterLabel = text(context, LocaleController.getString(R.string.PluginsEnable), 16, textColor);
        masterLabel.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        masterSwitch = new Switch(context);
        masterSwitch.setChecked(Plugins.isEnabled());
        masterSwitch.setOnCheckedChangeListener((CompoundButton b, boolean checked) -> {
            Plugins.setEnabled(checked);
            rebuild();
        });
        masterRow.addView(masterLabel);
        masterRow.addView(masterSwitch);
        content.addView(masterRow);

        TextView masterInfo = text(context, LocaleController.getString(R.string.PluginsInfo), 13, subColor);
        masterInfo.setPadding(dp(4), 0, dp(4), dp(12));
        content.addView(masterInfo);

        // Import
        Button importButton = new Button(context);
        importButton.setText(LocaleController.getString(R.string.PluginsImport));
        importButton.setAllCaps(false);
        importButton.setOnClickListener(v -> openImport());
        importButton.setEnabled(Plugins.isEnabled());
        content.addView(importButton, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView formats = text(context, LocaleController.getString(R.string.PluginsSupportedFormats) + "\n" + TextUtils.join(", ", PluginFormat.supportedExtensionsList()), 12, subColor);
        formats.setPadding(dp(4), dp(8), dp(4), dp(12));
        content.addView(formats);

        // Installed list
        TextView header = text(context, LocaleController.getString(R.string.PluginsInstalled), 15, textColor);
        header.setPadding(dp(4), dp(12), dp(4), dp(6));
        content.addView(header);

        List<PluginRegistry.Entry> entries = Plugins.getRegistry() != null ? Plugins.getRegistry().getEntries() : java.util.Collections.emptyList();
        if (entries.isEmpty()) {
            TextView empty = text(context, LocaleController.getString(R.string.PluginsEmpty), 14, subColor);
            empty.setPadding(dp(4), dp(8), dp(4), dp(8));
            content.addView(empty);
        } else {
            for (PluginRegistry.Entry e : entries) addPluginRow(context, e, textColor, subColor);
        }
    }

    private void addPluginRow(Context context, PluginRegistry.Entry e, int textColor, int subColor) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = dp(6);
        card.setLayoutParams(cardLp);

        LinearLayout top = row(context);
        TextView name = text(context, e.name, 16, textColor);
        name.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch sw = new Switch(context);
        sw.setChecked(e.enabled);
        sw.setOnCheckedChangeListener((CompoundButton b, boolean checked) -> {
            Plugins.getRegistry().setEnabled(e.id, checked);
            e.enabled = checked;
            if (!checked && e.plugin != null) { try { e.plugin.onPluginUnload(e.context); } catch (Throwable ignored) {} }
            rebuild();
        });
        top.addView(name);
        top.addView(sw);
        card.addView(top);

        StringBuilder meta = new StringBuilder();
        meta.append(e.id);
        if (e.version != null && !e.version.isEmpty()) meta.append(" · v").append(e.version);
        if (e.author != null && !e.author.isEmpty()) meta.append(" · ").append(e.author);
        meta.append(" · ").append(e.type);
        meta.append(" · ").append(e.state);
        TextView metaView = text(context, meta.toString(), 12, subColor);
        card.addView(metaView);

        if (e.description != null && !e.description.isEmpty()) {
            TextView desc = text(context, e.description, 12, subColor);
            desc.setPadding(0, dp(4), 0, 0);
            card.addView(desc);
        }
        if (e.lastError != null && !e.lastError.isEmpty()) {
            TextView err = text(context, e.lastError, 12, 0xFFFF3B30);
            err.setPadding(0, dp(4), 0, 0);
            card.addView(err);
        }

        Button remove = new Button(context);
        remove.setText(LocaleController.getString(R.string.PluginsUninstall));
        remove.setAllCaps(false);
        remove.setOnClickListener(v -> { Plugins.uninstall(e.id); rebuild(); });
        LinearLayout.LayoutParams rmLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rmLp.topMargin = dp(6);
        rmLp.gravity = Gravity.END;
        remove.setLayoutParams(rmLp);
        card.addView(remove);

        content.addView(card);
    }

    private void openImport() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                    "application/zip", "application/octet-stream", "application/java-archive", "*/*"
            });
            Activity a = getParentActivity();
            if (a != null) a.startActivityForResult(intent, REQUEST_IMPORT);
        } catch (Throwable t) {
            // no document picker
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQUEST_IMPORT && resultCode == Activity.RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) importUri(uri);
        }
    }

    private void importUri(Uri uri) {
        Context context = getContext();
        if (context == null) return;
        String name = queryDisplayName(context, uri);
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) { android.widget.Toast.makeText(context, LocaleController.getString(R.string.PluginsImportFailed), android.widget.Toast.LENGTH_SHORT).show(); return; }
            PluginRegistry.Entry e = Plugins.installFromStream(context, in, name != null ? name : "plugin.plugin");
            int msg = e != null ? R.string.PluginsImported : R.string.PluginsImportFailed;
            android.widget.Toast.makeText(context, LocaleController.getString(msg), android.widget.Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            android.widget.Toast.makeText(context, LocaleController.getString(R.string.PluginsImportFailed), android.widget.Toast.LENGTH_SHORT).show();
        }
        rebuild();
    }

    private static String queryDisplayName(Context context, Uri uri) {
        try (android.database.Cursor c = context.getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) return c.getString(idx);
            }
        } catch (Throwable ignored) {}
        return null;
    }

    /* view helpers */
    private LinearLayout row(Context context) {
        LinearLayout r = new LinearLayout(context);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        return r;
    }

    private TextView text(Context context, CharSequence s, int sp, int color) {
        TextView t = new TextView(context);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        return t;
    }

    private int dp(float v) { return AndroidUtilities.dp(v); }

    @Override
    public boolean onFragmentCreate() {
        boolean created = super.onFragmentCreate();
        if (Plugins.isCompiledIn() && !Plugins.isInitialized() && getContext() != null) Plugins.init(getContext());
        return created;
    }

    @Override public void onFragmentDestroy() { super.onFragmentDestroy(); }
}