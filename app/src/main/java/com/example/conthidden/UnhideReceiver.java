package com.example.conthidden;


import android.content.Context;
import android.content.Intent;
import android.util.Log;


import android.content.BroadcastReceiver;  // ← верно
import com.example.conthidden.db.AppDatabase;
import com.example.conthidden.db.HiddenContact;

public class UnhideReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context ctx, Intent intent) {
        long contactId = intent.getLongExtra("contactId", -1);
        if (contactId == -1) return;

        HiddenContact c = AppDatabase.get(ctx).dao().getById(contactId);
        if (c == null) return; // уже восстановлен воркером — норма

        long now = System.currentTimeMillis();
        if (c.restoreAtMillis > now + 60_000) {
            // база говорит, что рано (время двигали) — переставляем будильник
            UnhideAlarm.set(ctx, contactId, c.restoreAtMillis);
            return;
        }

        try {
            ContactOps.restoreContact(ctx, c);
            AppDatabase.get(ctx).dao().deleteById(contactId);
            Log.d("ContHidden", "Alarm: восстановлен контакт id=" + contactId);
        } catch (Exception e) {
            Log.e("ContHidden", "Alarm: ошибка восстановления", e);
        }
    }
}

