package com.example.tabunganku;

import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.NumberFormat;
import java.util.Locale;

public class RiwayatActivity extends AppCompatActivity {

    TextView tvJumlahTransaksi;
    Spinner spFilterTransaksi;
    LinearLayout containerRiwayat;
    TextView navBeranda, navProfil;

    DatabaseHelper databaseHelper;

    private final int WARNA_SAGE = Color.rgb(111, 138, 114);
    private final int WARNA_TERRACOTTA = Color.rgb(184, 111, 82);
    private final int WARNA_TEKS = Color.rgb(65, 54, 46);
    private final int WARNA_KARTU = Color.rgb(255, 252, 247);

    String[] jenisTransaksi = {
            "Pemasukan",
            "Pengeluaran"
    };

    String[] kategoriTransaksi = {
            "Gaji",
            "Uang Saku",
            "Hadiah",
            "Makanan",
            "Transportasi",
            "Belanja",
            "Pendidikan",
            "Hiburan",
            "Lainnya"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_riwayat);

        tvJumlahTransaksi = findViewById(R.id.tvJumlahTransaksi);
        spFilterTransaksi = findViewById(R.id.spFilterTransaksi);
        containerRiwayat = findViewById(R.id.containerRiwayat);
        navBeranda = findViewById(R.id.navBeranda);
        navProfil = findViewById(R.id.navProfil);

        databaseHelper = new DatabaseHelper(this);

        String[] pilihanFilter = {
                "Semua Transaksi",
                "Pemasukan",
                "Pengeluaran"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                pilihanFilter
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spFilterTransaksi.setAdapter(adapter);

        spFilterTransaksi.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {
                        tampilkanRiwayat();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                }
        );

        navBeranda.setOnClickListener(v -> {
            Intent intent = new Intent(
                    RiwayatActivity.this,
                    HomeActivity.class
            );

            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        });

        navProfil.setOnClickListener(v -> {
            Intent intent = new Intent(
                    RiwayatActivity.this,
                    ProfilActivity.class
            );

            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (databaseHelper != null
                && spFilterTransaksi != null) {
            tampilkanRiwayat();
        }
    }

    // Menampilkan riwayat transaksi
    private void tampilkanRiwayat() {

        String filter = spFilterTransaksi.getSelectedItem() == null
                ? "Semua Transaksi"
                : spFilterTransaksi.getSelectedItem().toString();

        containerRiwayat.removeAllViews();

        int jumlah = databaseHelper.getJumlahTransaksi(filter);
        tvJumlahTransaksi.setText("Jumlah transaksi: " + jumlah);

        Cursor cursor = databaseHelper.getTransaksi(filter);

        try {
            if (cursor.moveToFirst()) {

                do {
                    int id = cursor.getInt(
                            cursor.getColumnIndexOrThrow("id"));

                    String jenis = cursor.getString(
                            cursor.getColumnIndexOrThrow("jenis"));

                    double nominal = cursor.getDouble(
                            cursor.getColumnIndexOrThrow("nominal"));

                    String kategori = cursor.getString(
                            cursor.getColumnIndexOrThrow("kategori"));

                    String tanggal = cursor.getString(
                            cursor.getColumnIndexOrThrow("tanggal"));

                    String catatan = cursor.getString(
                            cursor.getColumnIndexOrThrow("catatan"));

                    tambahItemRiwayat(
                            id, jenis, nominal,
                            kategori, tanggal, catatan);

                } while (cursor.moveToNext());

            } else {
                TextView kosong = new TextView(this);
                kosong.setText("Belum ada transaksi.");
                kosong.setTextSize(15);
                kosong.setTextColor(WARNA_TEKS);
                kosong.setGravity(Gravity.CENTER);
                kosong.setPadding(24, 40, 24, 40);

                containerRiwayat.addView(kosong);
            }

        } finally {
            cursor.close();
        }
    }

    // Membuat kartu transaksi
    private void tambahItemRiwayat(
            int id,
            String jenis,
            double nominal,
            String kategori,
            String tanggal,
            String catatan) {

        LinearLayout kartu = new LinearLayout(this);
        kartu.setOrientation(LinearLayout.VERTICAL);

        // Jarak teks dari garis tepi kartu
        kartu.setPadding(28, 24, 28, 24);

        kartu.setBackground(buatBackgroundKartu());

        LinearLayout.LayoutParams paramsKartu =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        // Jarak antarkartu
        paramsKartu.setMargins(4, 4, 4, 20);
        kartu.setLayoutParams(paramsKartu);

        // Jenis transaksi
        TextView tvJenis = new TextView(this);
        tvJenis.setText(jenis);
        tvJenis.setTextSize(16);
        tvJenis.setTextColor(WARNA_TEKS);
        tvJenis.setTypeface(null, Typeface.BOLD);

        // Nominal transaksi
        TextView tvNominal = new TextView(this);

        String tanda = jenis.equals("Pemasukan")
                ? "+ "
                : "- ";

        tvNominal.setText(tanda + formatRupiah(nominal));
        tvNominal.setTextSize(20);
        tvNominal.setTypeface(null, Typeface.BOLD);

        int warnaNominal = jenis.equals("Pemasukan")
                ? WARNA_SAGE
                : WARNA_TERRACOTTA;

        tvNominal.setTextColor(warnaNominal);

        LinearLayout.LayoutParams paramsNominal =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        paramsNominal.setMargins(0, 8, 0, 10);
        tvNominal.setLayoutParams(paramsNominal);

        // Detail transaksi
        TextView tvDetail = new TextView(this);

        String detail = kategori + "  •  " + tanggal;

        if (catatan != null && !catatan.trim().isEmpty()) {
            detail += "\n" + catatan;
        }

        tvDetail.setText(detail);
        tvDetail.setTextSize(14);
        tvDetail.setTextColor(Color.rgb(115, 104, 94));
        tvDetail.setLineSpacing(4, 1.0f);

        LinearLayout.LayoutParams paramsDetail =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        paramsDetail.setMargins(0, 0, 0, 16);
        tvDetail.setLayoutParams(paramsDetail);

        // Baris tombol Edit dan Hapus
        LinearLayout barisTombol = new LinearLayout(this);
        barisTombol.setOrientation(LinearLayout.HORIZONTAL);
        barisTombol.setGravity(Gravity.CENTER_VERTICAL);

        Button btnEdit = new Button(this);
        btnEdit.setText("Edit");
        btnEdit.setTextColor(Color.WHITE);
        btnEdit.setTextSize(13);
        btnEdit.setAllCaps(false);
        btnEdit.setMinHeight(44);
        btnEdit.setMinimumHeight(44);
        btnEdit.setPadding(8, 4, 8, 4);
        btnEdit.setBackground(
                buatBackgroundTombol(WARNA_SAGE));

        Button btnHapus = new Button(this);
        btnHapus.setText("Hapus");
        btnHapus.setTextColor(Color.WHITE);
        btnHapus.setTextSize(13);
        btnHapus.setAllCaps(false);
        btnHapus.setMinHeight(44);
        btnHapus.setMinimumHeight(44);
        btnHapus.setPadding(8, 4, 8, 4);
        btnHapus.setBackground(
                buatBackgroundTombol(WARNA_TERRACOTTA));

        LinearLayout.LayoutParams paramsEdit =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                );

        LinearLayout.LayoutParams paramsHapus =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                );

