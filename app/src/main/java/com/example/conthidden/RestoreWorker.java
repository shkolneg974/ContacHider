package com.example.conthidden;
import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.conthidden.db.AppDatabase;
import com.example.conthidden.db.HiddenContact;

import java.util.concurrent.TimeUnit;

public class RestoreWorker extends Worker {

    public RestoreWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        // Получаем contactId из входных данных
        long contactId = getInputData().getLong("contactId", -1L);
        if (contactId == -1L) {
            return Result.failure();
        }

        HiddenContact stored = AppDatabase.get(getApplicationContext()).dao().getById(contactId);
        if (stored == null) {
            // Контакт уже восстановлен вручную или удалён из БД
            return Result.success();
        }

        long now = System.currentTimeMillis();
        if (now < stored.restoreAtMillis) {
            long remaining = stored.restoreAtMillis - now;
            OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(RestoreWorker.class)
                    .setInitialDelay(remaining, TimeUnit.MILLISECONDS)
                    .setInputData(getInputData())
                    .addTag("contact_restore")
                    .build();
            WorkManager.getInstance(getApplicationContext()).enqueue(request);
            return Result.success();
        }

        try {
            ContactOps.restoreContact(getApplicationContext(), stored);
        } catch (Exception e) {
            // Транзиентный сбой провайдера контактов — пробуем позже
            return Result.retry();
        }

        AppDatabase.get(getApplicationContext()).dao().deleteById(contactId);
        showNotification(stored.displayName, contactId); // передаём contactId вместо использования несуществующего поля
        return Result.success();
    }

    private void showNotification(String name, long contactId) {
        Context ctx = getApplicationContext();

        // Проверка разрешения на уведомления (для Android 13+)
        if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            // Если разрешения нет — можно не показывать уведомление, контакт уже восстановлен
            return;
        }

        NotificationManager nm =
                (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(
                    "restore_ch", "Восстановление контактов",
                    NotificationManager.IMPORTANCE_DEFAULT));
        }

        // Используем contactId для генерации уникального ID уведомления
        int notificationId = (int) (contactId % Integer.MAX_VALUE);
        nm.notify(notificationId,
                new NotificationCompat.Builder(ctx, "restore_ch")
                        .setSmallIcon(android.R.drawable.stat_sys_warning)
                        .setContentTitle("Контакт возвращён")
                        .setContentText("Контакт \"" + name + "\" восстановлен в телефонной книге")
                        .setAutoCancel(true)
                        .build());
    }
}