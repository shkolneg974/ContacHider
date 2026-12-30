package com.example.conthidden;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class UnhideAlarm {

    public static void set(Context ctx, long contactId, long restoreAt) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = pending(ctx, contactId);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && !am.canScheduleExactAlarms()) {
            // разрешения нет — будильник не ставим, остаётся WorkManager
            return;
        }

        long delay = Math.max(0, restoreAt - System.currentTimeMillis());
        // margin: за 1 минуту до воркера, чтобы будильник был первым
        long triggerAt = System.currentTimeMillis() + Math.max(0, delay - 60_000);

        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
    }

    public static void cancel(Context ctx, long contactId) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pending(ctx, contactId));
    }

    private static PendingIntent pending(Context ctx, long contactId) {
        Intent i = new Intent(ctx, UnhideReceiver.class);
        i.putExtra("contactId", contactId);
        // requestCode = (int) contactId — один будильник на контакт
        return PendingIntent.getBroadcast(ctx, (int) contactId, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}