        paramsEdit.setMargins(0, 0, 6, 0);
        paramsHapus.setMargins(6, 0, 0, 0);

        btnEdit.setLayoutParams(paramsEdit);
        btnHapus.setLayoutParams(paramsHapus);

        // Aksi Edit
        btnEdit.setOnClickListener(v ->
                tampilkanDialogEdit(
                        id, jenis, nominal,
                        kategori, tanggal, catatan));

        // Aksi Hapus
        btnHapus.setOnClickListener(v ->
                new AlertDialog.Builder(RiwayatActivity.this)
                        .setTitle("Hapus Transaksi")
                        .setMessage(
                                "Apakah kamu yakin ingin menghapus transaksi ini?")
                        .setNegativeButton("Batal", (dialog, which) ->
                                dialog.dismiss())
                        .setPositiveButton("Hapus", (dialog, which) -> {

                            boolean berhasil =
                                    databaseHelper.hapusTransaksi(id);

                            if (berhasil) {
                                Toast.makeText(
                                        this,
                                        "Transaksi berhasil dihapus",
                                        Toast.LENGTH_SHORT
                                ).show();

                                tampilkanRiwayat();

                            } else {
                                Toast.makeText(
                                        this,
                                        "Transaksi gagal dihapus",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        })
                        .show());

        barisTombol.addView(btnEdit);
        barisTombol.addView(btnHapus);

        kartu.addView(tvJenis);
        kartu.addView(tvNominal);
        kartu.addView(tvDetail);
        kartu.addView(barisTombol);

        containerRiwayat.addView(kartu);
    }

    // Background kartu dengan sudut membulat
    private GradientDrawable buatBackgroundKartu() {

        GradientDrawable background = new GradientDrawable();
        background.setColor(WARNA_KARTU);
        background.setCornerRadius(20f);
        background.setStroke(
                1,
                Color.rgb(232, 224, 213)
        );

        return background;
    }

    // Background tombol
    private GradientDrawable buatBackgroundTombol(int warna) {

        GradientDrawable background = new GradientDrawable();
        background.setColor(warna);
        background.setCornerRadius(14f);

        return background;
    }

    // Form edit transaksi
    private void tampilkanDialogEdit(
            int id,
            String jenisLama,
            double nominalLama,
            String kategoriLama,
            String tanggalLama,
            String catatanLama) {

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(48, 16, 48, 8);

        Spinner spJenis = new Spinner(this);

        ArrayAdapter<String> adapterJenis = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                jenisTransaksi);

        adapterJenis.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        spJenis.setAdapter(adapterJenis);
        spJenis.setSelection(
                jenisLama.equals("Pengeluaran") ? 1 : 0);

        Spinner spKategori = new Spinner(this);

        ArrayAdapter<String> adapterKategori = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                kategoriTransaksi);

