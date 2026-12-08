package com.finalproject.ruangwargafinal;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class BorrowHistoryActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private HistoryAdapter adapter;
    private List<Borrowing> list = new ArrayList<>();
    private ProgressBar progressBar;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_borrow_history);

        db = FirebaseFirestore.getInstance();
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        RecyclerView rv = findViewById(R.id.rvHistory);

        String uid = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "";

        adapter = new HistoryAdapter(list, this);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        // ambil hanya pinjaman milik user ini
        db.collection("borrowings")
                .whereEqualTo("userId", uid)
                .addSnapshotListener((snap, e) -> {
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
                    adapter.notifyDataSetChanged();
                    tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                });
    }
}
