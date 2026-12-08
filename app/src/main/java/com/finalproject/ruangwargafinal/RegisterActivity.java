package com.finalproject.ruangwargafinal;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText etNama, etEmail, etTelepon, etAlamat, etPassword;
    private Button btnRegister;
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etNama = findViewById(R.id.etNama);
        etEmail = findViewById(R.id.etEmail);
        etTelepon = findViewById(R.id.etTelepon);
        etAlamat = findViewById(R.id.etAlamat);
        etPassword = findViewById(R.id.etPassword);
        btnRegister = findViewById(R.id.btnRegister);
        TextView tvKeLogin = findViewById(R.id.tvKeLogin);

        btnRegister.setOnClickListener(v -> register());
        tvKeLogin.setOnClickListener(v -> finish()); // back to login
    }

    private void register() {
        String nama = text(etNama);
        String email = text(etEmail);
        String telepon = text(etTelepon);
        String alamat = text(etAlamat);
        String pass = text(etPassword);

        if (TextUtils.isEmpty(nama)) { etNama.setError("Required"); return; }
        if (TextUtils.isEmpty(email)) { etEmail.setError("Required"); return; }
        if (TextUtils.isEmpty(telepon)) { etTelepon.setError("Required"); return; }
        if (TextUtils.isEmpty(alamat)) { etAlamat.setError("Required"); return; }
        if (pass.length() < 6) {
            etPassword.setError("Minimum 6 characters"); return;
        }

        btnRegister.setEnabled(false);
        auth.createUserWithEmailAndPassword(email, pass)
                .addOnCompleteListener(this, task -> {
                    if (!task.isSuccessful()) {
                        btnRegister.setEnabled(true);
                        Toast.makeText(this, "Registration failed: "
                                + msg(task.getException()), Toast.LENGTH_LONG).show();
                        return;
                    }
                    String uid = auth.getCurrentUser().getUid();
                    saveUserProfile(uid, nama, email, telepon, alamat);
                });
    }

    private void saveUserProfile(String uid, String nama, String email,
                                 String telepon, String alamat) {
        Map<String, Object> user = new HashMap<>();
        user.put("nama", nama);
        user.put("email", email);
        user.put("telepon", telepon);
        user.put("alamat", alamat);
        user.put("role", "warga"); // nanti admin diubah manual di console

        db.collection("users").document(uid).set(user)
                .addOnSuccessListener(a -> {
                    Toast.makeText(this, "Account created! Please sign in.",
                            Toast.LENGTH_LONG).show();
                    finish(); // back to LoginActivity
                })
                .addOnFailureListener(e -> {
                    btnRegister.setEnabled(true);
                    Toast.makeText(this, "Failed to save profile: "
                            + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    private String msg(Exception e) {
        return e == null ? "unknown error" : String.valueOf(e.getMessage());
    }
}
