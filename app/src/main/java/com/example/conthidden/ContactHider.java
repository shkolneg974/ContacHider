package com.example.conthidden;


import android.content.Context;
import android.net.Uri;

import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Data;

import com.example.conthidden.db.AppDatabase;
import com.example.conthidden.db.HiddenContact;

import org.json.JSONArray;

import java.util.concurrent.TimeUnit;

public final class ContactHider {

    private ContactHider() {}

    /**
     * Спрятать контакт на durationMillis.
     * Вызывать строго с фонового потока (Room запрещает работу с БД на main).
     *
     * @return true, если удалось сохранить и удалить.
     */
    public static boolean hide(Context context, long contactId, long durationMillis) {
        ContactOps.ContactData data = ContactOps.readContact(context, contactId);
        if (data == null) return false;

        long now = System.currentTimeMillis();

        HiddenContact stored = new HiddenContact();
        stored.contactId = contactId;
        stored.displayName = data.name;
        stored.phonesJson = new JSONArray(data.phones).toString();
        stored.hiddenAtMillis = now;
        stored.restoreAtMillis = now + durationMillis;

        AppDatabase.get(context).dao().insert(stored);
        ContactOps.deleteContact(context, contactId);

        Data input = new Data.Builder()
                .putLong("contactId", contactId)
                .build();

        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(RestoreWorker.class)
                .setInitialDelay(durationMillis, TimeUnit.MILLISECONDS)
                .setInputData(input)
                .addTag("contact_restore")
                .build();

        WorkManager.getInstance(context).enqueue(request);
        return true;
    }
}
