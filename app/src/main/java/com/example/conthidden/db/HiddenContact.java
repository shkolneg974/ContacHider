package com.example.conthidden.db;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "hidden_contacts")
public class HiddenContact {
    @PrimaryKey
    public long contactId;        // ContactsContract.Contacts._ID
    public String displayName;
    public String phonesJson;     // JSON: ["+79001234567", ...]
    public long hiddenAtMillis;
    public long restoreAtMillis;
}
