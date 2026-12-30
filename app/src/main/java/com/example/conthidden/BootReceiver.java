package com.example.conthidden;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.conthidden.db.AppDatabase;
import com.example.conthidden.db.HiddenContact;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        // для каждого скрытого контакта ставим будильник заново
        for (HiddenContact c : AppDatabase.get(ctx).dao().allOnce()) {
            UnhideAlarm.set(ctx, c.contactId, c.restoreAtMillis);
        }
    }
}

