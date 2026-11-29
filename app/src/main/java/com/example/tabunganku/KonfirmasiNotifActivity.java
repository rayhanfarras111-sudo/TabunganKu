package com.example.tabunganku;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Layar konfirmasi: muncul saat pengguna mengetuk notifikasi usulan.
 * Pengguna memeriksa nominal, memilih kategori, lalu menyimpan.
 */
@SuppressLint({"SetTextI18n", "HardcodedText"})
public class KonfirmasiNotifActivity extends Activity {

    public static final String EXTRA_TIPE = "tipe";
    public static final String EXTRA_NOMINAL = "nominal";
    public static final String EXTRA_KET = "ket";

    private String tipe;
    private EditText inputNominal;
    private EditText inputCatatan;
    private Spinner spinnerKategori;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!new Session(this).isLoggedIn()) {

            Toast.makeText(
                    this,
                    "Masuk dulu ke TabunganKu.",
                    Toast.LENGTH_LONG
            ).show();

            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        Intent intent = getIntent();
        tipe = intent.getStringExtra(EXTRA_TIPE);
        long nominal = intent.getLongExtra(EXTRA_NOMINAL, 0);
        String ket = intent.getStringExtra(EXTRA_KET);

        if (tipe == null || nominal <= 0) {
            finish();
            return;
        }

        buatTampilan(nominal, ket == null ? "" : ket);
    }

    private int dp(int nilai) {
        return (int) (nilai * getResources().getDisplayMetrics().density);
    }

    private void buatTampilan(long nominal, String ket) {

        boolean masuk = Transaksi.MASUK.equals(tipe);

        ScrollView scroll = new ScrollView(this);

        LinearLayout halaman = new LinearLayout(this);
        halaman.setOrientation(LinearLayout.VERTICAL);
        halaman.setPadding(dp(20), dp(24), dp(20), dp(24));
        halaman.setBackgroundColor(0xFFF5F8FC);
        scroll.addView(halaman);

        TextView judul = new TextView(this);
        judul.setText(masuk ? "Simpan Pemasukan?" : "Simpan Pengeluaran?");
        judul.setTextSize(22);
        judul.setTextColor(0xFF172B4D);
        judul.setTypeface(null, Typeface.BOLD);
        halaman.addView(judul);

        TextView info = new TextView(this);
        info.setText("Terdeteksi dari notifikasi bank. Periksa dulu sebelum menyimpan.");
        info.setTextSize(14);
        info.setTextColor(0xFF667085);
        info.setPadding(0, dp(6), 0, dp(18));
        halaman.addView(info);

        tambahLabel(halaman, "Nominal");
        inputNominal = new EditText(this);
        inputNominal.setInputType(InputType.TYPE_CLASS_NUMBER);
        inputNominal.setSingleLine(true);
        inputNominal.setText(String.valueOf(nominal));
        halaman.addView(inputNominal);

        tambahLabel(halaman, "Kategori");
        spinnerKategori = new Spinner(this);
        spinnerKategori.setAdapter(new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                Kategori.daftar(tipe)
        ));
        halaman.addView(spinnerKategori);

        tambahLabel(halaman, "Catatan");
        inputCatatan = new EditText(this);
        inputCatatan.setText(ket);
        halaman.addView(inputCatatan);

        Button simpan = new Button(this);
        simpan.setText("Simpan");
        simpan.setAllCaps(false);
        simpan.setOnClickListener(v -> simpan());

        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        p1.topMargin = dp(24);
        halaman.addView(simpan, p1);

        Button batal = new Button(this);
        batal.setText("Batal");
        batal.setAllCaps(false);
        batal.setOnClickListener(v -> finish());
        halaman.addView(batal);

        setContentView(scroll);
    }

    private void tambahLabel(LinearLayout parent, String teks) {
        TextView label = new TextView(this);
        label.setText(teks);
        label.setTextSize(13);
        label.setTextColor(0xFF667085);
        label.setPadding(0, dp(14), 0, dp(2));
        parent.addView(label);
    }

    private void simpan() {

        long nominal;

        try {
            nominal = Long.parseLong(inputNominal.getText().toString().trim());
        } catch (NumberFormatException e) {
            inputNominal.setError("Nominal tidak valid");
            return;
        }

        if (nominal <= 0) {
            inputNominal.setError("Nominal harus lebih dari nol");
            return;
        }

        long userId = new Session(this).getUserId();

        if (userId <= 0) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        Transaksi t = new Transaksi();
        t.userId = userId;
        t.tipe = tipe;
        t.nominal = nominal;
        t.kategori = spinnerKategori.getSelectedItem().toString();
        t.detail = "Dari notifikasi bank";
        t.catatan = inputCatatan.getText().toString().trim();
        t.waktu = System.currentTimeMillis();

        long id = DatabaseHelper.get(this).tambahTransaksi(t);

        if (id > 0) {
            Toast.makeText(
                    this,
                    "Tersimpan: " + Format.rupiah(nominal),
                    Toast.LENGTH_LONG
            ).show();
            finish();
        } else {
            Toast.makeText(
                    this,
                    "Gagal menyimpan transaksi.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}
