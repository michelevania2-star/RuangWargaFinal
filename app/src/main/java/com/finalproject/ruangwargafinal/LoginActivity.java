package com.finalproject.ruangwargafinal;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;

public class LoginActivity extends AppCompatActivity {

    private static final String PREFS = "ruangwarga_prefs";
    private static final String KEY_EMAIL = "saved_email";

    private TextInputEditText etEmail, etPassword;
    private CheckBox cbIngat;
    private Button btnLogin;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        auth = FirebaseAuth.getInstance();
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        cbIngat = findViewById(R.id.cbIngat);
        btnLogin = findViewById(R.id.btnLogin);
        TextView tvForgot = findViewById(R.id.tvForgot);
        TextView tvKeRegister = findViewById(R.id.tvKeRegister);

        // restore saved email
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String saved = prefs.getString(KEY_EMAIL, null);
        if (saved != null) {
            etEmail.setText(saved);
            cbIngat.setChecked(true);
        }

        btnLogin.setOnClickListener(v -> login());
        tvForgot.setOnClickListener(v -> resetPassword());
        tvKeRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void login() {
        String email = etEmail.getText().toString().trim();
        String pass = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Email required");
            etEmail.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(pass)) {
            etPassword.setError("Password required");
            etPassword.requestFocus();
            return;
        }

        btnLogin.setEnabled(false);
        auth.signInWithEmailAndPassword(email, pass)
                .addOnCompleteListener(this, task -> {
                    btnLogin.setEnabled(true);
                    if (!task.isSuccessful()) {
                        Toast.makeText(this, "Login failed: " + msg(task.getException()),
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    SharedPreferences.Editor ed =
                            getSharedPreferences(PREFS, MODE_PRIVATE).edit();
                    if (cbIngat.isChecked()) ed.putString(KEY_EMAIL, email);
                    else ed.remove(KEY_EMAIL);
                    ed.apply();

                    startActivity(new Intent(this, MainActivity.class));
                    finish();
                });
    }

    private void resetPassword() {
        String email = etEmail.getText().toString().trim();
        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Fill email first");
            etEmail.requestFocus();
            return;
        }
        auth.sendPasswordResetEmail(email)
                .addOnCompleteListener(t -> Toast.makeText(this,
                        t.isSuccessful()
                                ? "Reset link sent to " + email
                                : "Failed: " + msg(t.getException()),
                        Toast.LENGTH_LONG).show());
    }

    private String msg(Exception e) {
        return e == null ? "unknown error" : String.valueOf(e.getMessage());
    }
}
