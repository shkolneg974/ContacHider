package com.example.conthidden.db;


import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface HiddenContactDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(HiddenContact contact);

    @Query("SELECT * FROM hidden_contacts WHERE contactId = :id")
    HiddenContact getById(long id);

    @Query("SELECT contactId, displayName, restoreAtMillis FROM hidden_contacts ORDER BY displayName")
    List<HiddenContactName> namesOnly();


    @Query("DELETE FROM hidden_contacts WHERE contactId = :id")
    void deleteById(long id);

    @Query("SELECT * FROM hidden_contacts")
    List<HiddenContact> allOnce();
}
