package com.finalproject.ruangwargafinal;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.Holder> {

    private final List<Borrowing> list;
    private final Context ctx;

    public HistoryAdapter(List<Borrowing> list, Context ctx) {
        this.list = list;
        this.ctx = ctx;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_borrowing, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int pos) {
        Borrowing b = list.get(pos);
        h.tvName.setText(b.assetName);
        h.tvInfo.setText(b.duration + " • " + (b.purpose != null ? b.purpose : ""));

        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault());
        h.tvDate.setText(b.createdAt != null ? sdf.format(b.createdAt) : "-");

        int bg;
        String label;
        switch (b.status != null ? b.status : "pending") {
            case "approved": bg = R.drawable.bg_status_green; label = "Approved"; break;
            case "rejected": bg = R.drawable.bg_status_red; label = "Rejected"; break;
            case "returned": bg = R.drawable.bg_status_blue; label = "Returned"; break;
            default: bg = R.drawable.bg_status_yellow; label = "Pending";
        }
        h.tvStatus.setText(label);
        h.tvStatus.setBackgroundResource(bg);

        // tombol Return hanya muncul kalau statusnya approved
        boolean canReturn = "approved".equals(b.status);
        h.btnReturn.setVisibility(canReturn ? View.VISIBLE : View.GONE);
        h.btnReturn.setOnClickListener(v -> returnAsset(b));
    }

    private void returnAsset(Borrowing b) {
        Map<String, Object> update = new HashMap<>();
        update.put("status", "returned");
        update.put("returnedAt", new java.util.Date());

        FirebaseFirestore.getInstance().collection("borrowings").document(b.id).update(update)
                .addOnSuccessListener(u -> {
                    FirebaseFirestore.getInstance().collection("assets")
                            .document(b.assetId).update("status", "available");
                    Toast.makeText(ctx, "✅ " + b.assetName + " returned!", Toast.LENGTH_LONG).show();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(ctx, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView tvName, tvStatus, tvInfo, tvDate;
        final Button btnReturn;

        Holder(View v) {
            super(v);
            tvName = v.findViewById(R.id.tvName);
            tvStatus = v.findViewById(R.id.tvStatus);
            tvInfo = v.findViewById(R.id.tvInfo);
            tvDate = v.findViewById(R.id.tvDate);
            btnReturn = v.findViewById(R.id.btnReturn);
        }
    }
}
