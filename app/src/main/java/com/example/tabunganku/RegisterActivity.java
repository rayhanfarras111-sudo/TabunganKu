package com.example.tabunganku;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

/** Halaman Daftar Akun Baru. */
public class RegisterActivity extends BaseActivity {

    private EditText etNama, etUsername, etPassword, etKonfirmasi;
    private CheckBox cbSetuju;
    private TextView txtKekuatan;
    private View[] segmen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        aturInsets();

        etNama = (EditText) findViewById(R.id.et_nama);
        etUsername = (EditText) findViewById(R.id.et_username);
        etPassword = (EditText) findViewById(R.id.et_password);
        etKonfirmasi = (EditText) findViewById(R.id.et_konfirmasi);
        cbSetuju = (CheckBox) findViewById(R.id.cb_setuju);
        txtKekuatan = (TextView) findViewById(R.id.txt_kekuatan);
        segmen = new View[]{
                findViewById(R.id.seg1), findViewById(R.id.seg2),
                findViewById(R.id.seg3), findViewById(R.id.seg4)};

        pasangMata(etPassword, (ImageView) findViewById(R.id.btn_eye1));
        pasangMata(etKonfirmasi, (ImageView) findViewById(R.id.btn_eye2));

        findViewById(R.id.btn_back).setOnClickListener(tutup);
        findViewById(R.id.btn_login).setOnClickListener(tutup);

        etPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                hitungKekuatan(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        ((Button) findViewById(R.id.btn_daftar)).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prosesDaftar();
            }
        });
    }

    private final View.OnClickListener tutup = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            finish();
        }
    };

    private void hitungKekuatan(String p) {
        int skor = 0;
        if (p.length() >= 8) skor++;
        if (p.matches(".*[a-z].*") && p.matches(".*[A-Z].*")) skor++;
        if (p.matches(".*[0-9].*")) skor++;
        if (p.matches(".*[^A-Za-z0-9].*")) skor++;
        if (p.length() < 8 && skor > 1) skor = 1;
        if (p.isEmpty()) skor = 0;

        String[] nama = {"-", "Lemah", "Cukup", "Baik", "Kuat"};
        int[] warna = {0xFF64748B, 0xFFDC2626, 0xFFF59E0B, 0xFF2563EB, 0xFF16A34A};

        txtKekuatan.setText("Kekuatan: " + nama[skor]);
        txtKekuatan.setTextColor(warna[skor]);
        for (int i = 0; i < 4; i++) {
            GradientDrawable d = new GradientDrawable();
            d.setCornerRadius(dp(3));
            d.setColor(i < skor ? warna[skor] : 0xFFE2E8F0);
            segmen[i].setBackground(d);
        }
    }

    private void prosesDaftar() {
        String nama = etNama.getText().toString().trim();
        String user = etUsername.getText().toString().trim().toLowerCase();
        String pass = etPassword.getText().toString();
        String konfirmasi = etKonfirmasi.getText().toString();

        if (nama.isEmpty() || user.isEmpty() || pass.isEmpty()) {
            toast("Semua kolom wajib diisi.");
            return;
        }
        if (!user.matches("[a-z0-9_.]{3,20}")) {
            toast("Username 3-20 karakter: huruf, angka, titik atau underscore.");
            return;
        }
        if (pass.length() < 8) {
            toast("Password minimal 8 karakter.");
            return;
        }
        if (!pass.equals(konfirmasi)) {
            toast("Konfirmasi password tidak sama.");
            return;
        }
        if (!cbSetuju.isChecked()) {
            toast("Centang persetujuan Syarat & Ketentuan dulu ya.");
            return;
        }

        long id = db.daftar(nama, user, pass);
        if (id == -1) {
            toast("Username sudah dipakai, coba yang lain.");
            return;
        }
        session.login(id, user);
        toast("Akun berhasil dibuat. Selamat datang!");
        Intent i = new Intent(this, HomeActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
