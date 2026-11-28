package com.example.tabunganku;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class RegisterActivity extends AppCompatActivity {

    EditText etNama, etUsername, etPassword, etKonfirmasiPassword;
    Button btnDaftar;
    TextView tvKembaliLogin;

    DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etNama = findViewById(R.id.etNama);
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        etKonfirmasiPassword = findViewById(R.id.etKonfirmasiPassword);
        btnDaftar = findViewById(R.id.btnDaftar);
        tvKembaliLogin = findViewById(R.id.tvKembaliLogin);

        databaseHelper = new DatabaseHelper(this);

        btnDaftar.setOnClickListener(v -> {
            String nama = etNama.getText().toString().trim();
            String username = etUsername.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            String konfirmasi =
                    etKonfirmasiPassword.getText().toString().trim();

            if (nama.isEmpty() || username.isEmpty()
                    || password.isEmpty() || konfirmasi.isEmpty()) {

                Toast.makeText(this,
                        "Semua kolom harus diisi",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (!password.equals(konfirmasi)) {
                Toast.makeText(this,
                        "Password dan konfirmasi tidak cocok",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (databaseHelper.usernameTerdaftar(username)) {
                Toast.makeText(this,
                        "Username sudah digunakan",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            boolean berhasil =
                    databaseHelper.tambahAkun(nama, username, password);

            if (berhasil) {
                Toast.makeText(this,
                        "Pendaftaran berhasil! Silakan login.",
                        Toast.LENGTH_SHORT).show();

                Intent intent = new Intent(
                        RegisterActivity.this, MainActivity.class);

                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);

                startActivity(intent);
                finish();
            } else {
                Toast.makeText(this,
                        "Pendaftaran gagal. Coba lagi.",
                        Toast.LENGTH_SHORT).show();
            }
        });

        tvKembaliLogin.setOnClickListener(v -> finish());
    }
}
