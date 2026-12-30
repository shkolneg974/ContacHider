package com.example.conthidden;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.conthidden.db.AppDatabase;
import com.example.conthidden.db.HiddenContact;

import java.util.List;

public class UnhideWorker extends Worker {

    public UnhideWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @Override
    public Result doWork() {
        long contactId = getInputData().getLong("contactId", -1);
        if (contactId == -1) return Result.failure();

        Context ctx = getApplicationContext();

        // Ищем запись в базе (если DAO есть метод getById — замени поиск на него)
        HiddenContact target = null;
        List<HiddenContact> all = AppDatabase.get(ctx).dao().allOnce();
        for (HiddenContact c : all) {
            if (c.contactId == contactId) {
                target = c;
                break;
            }
        }
        if (target == null) return Result.success(); // уже восстановлен

        try {
            ContactOps.restoreContact(ctx, target);
            AppDatabase.get(ctx).dao().deleteById(contactId);
            Log.d("ContHidden", "Контакт восстановлен: id=" + contactId);
            return Result.success();
        } catch (Exception e) {
            Log.e("ContHidden", "Ошибка восстановления", e);
            return Result.retry();
        }
    }
}