        adapterKategori.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        spKategori.setAdapter(adapterKategori);

        int posisiKategori = 0;

        for (int i = 0; i < kategoriTransaksi.length; i++) {
            if (kategoriTransaksi[i].equals(kategoriLama)) {
                posisiKategori = i;
                break;
            }
        }

        spKategori.setSelection(posisiKategori);

        EditText etNominal = buatInput(
                "Nominal transaksi",
                InputType.TYPE_CLASS_NUMBER
                        | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        etNominal.setText(
                nominalLama == (long) nominalLama
                        ? String.valueOf((long) nominalLama)
                        : String.valueOf(nominalLama));

        EditText etTanggal = buatInput(
                "Tanggal (yyyy-MM-dd)",
                InputType.TYPE_CLASS_TEXT);

        etTanggal.setText(tanggalLama);

        EditText etCatatan = buatInput(
                "Catatan (opsional)",
                InputType.TYPE_CLASS_TEXT);

        etCatatan.setText(
                catatanLama == null ? "" : catatanLama);

        form.addView(labelForm("Jenis Transaksi"));
        form.addView(spJenis);

        form.addView(labelForm("Nominal"));
        form.addView(etNominal);

        form.addView(labelForm("Kategori"));
        form.addView(spKategori);

        form.addView(labelForm("Tanggal"));
        form.addView(etTanggal);

        form.addView(labelForm("Catatan"));
        form.addView(etCatatan);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Edit Transaksi")
                .setView(form)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", null)
                .create();

        dialog.setOnShowListener(ignored ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(v -> {

                            String nominalText =
                                    etNominal.getText().toString().trim();

                            String tanggal =
                                    etTanggal.getText().toString().trim();

                            String catatan =
                                    etCatatan.getText().toString().trim();

                            if (nominalText.isEmpty()) {
                                etNominal.setError(
                                        "Nominal wajib diisi");
                                return;
                            }

                            double nominal;

                            try {
                                nominal = Double.parseDouble(nominalText);
                            } catch (NumberFormatException e) {
                                etNominal.setError(
                                        "Nominal tidak valid");
                                return;
                            }

                            if (Double.isNaN(nominal)
                                    || Double.isInfinite(nominal)
                                    || nominal <= 0) {
                                etNominal.setError(
                                        "Nominal harus lebih dari 0");
                                return;
                            }

                            if (!tanggal.matches(
                                    "\\d{4}-\\d{2}-\\d{2}")) {
                                etTanggal.setError(
                                        "Gunakan format yyyy-MM-dd");
                                return;
                            }

                            String jenis =
                                    spJenis.getSelectedItem().toString();

                            String kategori =
                                    spKategori.getSelectedItem().toString();

                            boolean berhasil =
                                    databaseHelper.updateTransaksi(
                                            id,
                                            jenis,
                                            nominal,
                                            kategori,
                                            tanggal,
                                            catatan);

                            if (berhasil) {
                                Toast.makeText(
                                        this,
                                        "Transaksi berhasil diperbarui",
                                        Toast.LENGTH_SHORT
                                ).show();

                                dialog.dismiss();
                                tampilkanRiwayat();

                            } else {
                                Toast.makeText(
                                        this,
                                        "Transaksi gagal diperbarui",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        }));

        dialog.show();
    }

    // Membuat input formulir
    private EditText buatInput(String hint, int inputType) {

        EditText input = new EditText(this);
        input.setHint(hint);
        input.setInputType(inputType);
        input.setSingleLine(true);

        return input;
    }

    // Label formulir
    private TextView labelForm(String teks) {

        TextView label = new TextView(this);
        label.setText(teks);
        label.setTextSize(14);
        label.setPadding(0, 12, 0, 0);

        return label;
    }

    // Format Rupiah
    private String formatRupiah(double nominal) {

        NumberFormat format = NumberFormat.getCurrencyInstance(
                new Locale("id", "ID"));

        format.setMaximumFractionDigits(0);
        format.setMinimumFractionDigits(0);

        return format.format(nominal);
    }
}
