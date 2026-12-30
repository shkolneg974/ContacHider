package com.example.conthidden.db;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class HiddenContactName {
    @NonNull
    public long contactId;
    @Nullable
    public String displayName;
    public long restoreAtMillis;
}

