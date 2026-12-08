package com.finalproject.ruangwargafinal;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private AssetAdapter adapter;
    private List<Asset> allAssets = new ArrayList<>();   // data asli dari Firestore
    private List<Asset> shownAssets = new ArrayList<>(); // hasil filter yang ditampilkan
    private String filterKategori = "";

    private ProgressBar progressBar;
    private TextView tvEmpty, tvWelcome;
    private ChipGroup chipGroup;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = FirebaseFirestore.getInstance();
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvWelcome = findViewById(R.id.tvWelcome);
        RecyclerView rv = findViewById(R.id.rvAssets);
        EditText etSearch = findViewById(R.id.etSearch);
        chipGroup = findViewById(R.id.chipGroupKategori);

        String email = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getEmail() : "";
        if (email != null && email.contains("@"))
            tvWelcome.setText("Hi " + email.substring(0, email.indexOf("@")) + " 👋");

        // Tombol buka halaman riwayat pinjaman
        findViewById(R.id.btnHistory).setOnClickListener(v ->
                startActivity(new android.content.Intent(this, BorrowHistoryActivity.class)));

        // Tombol Admin: dicek dari Firestore collection "admins" (dinamis)
        View btnAdmin = findViewById(R.id.btnAdmin);
        btnAdmin.setVisibility(View.GONE);
        checkAdmin(email, btnAdmin);
        adapter = new AssetAdapter(shownAssets, asset ->
                startActivity(new android.content.Intent(this, AssetDetailActivity.class)
                        .putExtra("asset", asset)));
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { applyFilter(); }
        });

        chipGroup.setOnCheckedStateChangeListener((group, checked) -> {
            filterKategori = checked.isEmpty() ? "" :
                    ((Chip) group.findViewById(checked.get(0))).getText().toString();
            if ("All".equals(filterKategori)) filterKategori = "";
            applyFilter();
        });

        seedAssetsIfEmpty();
        loadAssets();
    }

    // ===== ADMIN DARI FIRESTORE =====
    private void checkAdmin(String email, View btnAdmin) {
        if (email == null || !email.contains("@")) return;

        db.collection("admins").document(email)
                .get()
                .addOnSuccessListener(doc -> {
                    boolean admin = doc.exists()
                            && "admin".equals(doc.getString("role"));
                    btnAdmin.setVisibility(admin ? View.VISIBLE : View.GONE);
                    if (admin) {
                        btnAdmin.setOnClickListener(v ->
                                startActivity(new android.content.Intent(this, AdminActivity.class)));
                    }
                })
                .addOnFailureListener(e -> btnAdmin.setVisibility(View.GONE));
    }

    private void loadAssets() {
        progressBar.setVisibility(View.VISIBLE);
        db.collection("assets").addSnapshotListener((snap, e) -> {
            progressBar.setVisibility(View.GONE);
            if (e != null) {
                Toast.makeText(this, "Load failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                return;
            }
            allAssets.clear();
            if (snap != null)
                for (var doc : snap.getDocuments()) {
                    Asset a = doc.toObject(Asset.class);
                    if (a != null) { a.id = doc.getId(); allAssets.add(a); }
                }

            chipGroup.removeAllViews();
            addChip("All", true);
            List<String> cats = new ArrayList<>();
            for (Asset a : allAssets)
                if (a.category != null && !cats.contains(a.category)) cats.add(a.category);
            for (String c : cats) addChip(c, false);

            applyFilter();
        });
    }

    private void addChip(String label, boolean checked) {
        Chip chip = new Chip(this);
        chip.setText(label);
        chip.setCheckable(true);
        chip.setChecked(checked);
        chip.setChipBackgroundColorResource(R.color.green);
        chip.setTextColor(getResources().getColor(R.color.white));
        chipGroup.addView(chip);
    }

    private void applyFilter() {
        String q = "";
        EditText et = findViewById(R.id.etSearch);
        if (et.getText() != null) q = et.getText().toString().toLowerCase();

        shownAssets.clear();
        for (Asset a : allAssets) {
            boolean matchKategori = filterKategori.isEmpty() || filterKategori.equals(a.category);
            boolean matchSearch = q.isEmpty()
                    || (a.name != null && a.name.toLowerCase().contains(q));
            if (matchKategori && matchSearch) shownAssets.add(a);
        }

        adapter.notifyDataSetChanged();
        tvEmpty.setVisibility(shownAssets.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // ===== Seed data awal kalau collection "assets" kosong =====
    private void seedAssetsIfEmpty() {
        db.collection("assets").limit(1).get().addOnSuccessListener(snap -> {
            if (!snap.isEmpty()) return;
            String[][] seeds = {
                    {"Proyektor Epson", "Elektronik", "Proyektor untuk pertemuan & acara balai warga"},
                    {"Mic Wireless", "Elektronik", "Set mic wireless 2 handheld"},
                    {"Tenda 4x6", "Perlengkapan", "Tenda untuk acara hajatan"},
                    {"Kursi Plastik", "Perlengkapan", "Kursi plastik (per unit)"},
                    {"Sound System", "Elektronik", "Paket speaker + amplifier"}
            };
            for (String[] s : seeds) {
                Map<String, Object> a = new HashMap<>();
                a.put("name", s[0]);
                a.put("category", s[1]);
                a.put("description", s[2]);
                a.put("status", "available");
                db.collection("assets").add(a);
            }
        });
    }

    // ---- Adapter ----
    private class AssetAdapter extends RecyclerView.Adapter<AssetAdapter.VH> {
        private final List<Asset> items;
        private final java.util.function.Consumer<Asset> onClick;

        AssetAdapter(List<Asset> items, java.util.function.Consumer<Asset> onClick) {
            this.items = items;
            this.onClick = onClick;
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_asset, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            Asset a = items.get(pos);
            h.tvName.setText(a.name);
            h.tvCategory.setText(a.category);
            String status = a.status == null ? "available" : a.status;
            h.tvStatus.setText("available".equals(status) ? "✅ Tersedia" : "⛔ Dipinjam");
            h.tvStatus.setBackgroundResource("available".equals(status)
                    ? R.drawable.bg_status_green : R.drawable.bg_status_red);
            h.itemView.setOnClickListener(v -> onClick.accept(a));
        }

        @Override public int getItemCount() { return items.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvCategory, tvStatus;
            VH(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvName);
                tvCategory = v.findViewById(R.id.tvCategory);
                tvStatus = v.findViewById(R.id.tvStatus);
            }
        }
    }
}
