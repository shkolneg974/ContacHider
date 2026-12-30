package com.example.conthidden;


import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.conthidden.db.HiddenContactName;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HiddenAdapter extends RecyclerView.Adapter<HiddenAdapter.VH> {

    private final List<HiddenContactName> items = new ArrayList<>();
    private static final SimpleDateFormat FMT =
            new SimpleDateFormat("HH:mm", Locale.getDefault());

    public void setItems(List<HiddenContactName> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_hidden_name, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        HiddenContactName c = items.get(pos);
        String label = (c.displayName == null || c.displayName.isEmpty())
                ? "Без имени" : c.displayName;
        h.tvName.setText(label);

        long diff = c.restoreAtMillis - System.currentTimeMillis();
        if (diff <= 0) {
            h.tvUntil.setText("восстанавливается…");
        } else {
            long mins = diff / 60000;
            h.tvUntil.setText(mins >= 60
                    ? (mins / 60) + " ч " + (mins % 60) + " мин"
                    : mins + " мин");
        }
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvName, tvUntil;
        VH(View v) {
            super(v);
            tvName = v.findViewById(R.id.tvName);
            tvUntil = v.findViewById(R.id.tvUntil);
        }
    }
}

