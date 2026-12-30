package com.example.conthidden;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.ContactsContract;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.work.Data;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.OutOfQuotaPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.example.conthidden.db.AppDatabase;
import com.example.conthidden.db.HiddenContact;

import java.util.Calendar;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private ActivityResultLauncher<Intent> contactPicker;

    private boolean pickTimeMode;     // в каком режиме ждём выбор контакта
    private Uri pendingUri;           // контакт, ожидающий выдачи разрешения
    private long pendingHideUntil;    // время возврата для него же



    private final ActivityResultLauncher<String> writePermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        if (granted && pendingUri != null) {
                            doHide(pendingUri, pendingHideUntil);
                        } else {
                            Toast.makeText(this, "Без разрешения на контакты скрыть не получится",
                                    Toast.LENGTH_SHORT).show();
                        }
                        pendingUri = null;
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "unhide_watchdog",
                ExistingPeriodicWorkPolicy.KEEP,
                new PeriodicWorkRequest.Builder(WatchdogWorker.class,
                        15, TimeUnit.MINUTES).build());


 /*       if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }
*/
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 48, 48, 48);
        //root.setBackgroundColor(0xFF00FF00);

        Button btnPickTime = new Button(this);
        btnPickTime.setText("Скрыть контакт до заданного времени");
        btnPickTime.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));


        Button btnList = new Button(this);
        btnList.setText("Скрытые контакты");
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        listParams.setMargins(0, 24, 0, 0);
        btnList.setLayoutParams(listParams);


        TextView title = new TextView(this);
        title.setText("Выражение первую стопку закуси симкой не актуально с приложением ContacHider." +
                "С его помощью можно скрыть контакты на определённое время из телефонной книги и они вернутся в назначенный день и час");
        title.setTextSize(24);                       // sp — как в XML textSize="24sp"
        title.setTextColor(0xFF212121);              // тёмно-серый
        title.setGravity(Gravity.CENTER);            // по центру
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        titleParams.gravity = Gravity.CENTER_HORIZONTAL;   // центрирование внутри LinearLayout
        titleParams.setMargins(0, 0, 0, 24);               // отступ снизу перед кнопками
        title.setLayoutParams(titleParams);

        root.addView(title);          // добавь ПЕРВЫМ — текст окажется над кнопками
        root.addView(btnPickTime);
        root.addView(btnList);
        setContentView(root);

        btnPickTime.setOnClickListener(v -> {
            pickTimeMode = true;
            launchPicker();

        });



        btnList.setOnClickListener(v ->
                startActivity(new Intent(this, HiddenListActivity.class)));

        contactPicker = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Uri uri = result.getData().getData();
                        if (pickTimeMode) {
                            pickTimeMode = false;
                            showDatePicker(uri);
                        } else {
                            doHide(uri, System.currentTimeMillis() + TimeUnit.HOURS.toMillis(1));
                        }
                    }
                });
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (!pm.isIgnoringBatteryOptimizations(getPackageName())) {
            @SuppressLint("BatteryLife")
            Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        }

    }

    private void ensureExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (!am.canScheduleExactAlarms()) {
                startActivity(new Intent(
                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:" + getPackageName())));
            }
        }
    }

    private void launchPicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI);
        contactPicker.launch(intent);
    }

    private void showDatePicker(Uri contactUri) {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(this, (dp, year, month, day) -> {
            cal.set(year, month, day);
            // после даты спрашиваем время
            new TimePickerDialog(this, (tp, h, m) -> {
                cal.set(Calendar.HOUR_OF_DAY, h);
                cal.set(Calendar.MINUTE, m);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
                    Toast.makeText(this, "Это время уже в прошлом", Toast.LENGTH_SHORT).show();
                    return;
                }
                doHide(contactUri, cal.getTimeInMillis());
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }
    private void doHide(Uri contactUri, long hideUntil) {
        if (checkSelfPermission(Manifest.permission.WRITE_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
            pendingUri = contactUri;
            pendingHideUntil = hideUntil;
            writePermLauncher.launch(Manifest.permission.WRITE_CONTACTS);
            return;
        }

        executor.execute(() -> {
            String contactId = null;
            String displayName = null;
            try (Cursor c = getContentResolver().query(contactUri, null, null, null, null)) {
                if (c != null && c.moveToFirst()) {
                    contactId = c.getString(
                            c.getColumnIndexOrThrow(ContactsContract.Contacts._ID));
                    displayName = c.getString(
                            c.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME));
                }
            }

            if (contactId == null) {
                runOnUiThread(() -> Toast.makeText(this,
                        "Не удалось прочитать контакт", Toast.LENGTH_SHORT).show());
                return;
            }

            long duration = hideUntil - System.currentTimeMillis();
            boolean ok = ContactHider.hide(this, Long.parseLong(contactId), duration);

            if (ok) {
                scheduleUnhide(Long.parseLong(contactId), hideUntil);
            }

            String finalName = displayName;
            runOnUiThread(() -> Toast.makeText(this,
                    ok ? "Скрыт: " + finalName : "Ошибка скрытия",
                    Toast.LENGTH_SHORT).show());
        });
    }

    private void scheduleUnhide(long contactId, long hideUntil) {
        Data data = new Data.Builder()
                .putLong("contactId", contactId)
                .build();

        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(UnhideWorker.class)
                .setInitialDelay(Math.max(0, hideUntil - System.currentTimeMillis()),
                        TimeUnit.MILLISECONDS)
                .setInputData(data)
                .build();

        WorkManager.getInstance(this).enqueueUniqueWork(
                "unhide_" + contactId, ExistingWorkPolicy.REPLACE, request);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Страховка: просроченные скрытия восстанавливаем вручную,
        // если WorkManager-задача потерялась (перезагрузка, чистка батареи и т.п.)
        executor.execute(() -> {
            long now = System.currentTimeMillis();
            List<HiddenContact> all = AppDatabase.get(this).dao().allOnce();
            for (HiddenContact c : all) {
                if (c.restoreAtMillis <= now) {
                    try {
                        ContactOps.restoreContact(this, c);
                    } catch (Exception ignored) { }
                    AppDatabase.get(this).dao().deleteById(c.contactId);
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
