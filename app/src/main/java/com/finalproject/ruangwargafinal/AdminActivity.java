package com.finalproject.ruangwargafinal;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private AdminAdapter adapter;
    private List<Borrowing> list = new ArrayList<>();
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private boolean showPending = true; // true = pending saja, false = semua
    private final Map<String, String> userName = new HashMap<>(); // userId -> nama

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        db = FirebaseFirestore.getInstance();
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        RecyclerView rv = findViewById(R.id.rvAdmin);

        adapter = new AdminAdapter(list);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        // Toggle: Pending / All History
        Button btnPending = findViewById(R.id.btnTabPending);
        Button btnAll = findViewById(R.id.btnTabAll);

        btnPending.setOnClickListener(v -> {
            showPending = true;
            loadBorrowings();
        });
        btnAll.setOnClickListener(v -> {
            showPending = false;
            loadBorrowings();
        });

        // Tombol tambah aset baru
        findViewById(R.id.btnAddAsset).setOnClickListener(v -> showAddAssetDialog());

        loadUserNames();
        loadBorrowings();
    }

    // ===== NAMA PEMINJAM: cache userId -> nama dari collection "users" =====
    private void loadUserNames() {
        db.collection("users").addSnapshotListener((snap, e) -> {
            if (snap == null) return;
            userName.clear();
            for (var d : snap.getDocuments()) {
                for (String k : new String[]{"name", "nama", "fullName", "username", "displayName"}) {
                    String v = d.getString(k);
                    if (v != null && !v.isEmpty()) { userName.put(d.getId(), v); break; }
                }
            }
            adapter.notifyDataSetChanged(); // refresh label user yang sudah tampil
        });
    }

    private void loadBorrowings() {
        progressBar.setVisibility(View.VISIBLE);

        var query = showPending
                ? db.collection("borrowings").whereEqualTo("status", "pending")
                : db.collection("borrowings");

        query.addSnapshotListener((snap, e) -> {
            progressBar.setVisibility(View.GONE);
            if (e != null) {
                Toast.makeText(this, "Load failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                return;
            }
            list.clear();
            if (snap != null)
                for (var doc : snap.getDocuments()) {
                    Borrowing b = doc.toObject(Borrowing.class);
                    if (b != null) { b.id = doc.getId(); list.add(b); }
                }

            // sort manual: terbaru di atas (tanpa index Firestore)
            list.sort((a, b) -> {
                long ta = a.createdAt != null ? a.createdAt.getTime() : 0;
                long tb = b.createdAt != null ? b.createdAt.getTime() : 0;
                return Long.compare(tb, ta);
            });

            adapter.notifyDataSetChanged();
            tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void decide(Borrowing b, boolean approved) {
        String newStatus = approved ? "approved" : "rejected";
        Map<String, Object> update = new HashMap<>();
        update.put("status", newStatus);

        db.collection("borrowings").document(b.id).update(update)
                .addOnSuccessListener(unused -> {
                    if (!approved) {
                        db.collection("assets").document(b.assetId)
                                .update("status", "available");
                    }
                    Toast.makeText(this,
                            (approved ? "✅ Approved: " : "❌ Rejected: ") + b.assetName,
                            Toast.LENGTH_LONG).show();
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    // ===== TAMBAH ASET BARU (dialog tanpa layout XML) =====
    private void showAddAssetDialog() {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(48, 24, 48, 8);

        EditText etName = new EditText(this); etName.setHint("Nama aset");
        EditText etCat  = new EditText(this); etCat.setHint("Kategori");
        EditText etDesc = new EditText(this); etDesc.setHint("Deskripsi");
        ll.addView(etName); ll.addView(etCat); ll.addView(etDesc);

        new AlertDialog.Builder(this)
                .setTitle("Tambah Aset")
                .setView(ll)
                .setPositiveButton("Simpan", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(this, "Nama wajib diisi", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Map<String, Object> a = new HashMap<>();
                    a.put("name", name);
                    a.put("category", etCat.getText().toString().trim());
                    a.put("description", etDesc.getText().toString().trim());
                    a.put("status", "available");
                    a.put("imageUrl", "");

                    db.collection("assets").add(a)
                            .addOnSuccessListener(r -> Toast.makeText(this,
                                    "✅ Aset ditambahkan", Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e -> Toast.makeText(this,
                                    "Gagal: " + e.getMessage(), Toast.LENGTH_LONG).show());
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    // ---- Adapter ----
    private class AdminAdapter extends RecyclerView.Adapter<AdminAdapter.VH> {
        private final List<Borrowing> items;
        AdminAdapter(List<Borrowing> items) { this.items = items; }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_admin_borrowing, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            Borrowing b = items.get(pos);
            h.tvName.setText(b.assetName);
            h.tvInfo.setText(b.duration + " • " + b.purpose);
            if (b.note != null && !b.note.isEmpty())
                h.tvInfo.append("\n📝 " + b.note);

            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
            h.tvDate.setText(b.createdAt != null ? sdf.format(b.createdAt) : "-");

            // Nama peminjam (fallback ke email kalau nama tidak ketemu)
            String nm = userName.get(b.userId);
            h.tvUser.setText("User: " + (nm != null ? nm
                    : (b.userEmail != null ? b.userEmail : "-")));

            // badge status
            String status = b.status == null ? "pending" : b.status;
            h.tvStatus.setText(status.toUpperCase());
            int bg;
            switch (status) {
                case "approved": bg = R.drawable.bg_status_green; break;
                case "returned": bg = R.drawable.bg_status_blue; break;
                case "rejected": bg = R.drawable.bg_status_red; break;
                default: bg = R.drawable.bg_status_yellow; break;
            }
            h.tvStatus.setBackgroundResource(bg);

            // tombol approve/reject cuma muncul untuk pending
            boolean isPending = "pending".equals(status);
            h.btnApprove.setVisibility(isPending ? View.VISIBLE : View.GONE);
            h.btnReject.setVisibility(isPending ? View.VISIBLE : View.GONE);
            h.btnApprove.setOnClickListener(v -> decide(b, true));
            h.btnReject.setOnClickListener(v -> decide(b, false));
        }

        @Override
        public int getItemCount() { return items.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvInfo, tvDate, tvStatus, tvUser;
            Button btnApprove, btnReject;
            VH(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvName);
                tvInfo = v.findViewById(R.id.tvInfo);
                tvDate = v.findViewById(R.id.tvDate);
                tvStatus = v.findViewById(R.id.tvStatus);
                tvUser = v.findViewById(R.id.tvUser);
                btnApprove = v.findViewById(R.id.btnApprove);
                btnReject = v.findViewById(R.id.btnReject);
            }
        }
    }
}
