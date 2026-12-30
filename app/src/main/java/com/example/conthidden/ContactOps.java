package com.example.conthidden;

import android.content.ContentProviderOperation;
import android.content.Context;
import android.database.Cursor;
import android.provider.ContactsContract;

import com.example.conthidden.db.HiddenContact;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

public final class ContactOps {

    /** Простая копилка результата чтения контакта */
    public static class ContactData {
        public final String name;
        public final List<String> phones;

        public ContactData(String name, List<String> phones) {
            this.name = name;
            this.phones = phones;
        }
    }

    private ContactOps() {}

    /** Вычитать контакт из системной книги перед удалением */
    public static ContactData readContact(Context context, long contactId) {
        String name = null;

        Cursor c = context.getContentResolver().query(
                ContactsContract.Contacts.CONTENT_URI,
                new String[]{ContactsContract.Contacts.DISPLAY_NAME},
                ContactsContract.Contacts._ID + "=?",
                new String[]{String.valueOf(contactId)},
                null);
        if (c != null) {
            try {
                if (c.moveToFirst()) name = c.getString(0);
            } finally {
                c.close();
            }
        }

        List<String> phones = new ArrayList<>();
        Cursor pc = context.getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER},
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID + "=?",
                new String[]{String.valueOf(contactId)},
                null);
        if (pc != null) {
            try {
                while (pc.moveToNext()) {
                    String number = pc.getString(0);
                    if (number != null) phones.add(number);
                }
            } finally {
                pc.close();
            }
        }

        if ((name != null && !name.isEmpty()) || !phones.isEmpty()) {
            return new ContactData(name == null ? "" : name, phones);
        }
        return null;
    }

    /** Удалить контакт целиком (со всеми raw-контактами) */
    public static void deleteContact(Context context, long contactId) {
        context.getContentResolver().delete(
                ContactsContract.RawContacts.CONTENT_URI,
                ContactsContract.RawContacts.CONTACT_ID + "=?",
                new String[]{String.valueOf(contactId)});
    }

    /** Вставить контакт заново как локальный (без аккаунта Google) */
    public static void restoreContact(Context context, HiddenContact contact)
            throws Exception {

        ArrayList<ContentProviderOperation> ops = new ArrayList<>();

        ops.add(ContentProviderOperation
                .newInsert(ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                .build());

        ops.add(ContentProviderOperation
                .newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                .withValue(ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME,
                        contact.displayName)
                .build());

        JSONArray arr = new JSONArray(contact.phonesJson);
        for (int i = 0; i < arr.length(); i++) {
            ops.add(ContentProviderOperation
                    .newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER,
                            arr.getString(i))
                    .withValue(ContactsContract.CommonDataKinds.Phone.TYPE,
                            ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                    .build());
        }

        context.getContentResolver()
                .applyBatch(ContactsContract.AUTHORITY, ops);
    }
}
