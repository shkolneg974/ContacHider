package com.example.conthidden;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.conthidden.db.AppDatabase;
import com.example.conthidden.db.HiddenContact;

import java.util.List;

public class WatchdogWorker extends Worker {

    public WatchdogWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @Override
    public Result doWork() {
        Context ctx = getApplicationContext();
        long now = System.currentTimeMillis();
        List<HiddenContact> all = AppDatabase.get(ctx).dao().allOnce();
        for (HiddenContact c : all) {
            if (c.restoreAtMillis <= now) {
                try {
                    ContactOps.restoreContact(ctx, c);
                    AppDatabase.get(ctx).dao().deleteById(c.contactId);
                    Log.d("ContHidden", "Watchdog: восстановлен контакт id=" + c.contactId);
                } catch (Exception e) {
                    Log.e("ContHidden", "Watchdog: ошибка восстановления", e);
                }
            }
        }
        return Result.success();
    }
}
