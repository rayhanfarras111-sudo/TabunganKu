package com.example.tabunganku;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class ProfilActivity extends AppCompatActivity {

    TextView tvNamaProfil, tvUsernameProfil;
    EditText etNamaProfil, etUsernameProfil;
    Button btnSimpanProfil, btnKeluar, btnKembali;

    DatabaseHelper databaseHelper;
    SharedPreferences preferences;

    String usernameLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profil);

        tvNamaProfil = findViewById(R.id.tvNamaProfil);
        tvUsernameProfil = findViewById(R.id.tvUsernameProfil);
        etNamaProfil = findViewById(R.id.etNamaProfil);
        etUsernameProfil = findViewById(R.id.etUsernameProfil);
        btnSimpanProfil = findViewById(R.id.btnSimpanProfil);
        btnKeluar = findViewById(R.id.btnKeluar);
        btnKembali = findViewById(R.id.btnKembali);

        databaseHelper = new DatabaseHelper(this);

        preferences = getSharedPreferences(
                "ProfilTabunganKu",
                MODE_PRIVATE
        );

        usernameLogin = preferences.getString(
                "username_login",
                ""
        );

        // Username tidak dapat diubah melalui halaman Profil
        etUsernameProfil.setEnabled(false);

        tampilkanProfil();

        // Tombol kembali ke Beranda
        btnKembali.setOnClickListener(v -> {
            Intent intent = new Intent(
                    ProfilActivity.this,
                    HomeActivity.class
            );

            startActivity(intent);
            finish();
        });

        // Tombol Simpan Perubahan
        btnSimpanProfil.setOnClickListener(v -> {
            String namaBaru = etNamaProfil
                    .getText()
                    .toString()
                    .trim();

            if (namaBaru.isEmpty()) {
                etNamaProfil.setError(
                        "Nama tidak boleh kosong"
                );
                etNamaProfil.requestFocus();
                return;
            }

            boolean berhasil = databaseHelper.updateNamaAkun(
                    usernameLogin,
                    namaBaru
            );

            if (berhasil) {
                Toast.makeText(
                        ProfilActivity.this,
                        "Profil berhasil diperbarui",
                        Toast.LENGTH_SHORT
                ).show();

                tampilkanProfil();

            } else {
                Toast.makeText(
                        ProfilActivity.this,
                        "Profil gagal diperbarui",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        // Tombol Keluar dari Akun
        btnKeluar.setOnClickListener(v -> {
            preferences.edit()
                    .remove("username_login")
                    .apply();

            Intent intent = new Intent(
                    ProfilActivity.this,
                    MainActivity.class
            );

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
            finish();
        });
    }

    // Menampilkan informasi profil pengguna
    private void tampilkanProfil() {
        if (usernameLogin.isEmpty()) {
            tvNamaProfil.setText("Nama Pengguna");
            tvUsernameProfil.setText("@username");
            etNamaProfil.setText("");
            etUsernameProfil.setText("");
            return;
        }

        String nama = databaseHelper.getNamaAkun(
                usernameLogin
        );

        if (nama == null || nama.isEmpty()) {
            nama = "Nama Pengguna";
        }

        tvNamaProfil.setText(nama);
        tvUsernameProfil.setText("@" + usernameLogin);

        etNamaProfil.setText(nama);
        etUsernameProfil.setText(usernameLogin);
    }
}
