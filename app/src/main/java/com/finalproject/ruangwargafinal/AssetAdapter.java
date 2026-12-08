package com.finalproject.ruangwargafinal;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class AssetAdapter extends RecyclerView.Adapter<AssetAdapter.Holder> {

    public interface OnClick { void onClick(Asset asset); }

    private final List<Asset> list;
    private final OnClick listener;

    public AssetAdapter(List<Asset> list, OnClick listener) {
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_asset, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int pos) {
        Asset a = list.get(pos);
        h.tvName.setText(a.name);
        h.tvCategory.setText(a.category);
        boolean available = "available".equals(a.status);
        h.tvStatus.setText(available ? "Available" : "Borrowed");
        h.tvStatus.setBackgroundResource(
                available ? R.drawable.bg_status_green : R.drawable.bg_status_red);
        h.itemView.setOnClickListener(v -> listener.onClick(a));
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView tvName, tvCategory, tvStatus;

        Holder(View v) {
            super(v);
            tvName = v.findViewById(R.id.tvName);
            tvCategory = v.findViewById(R.id.tvCategory);
            tvStatus = v.findViewById(R.id.tvStatus);
        }
    }
}
