package com.example.tabunganku;

import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.text.NumberFormat;
import java.util.Locale;

public class HomeActivity extends AppCompatActivity {

    TextView btnTambahTransaksi;
    TextView navRiwayat, navProfil;

    TextView tvTotalSaldo;
    TextView tvTotalPemasukan;
    TextView tvTotalPengeluaran;
    TextView tvPesanTransaksiKosong;

    LinearLayout containerTransaksiTerbaru;

    DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        btnTambahTransaksi = findViewById(R.id.btnTambahTransaksi);
        navRiwayat = findViewById(R.id.navRiwayat);
        navProfil = findViewById(R.id.navProfil);

        tvTotalSaldo = findViewById(R.id.tvTotalSaldo);
        tvTotalPemasukan = findViewById(R.id.tvTotalPemasukan);
        tvTotalPengeluaran = findViewById(R.id.tvTotalPengeluaran);

        tvPesanTransaksiKosong =
                findViewById(R.id.tvPesanTransaksiKosong);

        containerTransaksiTerbaru =
                findViewById(R.id.containerTransaksiTerbaru);

        databaseHelper = new DatabaseHelper(this);

        btnTambahTransaksi.setOnClickListener(v -> {
            Intent intent = new Intent(
                    HomeActivity.this,
                    TransaksiActivity.class
            );
            startActivity(intent);
        });

        navRiwayat.setOnClickListener(v -> {
            Intent intent = new Intent(
                    HomeActivity.this,
                    RiwayatActivity.class
            );
            startActivity(intent);
        });

        navProfil.setOnClickListener(v -> {
            Intent intent = new Intent(
                    HomeActivity.this,
                    ProfilActivity.class
            );
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        perbaruiSaldo();
        tampilkanTransaksiTerbaru();
    }

    // Memperbarui ringkasan saldo
    private void perbaruiSaldo() {
        double pemasukan = databaseHelper.getTotalPemasukan();
        double pengeluaran = databaseHelper.getTotalPengeluaran();
        double saldo = pemasukan - pengeluaran;

        tvTotalPemasukan.setText(formatRupiah(pemasukan));
        tvTotalPengeluaran.setText(formatRupiah(pengeluaran));
        tvTotalSaldo.setText(formatRupiah(saldo));
    }

    // Mengambil dan menampilkan maksimal 3 transaksi terbaru
    private void tampilkanTransaksiTerbaru() {

        containerTransaksiTerbaru.removeAllViews();

        Cursor cursor = databaseHelper.getTransaksi("Semua Transaksi");

        try {
            if (cursor == null || cursor.getCount() == 0) {
                tvPesanTransaksiKosong.setVisibility(TextView.VISIBLE);
                tvPesanTransaksiKosong.setText(
                        "Catatan keuanganmu akan muncul di sini."
                );
                return;
            }

            tvPesanTransaksiKosong.setVisibility(TextView.GONE);

            int jumlahDitampilkan = 0;

            while (cursor.moveToNext() && jumlahDitampilkan < 3) {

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

                tambahItemTransaksi(
                        id, jenis, nominal, kategori, tanggal, catatan
                );

                jumlahDitampilkan++;
            }

        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    // Membuat tampilan untuk setiap transaksi
    private void tambahItemTransaksi(
            int id,
            String jenis,
            double nominal,
            String kategori,
            String tanggal,
            String catatan) {

        int warnaUtama = jenis.equalsIgnoreCase("Pemasukan")
                ? Color.rgb(76, 120, 88)
                : Color.rgb(190, 91, 67);

        String simbol = jenis.equalsIgnoreCase("Pemasukan")
                ? "+"
                : "−";

        // Kartu transaksi
        LinearLayout kartu = new LinearLayout(this);
        kartu.setOrientation(LinearLayout.HORIZONTAL);
        kartu.setGravity(Gravity.CENTER_VERTICAL);
        kartu.setPadding(dp(14), dp(14), dp(14), dp(14));

        GradientDrawable backgroundKartu = new GradientDrawable();
        backgroundKartu.setColor(Color.WHITE);
        backgroundKartu.setCornerRadius(dp(14));
        kartu.setBackground(backgroundKartu);

        LinearLayout.LayoutParams paramsKartu =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        paramsKartu.bottomMargin = dp(10);
        kartu.setLayoutParams(paramsKartu);

        // Ikon pemasukan atau pengeluaran
        TextView ikon = new TextView(this);
        ikon.setText(simbol);
        ikon.setTextColor(warnaUtama);
        ikon.setTextSize(23);
        ikon.setTypeface(null, Typeface.BOLD);
        ikon.setGravity(Gravity.CENTER);

        GradientDrawable backgroundIkon = new GradientDrawable();
        backgroundIkon.setColor(
                jenis.equalsIgnoreCase("Pemasukan")
                        ? Color.rgb(231, 241, 229)
                        : Color.rgb(250, 233, 225)
        );
        backgroundIkon.setCornerRadius(dp(12));
        ikon.setBackground(backgroundIkon);

        LinearLayout.LayoutParams paramsIkon =
                new LinearLayout.LayoutParams(dp(42), dp(42));
        ikon.setLayoutParams(paramsIkon);

        // Bagian informasi transaksi
        LinearLayout informasi = new LinearLayout(this);
        informasi.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams paramsInformasi =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );

        paramsInformasi.setMargins(dp(12), 0, dp(8), 0);
        informasi.setLayoutParams(paramsInformasi);

        TextView tvKategori = new TextView(this);
        tvKategori.setText(kategori);
        tvKategori.setTextColor(Color.rgb(54, 54, 54));
        tvKategori.setTextSize(14);
        tvKategori.setTypeface(null, Typeface.BOLD);

        informasi.addView(tvKategori);

        String detail = catatan == null || catatan.trim().isEmpty()
                ? tanggal
                : catatan + " • " + tanggal;

        TextView tvDetail = new TextView(this);
        tvDetail.setText(detail);
        tvDetail.setTextColor(Color.rgb(120, 120, 120));
        tvDetail.setTextSize(11);
        tvDetail.setMaxLines(2);

        LinearLayout.LayoutParams paramsDetail =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
        paramsDetail.topMargin = dp(4);
        tvDetail.setLayoutParams(paramsDetail);

        informasi.addView(tvDetail);

        // Nominal transaksi
        TextView tvNominal = new TextView(this);
        tvNominal.setText(simbol + " " + formatRupiah(nominal));
        tvNominal.setTextColor(warnaUtama);
        tvNominal.setTextSize(12);
        tvNominal.setTypeface(null, Typeface.BOLD);
        tvNominal.setGravity(Gravity.END);

        kartu.addView(ikon);
        kartu.addView(informasi);
        kartu.addView(tvNominal);

        containerTransaksiTerbaru.addView(kartu);
    }

    // Format nominal menjadi mata uang Rupiah
    private String formatRupiah(double nominal) {
        NumberFormat format = NumberFormat.getCurrencyInstance(
                new Locale("id", "ID")
        );

        format.setMaximumFractionDigits(0);
        format.setMinimumFractionDigits(0);

        return format.format(nominal);
    }

    // Mengubah satuan dp ke pixel
    private int dp(int nilai) {
        return (int) (
                nilai * getResources().getDisplayMetrics().density + 0.5f
        );
    }
}
