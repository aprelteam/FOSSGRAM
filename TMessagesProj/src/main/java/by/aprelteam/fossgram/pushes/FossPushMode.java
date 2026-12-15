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
    public static final int BATTERY = 1;     // every 15 minutes (legacy value)
    public static final int OFF = 2;
    public static final int POLL_5 = 3;      // every 5 minutes
    public static final int POLL_60 = 4;     // every 60 minutes
    public static final int POLL_1 = 5;      // every 1 minute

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
        if (value == BATTERY || value == OFF || value == POLL_5 || value == POLL_60 || value == POLL_1) {
            return value;
        }
        return REAL_TIME;
    }

    public static boolean isPolling(int mode) {
        return mode == BATTERY || mode == POLL_5 || mode == POLL_60 || mode == POLL_1;
    }

    public static long getPollingIntervalMs(int mode) {
        switch (mode) {
            case POLL_1:
                return 60L * 1000L;
            case POLL_5:
                return 5L * 60L * 1000L;
            case POLL_60:
                return 60L * 60L * 1000L;
            case BATTERY:
            default:
                return 15L * 60L * 1000L;
        }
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
        switch (getMode()) {
            case POLL_1:
                return LocaleController.getString(R.string.FossPushModePoll1);
            case POLL_5:
                return LocaleController.getString(R.string.FossPushModePoll5);
            case BATTERY:
                return LocaleController.getString(R.string.FossPushModeBattery);
            case POLL_60:
                return LocaleController.getString(R.string.FossPushModePoll60);
            case OFF:
                return LocaleController.getString(R.string.FossPushModeOff);
            case REAL_TIME:
            default:
                return LocaleController.getString(R.string.FossPushModeRealtime);
        }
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

        final int[] modes = new int[] {REAL_TIME, POLL_1, POLL_5, BATTERY, POLL_60, OFF};
        ArrayList<CharSequence> items = new ArrayList<>();
        int checked = getMode();
        int checkedIndex = 0;
        for (int i = 0; i < modes.length; i++) {
            if (modes[i] == checked) {
                checkedIndex = i;
            }
            String prefix = modes[i] == checked ? "\u2713 " : "   ";
            items.add(prefix + labelFor(modes[i]));
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(context, fragment.getResourceProvider());
        builder.setTitle(LocaleController.getString(R.string.FossPushModeTitle));
        builder.setItems(items.toArray(new CharSequence[0]), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                int mode = which >= 0 && which < modes.length ? modes[which] : REAL_TIME;
                setMode(currentAccount, mode);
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

    private static String labelFor(int mode) {
        switch (mode) {
            case POLL_1:
                return LocaleController.getString(R.string.FossPushModePoll1);
            case POLL_5:
                return LocaleController.getString(R.string.FossPushModePoll5);
            case BATTERY:
                return LocaleController.getString(R.string.FossPushModeBattery);
            case POLL_60:
                return LocaleController.getString(R.string.FossPushModePoll60);
            case OFF:
                return LocaleController.getString(R.string.FossPushModeOff);
            case REAL_TIME:
            default:
                return LocaleController.getString(R.string.FossPushModeRealtime);
        }
    }
}
