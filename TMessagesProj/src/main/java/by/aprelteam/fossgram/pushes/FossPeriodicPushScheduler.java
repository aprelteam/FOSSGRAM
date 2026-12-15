package by.aprelteam.fossgram.pushes;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** FOSSGRAM periodic push scheduler. Separate from Telegram's Keep-Alive. */
public final class FossPeriodicPushScheduler {

    private static final int REQUEST_CODE = 487411; // FOSSGRAM periodic push

    private FossPeriodicPushScheduler() {}

    public static void schedule(Context context) {
        schedule(context, FossPushMode.getPollingIntervalMs(FossPushMode.getMode()));
    }

    public static void schedule(Context context, long intervalMs) {
        if (context == null) return;
        Context appContext = context.getApplicationContext();
        AlarmManager alarmManager = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;
        if (intervalMs < 60_000L) {
            intervalMs = 60_000L;
        }

        PendingIntent pendingIntent = pendingIntent(appContext);
        alarmManager.cancel(pendingIntent);
        long firstRun = System.currentTimeMillis() + intervalMs;
        // Inexact + not RTC_WAKEUP: Android can batch checks and respect Doze.
        alarmManager.setInexactRepeating(
                AlarmManager.RTC,
                firstRun,
                intervalMs,
                pendingIntent
        );
    }

    public static void cancel(Context context) {
        if (context == null) return;
        Context appContext = context.getApplicationContext();
        AlarmManager alarmManager = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;
        alarmManager.cancel(pendingIntent(appContext));
    }

    private static PendingIntent pendingIntent(Context context) {
        Intent intent = new Intent(context, FossPeriodicPushReceiver.class);
        intent.setAction(FossPeriodicPushReceiver.ACTION_PERIODIC_CHECK);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getBroadcast(context, REQUEST_CODE, intent, flags);
    }
}
