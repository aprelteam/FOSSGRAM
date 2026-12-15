package by.aprelteam.fossgram.pushes;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;

/** Runs a periodic FOSSGRAM check without persistent foreground service. */
public class FossPeriodicPushReceiver extends BroadcastReceiver {

    public static final String ACTION_PERIODIC_CHECK = "by.aprelteam.fossgram.PERIODIC_PUSH_CHECK";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !ACTION_PERIODIC_CHECK.equals(intent.getAction())) {
            return;
        }
        int mode = FossPushMode.getMode();
        if (!FossPushMode.isPolling(mode)) {
            return;
        }

        ApplicationLoader.postInitApplication();
        int account = UserConfig.selectedAccount;
        try {
            ConnectionsManager connectionsManager = ConnectionsManager.getInstance(account);
            connectionsManager.checkConnection();
            connectionsManager.resumeNetworkMaybe();
        } catch (Throwable ignore) {}
    }
}
