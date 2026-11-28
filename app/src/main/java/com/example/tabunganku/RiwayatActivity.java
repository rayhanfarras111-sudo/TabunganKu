package com.example.tabunganku;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Calendar;
import java.util.List;

/** Riwayat: filter jenis & periode, pencarian, urutan, edit dan hapus transaksi (RecyclerView). */
public class RiwayatActivity extends BaseActivity {

    private TextView txtJumlah, txtBannerPeriode, btnPeriode, txtDitemukan, btnUrut;
    private TextView chipSemua, chipMasuk, chipKeluar;
    private EditText etCari;
    private RecyclerView listTransaksi;
    private TransaksiAdapter adapter;
    private ImageView imgAvatar;
    private TextView txtGreeting;

    private String filterTipe = null; // null = semua
    private boolean terbaru = true;
    private boolean semuaPeriode = false;
    private int tahun, bulan;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!wajibLogin()) return;
        setContentView(R.layout.activity_riwayat);
        aturInsets();
        BottomNav.pasang(this, BottomNav.RIWAYAT);

        Calendar now = Calendar.getInstance();
        tahun = now.get(Calendar.YEAR);
        bulan = now.get(Calendar.MONTH);

        txtJumlah = (TextView) findViewById(R.id.txt_jumlah);
        txtBannerPeriode = (TextView) findViewById(R.id.txt_banner_periode);
        btnPeriode = (TextView) findViewById(R.id.btn_periode);
        txtDitemukan = (TextView) findViewById(R.id.txt_ditemukan);
        btnUrut = (TextView) findViewById(R.id.btn_urut);
        chipSemua = (TextView) findViewById(R.id.chip_semua);
        chipMasuk = (TextView) findViewById(R.id.chip_masuk);
        chipKeluar = (TextView) findViewById(R.id.chip_keluar);
        etCari = (EditText) findViewById(R.id.et_cari);
        listTransaksi = (RecyclerView) findViewById(R.id.list_transaksi);
        imgAvatar = (ImageView) findViewById(R.id.img_avatar);
        txtGreeting = (TextView) findViewById(R.id.txt_greeting);

        // RecyclerView + Adapter, lengkap dengan aksi Edit dan Hapus
        adapter = new TransaksiAdapter(this, new TransaksiUi.Aksi() {
            @Override
            public void onEdit(Transaksi item) {
                Intent i = new Intent(RiwayatActivity.this, TransaksiActivity.class);
                i.putExtra(TransaksiActivity.EXTRA_ID, item.id);
                startActivity(i);
            }

            @Override
            public void onHapus(final Transaksi item) {
                new AlertDialog.Builder(RiwayatActivity.this)
                        .setTitle("Hapus transaksi?")
                        .setMessage(Kategori.ikon(item.kategori) + " " + item.kategori + " • "
                                + Format.rupiah(item.nominal) + "\n\nTransaksi yang dihapus tidak bisa dikembalikan.")
                        .setNegativeButton("Batal", null)
                        .setPositiveButton("Hapus", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                db.hapusTransaksi(item.id);
                                toast("Transaksi dihapus");
                                muat();
                            }
                        })
                        .show();
            }
        });
        listTransaksi.setLayoutManager(new LinearLayoutManager(this));
        listTransaksi.setNestedScrollingEnabled(false);
        listTransaksi.setAdapter(adapter);

        findViewById(R.id.btn_bell).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                findViewById(R.id.dot_notif).setVisibility(View.GONE);
                toast("Belum ada notifikasi baru.");
            }
        });

        chipSemua.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                filterTipe = null;
                muat();
            }
        });
        chipMasuk.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                filterTipe = Transaksi.MASUK;
                muat();
            }
        });
        chipKeluar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                filterTipe = Transaksi.KELUAR;
                muat();
            }
        });

        btnUrut.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                terbaru = !terbaru;
                muat();
            }
        });

        // Ikon ⚙️ = atur ulang semua filter
        findViewById(R.id.btn_reset).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                filterTipe = null;
                terbaru = true;
                semuaPeriode = false;
                Calendar c = Calendar.getInstance();
                tahun = c.get(Calendar.YEAR);
                bulan = c.get(Calendar.MONTH);
                etCari.setText("");
                muat();
                toast("Filter diatur ulang");
            }
        });

        btnPeriode.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pilihPeriode();
            }
        });

        etCari.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                muat();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        findViewById(R.id.btn_tambah).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(RiwayatActivity.this, TransaksiActivity.class));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!session.isLoggedIn()) return;
        tampilkanAvatar(imgAvatar, db.getUser(userId));
        txtGreeting.setText(Format.sapaan());
        muat();
    }

    private void pilihPeriode() {
        final String[] label = new String[13];
        final int[] th = new int[13];
        final int[] bl = new int[13];
        label[0] = "Semua Periode";
        Calendar c = Calendar.getInstance();
        for (int i = 1; i <= 12; i++) {
            th[i] = c.get(Calendar.YEAR);
            bl[i] = c.get(Calendar.MONTH);
            label[i] = Format.bulanTahun(th[i], bl[i]) + (i == 1 ? " (bulan ini)" : "");
            c.add(Calendar.MONTH, -1);
        }
        new AlertDialog.Builder(this)
                .setTitle("Pilih periode")
                .setItems(label, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            semuaPeriode = true;
                        } else {
                            semuaPeriode = false;
                            tahun = th[which];
                            bulan = bl[which];
                        }
                        muat();
                    }
                })
                .show();
    }

    private void gayaChip(TextView chip, boolean aktif, String teks) {
        chip.setText(aktif ? teks + "  ●" : teks);
        chip.setBackgroundResource(aktif ? R.drawable.bg_chip_active : R.drawable.bg_chip);
        chip.setTextColor(getColor(aktif ? R.color.white : R.color.ink));
        chip.setTypeface(null, aktif ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
    }

    private void muat() {
        gayaChip(chipSemua, filterTipe == null, "Semua Transaksi");
        gayaChip(chipMasuk, Transaksi.MASUK.equals(filterTipe), "↓ Pemasukan");
        gayaChip(chipKeluar, Transaksi.KELUAR.equals(filterTipe), "↑ Pengeluaran");
        btnUrut.setText(terbaru ? "Terbaru ∨" : "Terlama ∨");

        long dari = 0, sampai = Long.MAX_VALUE;
        String labelPeriode;
        Calendar now = Calendar.getInstance();
        if (semuaPeriode) {
            labelPeriode = "Semua Periode";
            btnPeriode.setText("📅 Semua");
        } else {
            dari = Format.awalBulan(tahun, bulan);
            sampai = Format.akhirBulan(tahun, bulan);
            boolean bulanIni = tahun == now.get(Calendar.YEAR) && bulan == now.get(Calendar.MONTH);
            labelPeriode = bulanIni ? "Bulan Ini" : Format.bulanTahun(tahun, bulan);
            btnPeriode.setText("📅 " + Format.bulanTahun(tahun, bulan));
        }
        txtBannerPeriode.setText(labelPeriode);

        // Banner menghitung semua transaksi di periode (tanpa filter jenis / pencarian)
        int jumlah = db.daftarTransaksi(userId, null, null, dari, sampai, true, 0).size();
        txtJumlah.setText("Jumlah transaksi: " + jumlah);

        List<Transaksi> data = db.daftarTransaksi(userId, filterTipe,
                etCari.getText().toString(), dari, sampai, terbaru, 0);
        txtDitemukan.setText(data.size() + " Transaksi Ditemukan");

        adapter.setData(data,
                "Tidak ada transaksi di sini",
                "Gunakan tombol tambah untuk mencatat pemasukan atau pengeluaran baru.");
    }
}