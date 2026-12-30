package com.example.conthidden;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.conthidden.db.AppDatabase;
import com.example.conthidden.db.HiddenContactName;

import java.util.List;
import java.util.concurrent.Executors;

public class HiddenListActivity extends AppCompatActivity {

    private HiddenAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hidden_list);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());


        RecyclerView rv = findViewById(R.id.rvHidden);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HiddenAdapter();
        rv.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        // Room запрещает запросы в main thread — читаем в фоне
        Executors.newSingleThreadExecutor().execute(() -> {
            List<HiddenContactName> items = AppDatabase.get(this).dao().namesOnly();
            runOnUiThread(() -> adapter.setItems(items));
        });
    }

}
