package by.aprelteam.fossgram.pushes;

import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.ArrayList;

/**
 * FOSSGRAM-owned notification backend selector.
 *
 * Keep this separate from upstream Telegram notification logic. The host patch in
 * {@code NotificationsSettingsActivity} only needs to open this selector; all
 * FOSSGRAM preference migration, labels, modes and persistence live here.
 */
public final class FossPushMode {

    public static final int REAL_TIME = 0;
    public static final int BATTERY = 1;
    public static final int OFF = 2;

    /** Global SharedPreferences key. Not tied to Telegram's per-account keys. */
    public static final String PREF_KEY = "fossgram_push_mode";

    private FossPushMode() {}

    public static int getMode() {
        SharedPreferences preferences = MessagesController.getGlobalNotificationsSettings();
        if (preferences == null) {
            return REAL_TIME;
        }
        if (preferences.contains(PREF_KEY)) {
            return clamp(preferences.getInt(PREF_KEY, REAL_TIME));
        }
        // Legacy FOSSGRAM/Telegram users: Keep-Alive enabled means Real-time;
        // disabled means Off. Battery is a new explicit choice.
        boolean legacyKeepAlive = preferences.getBoolean(
                "pushService",
                preferences.getBoolean("keepAliveService", true)
        );
        return legacyKeepAlive ? REAL_TIME : OFF;
    }

    public static int clamp(int value) {
        if (value == BATTERY) return BATTERY;
        if (value == OFF) return OFF;
        return REAL_TIME;
    }

    public static String getTitle() {
        return LocaleController.getString(R.string.FossPushModeTitle);
    }

    /**
     * "Background Connection" preference. It is independent from the service
     * mode: the mode decides whether the push service runs at all, this decides
     * whether the socket may stay connected while the app is in background.
     */
    public static boolean isConnectionEnabled() {
        SharedPreferences preferences = MessagesController.getGlobalNotificationsSettings();
        if (preferences == null) {
            return true;
        }
        if (preferences.contains("pushConnection")) {
            return preferences.getBoolean("pushConnection", true);
        }
        return getMode() == REAL_TIME;
    }

    public static void setConnectionEnabled(int currentAccount, boolean enabled) {
        SharedPreferences globalPreferences = MessagesController.getGlobalNotificationsSettings();
        if (globalPreferences != null) {
            globalPreferences.edit().putBoolean("pushConnection", enabled).apply();
        }
        int account = UserConfig.isValidAccount(currentAccount)
                ? currentAccount
                : UserConfig.selectedAccount;
        SharedPreferences accountPreferences = MessagesController.getNotificationsSettings(account);
        if (accountPreferences != null) {
            accountPreferences.edit().putBoolean("pushConnection", enabled).apply();
        }
        try {
            ConnectionsManager.getInstance(account)
                    .setPushConnectionEnabled(enabled && getMode() == REAL_TIME);
        } catch (Throwable ignore) {}
    }

    public static String getModeLabel() {
        int mode = getMode();
        if (mode == BATTERY) {
            return LocaleController.getString(R.string.FossPushModeBattery);
        }
        if (mode == OFF) {
            return LocaleController.getString(R.string.FossPushModeOff);
        }
        return LocaleController.getString(R.string.FossPushModeRealtime);
    }

    public static void setMode(int currentAccount, int requestedMode) {
        int mode = clamp(requestedMode);
        boolean realTime = mode == REAL_TIME;

        SharedPreferences globalPreferences = MessagesController.getGlobalNotificationsSettings();
        if (globalPreferences != null) {
            SharedPreferences.Editor editor = globalPreferences.edit();
            editor.putInt(PREF_KEY, mode);
            editor.putBoolean("pushService", realTime);
            editor.putBoolean("pushConnection", realTime);
            editor.apply();
        }

        int account = UserConfig.isValidAccount(currentAccount)
                ? currentAccount
                : UserConfig.selectedAccount;
        SharedPreferences accountPreferences = MessagesController.getNotificationsSettings(account);
        if (accountPreferences != null) {
            SharedPreferences.Editor editor = accountPreferences.edit();
            editor.putBoolean("pushService", realTime);
            editor.putBoolean("pushConnection", realTime);
            editor.apply();
        }

        try {
            ConnectionsManager.getInstance(account).setPushConnectionEnabled(realTime);
        } catch (Throwable ignore) {}
    }

    public static void showSelector(BaseFragment fragment, int currentAccount, Runnable onChanged) {
        if (fragment == null) {
            return;
        }
        Context context = fragment.getParentActivity();
        if (context == null) {
            return;
        }

        ArrayList<CharSequence> items = new ArrayList<>();
        items.add(LocaleController.getString(R.string.FossPushModeRealtime));
        items.add(LocaleController.getString(R.string.FossPushModeBattery));
        items.add(LocaleController.getString(R.string.FossPushModeOff));

        int checked = getMode();
        for (int i = 0; i < items.size(); i++) {
            String prefix = i == checked ? "✓ " : "   ";
            items.set(i, prefix + items.get(i));
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(context, fragment.getResourceProvider());
        builder.setTitle(LocaleController.getString(R.string.FossPushModeTitle));
        builder.setItems(items.toArray(new CharSequence[0]), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                setMode(currentAccount, which);
                if (ApplicationLoader.applicationContext != null) {
                    ApplicationLoader.startPushService();
                }
                if (onChanged != null) {
                    onChanged.run();
                }
                dialog.dismiss();
            }
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        fragment.showDialog(builder.create());
    }
}
