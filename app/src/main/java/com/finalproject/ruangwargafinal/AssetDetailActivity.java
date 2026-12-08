package com.finalproject.ruangwargafinal;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class AssetDetailActivity extends AppCompatActivity {

    private Asset asset;
    private FirebaseFirestore db;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_asset_detail);

        db = FirebaseFirestore.getInstance();
        asset = (Asset) getIntent().getSerializableExtra("asset");

        TextView tvName = findViewById(R.id.tvName);
        TextView tvCategory = findViewById(R.id.tvCategory);
        TextView tvStatus = findViewById(R.id.tvStatus);
        TextView tvDescription = findViewById(R.id.tvDescription);
        Spinner spDuration = findViewById(R.id.spDuration);
        RadioButton rbKegiatan = findViewById(R.id.rbKegiatan);
        EditText etNote = findViewById(R.id.etNote);
        Button btnRequest = findViewById(R.id.btnRequest);
        progressBar = findViewById(R.id.progressBar);

        tvName.setText(asset.name);
        tvCategory.setText("Category: " + asset.category);
        tvDescription.setText(asset.description == null || asset.description.isEmpty()
                ? "No description" : asset.description);
        boolean available = "available".equals(asset.status);
        tvStatus.setText(available ? "Available" : "Borrowed");
        tvStatus.setBackgroundResource(
                available ? R.drawable.bg_status_green : R.drawable.bg_status_red);

        String[] durations = {"1 day", "3 days", "1 week"};
        spDuration.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, durations));

        btnRequest.setOnClickListener(v -> {
            if (!"available".equals(asset.status)) {
                Toast.makeText(this, "Asset is currently borrowed", Toast.LENGTH_SHORT).show();
                return;
            }
            String uid = FirebaseAuth.getInstance().getCurrentUser() != null
                    ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "";
            String purpose = rbKegiatan.isChecked() ? "Community activity" : "Event / celebration";

            Map<String, Object> data = new HashMap<>();
            data.put("assetId", asset.id);
            data.put("assetName", asset.name);
            data.put("userId", uid);
            data.put("duration", spDuration.getSelectedItem().toString());
            data.put("purpose", purpose);
            data.put("note", etNote.getText().toString().trim());
            data.put("status", "pending");
            data.put("createdAt", new Date());

            progressBar.setVisibility(View.VISIBLE);
            btnRequest.setEnabled(false);
            db.collection("borrowings").add(data)
                    .addOnSuccessListener(doc -> {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(this, "Request submitted! Waiting for admin approval", Toast.LENGTH_LONG).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        progressBar.setVisibility(View.GONE);
                        btnRequest.setEnabled(true);
                        Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        });
    }
}
