package com.example.tabunganku;

import android.app.DatePickerDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Tambah atau ubah transaksi (pemasukan / pengeluaran). */
public class TransaksiActivity extends BaseActivity {

    public static final String EXTRA_ID = "transaksi_id";

    private long editId = -1;
    private Transaksi lama;

    private String tipe = Transaksi.MASUK;
    private String kategori = "Gaji";
    private String detailAwal = null; // sub-kategori yang harus dipilih saat edit
    private final Calendar tanggal = Calendar.getInstance();

    private EditText etNominal, etCatatan;
    private TextView tabMasuk, tabKeluar, txtTanggal, txtHitung;
    private LinearLayout catContainer;
    private Spinner spnSub;
    private boolean sedangFormat = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!wajibLogin()) return;
        setContentView(R.layout.activity_transaksi);
        aturInsets();

        etNominal = (EditText) findViewById(R.id.et_nominal);
        etCatatan = (EditText) findViewById(R.id.et_catatan);
        tabMasuk = (TextView) findViewById(R.id.tab_masuk);
        tabKeluar = (TextView) findViewById(R.id.tab_keluar);
        txtTanggal = (TextView) findViewById(R.id.txt_tanggal);
        txtHitung = (TextView) findViewById(R.id.txt_hitung);
        catContainer = (LinearLayout) findViewById(R.id.cat_container);
        spnSub = (Spinner) findViewById(R.id.spn_sub);

        // Mode edit?
        editId = getIntent().getLongExtra(EXTRA_ID, -1);
        if (editId != -1) {
            lama = db.getTransaksi(editId);
            if (lama == null || lama.userId != userId) {
                toast("Transaksi tidak ditemukan.");
                finish();
                return;
            }
            tipe = lama.tipe;
            kategori = lama.kategori;
            detailAwal = lama.detail;
            tanggal.setTimeInMillis(lama.waktu);
            etNominal.setText(Format.angka(lama.nominal));
            etCatatan.setText(lama.catatan);
            ((TextView) findViewById(R.id.txt_judul)).setText("Edit Transaksi");
            ((TextView) findViewById(R.id.txt_subjudul)).setText("Perbarui catatan keuanganmu.");
            ((Button) findViewById(R.id.btn_simpan)).setText("✓  Simpan Perubahan");
        }

        // Kolom nominal otomatis diberi titik ribuan
        etNominal.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (sedangFormat) return;
                sedangFormat = true;
                String digit = s.toString().replaceAll("[^0-9]", "");
                if (digit.length() > 12) digit = digit.substring(0, 12);
                String hasil = digit.isEmpty() ? "" : Format.angka(Long.parseLong(digit));
                if (!hasil.equals(s.toString())) {
                    s.replace(0, s.length(), hasil);
                }
                sedangFormat = false;
            }
        });

        findViewById(R.id.btn_hapus_nominal).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                etNominal.setText("");
            }
        });

        pasangChip(R.id.chip_20, 20000);
        pasangChip(R.id.chip_50, 50000);
        pasangChip(R.id.chip_100, 100000);
        pasangChip(R.id.chip_500, 500000);

        tabMasuk.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                gantiTipe(Transaksi.MASUK);
            }
        });
        tabKeluar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                gantiTipe(Transaksi.KELUAR);
            }
        });

        // Klik di mana saja pada kotak sub-kategori = buka dropdown
        findViewById(R.id.box_sub).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                spnSub.performClick();
            }
        });

        findViewById(R.id.btn_tanggal).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new DatePickerDialog(TransaksiActivity.this, new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int y, int m, int d) {
                        tanggal.set(y, m, d);
                        txtTanggal.setText(Format.tanggal(tanggal.getTimeInMillis()));
                    }
                }, tanggal.get(Calendar.YEAR), tanggal.get(Calendar.MONTH), tanggal.get(Calendar.DAY_OF_MONTH)).show();
            }
        });

        etCatatan.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                txtHitung.setText(s.length() + "/100");
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        txtHitung.setText(etCatatan.getText().length() + "/100");

        View.OnClickListener tutup = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        };
        findViewById(R.id.btn_kembali).setOnClickListener(tutup);
        findViewById(R.id.btn_batal).setOnClickListener(tutup);

        findViewById(R.id.btn_simpan).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                simpan();
            }
        });

        txtTanggal.setText(Format.tanggal(tanggal.getTimeInMillis()));
        gambarTab();
        gambarKategori();
        isiSub();
    }

    private void pasangChip(int id, final long tambah) {
        findViewById(id).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                long sekarang = ambilNominal();
                etNominal.setText(Format.angka(sekarang + tambah));
                etNominal.setSelection(etNominal.getText().length());
            }
        });
    }

    private long ambilNominal() {
        String digit = etNominal.getText().toString().replaceAll("[^0-9]", "");
        if (digit.isEmpty()) return 0;
        try {
            return Long.parseLong(digit);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void gantiTipe(String baru) {
        if (tipe.equals(baru)) return;
        tipe = baru;
        kategori = Kategori.daftar(tipe)[0];
        detailAwal = null;
        gambarTab();
        gambarKategori();
        isiSub();
    }

    private void gambarTab() {
        boolean masuk = Transaksi.MASUK.equals(tipe);
        gayaTab(tabMasuk, masuk, R.color.blue);
        gayaTab(tabKeluar, !masuk, R.color.red);
    }

    private void gayaTab(TextView tv, boolean aktif, int warnaAktif) {
        tv.setBackgroundResource(aktif ? R.drawable.bg_toggle_selected : 0);
        tv.setTextColor(getColor(aktif ? warnaAktif : R.color.muted));
        tv.setTypeface(null, aktif ? Typeface.BOLD : Typeface.NORMAL);
        tv.setElevation(aktif ? dp(2) : 0);
    }

    private void gambarKategori() {
        catContainer.removeAllViews();
        String[] daftar = Kategori.daftar(tipe);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < daftar.length; i++) {
            final String nama = daftar[i];
            boolean aktif = nama.equals(kategori);
            View item = inflater.inflate(R.layout.item_kategori, catContainer, false);
            ((TextView) item.findViewById(R.id.txt_kat_ikon)).setText(Kategori.ikon(nama));
            TextView tvNama = (TextView) item.findViewById(R.id.txt_kat_nama);
            tvNama.setText(nama);
            tvNama.setTextColor(getColor(aktif ? R.color.blue : R.color.ink));
            tvNama.setTypeface(null, aktif ? Typeface.BOLD : Typeface.NORMAL);
            item.setBackgroundResource(aktif ? R.drawable.bg_cat_selected : R.drawable.bg_cat);

            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) item.getLayoutParams();
            if (i < daftar.length - 1) lp.rightMargin = dp(6);
            item.setLayoutParams(lp);

            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    kategori = nama;
                    detailAwal = null;
                    gambarKategori();
                    isiSub();
                }
            });
            catContainer.addView(item);
        }
    }

    private void isiSub() {
        List<String> pilihan = new ArrayList<>();
        for (String s : Kategori.sub(tipe, kategori)) pilihan.add(s);
        if (detailAwal != null && !detailAwal.isEmpty() && !pilihan.contains(detailAwal)) {
            pilihan.add(0, detailAwal);
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, pilihan);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnSub.setAdapter(adapter);
        if (detailAwal != null) {
            int idx = pilihan.indexOf(detailAwal);
            if (idx >= 0) spnSub.setSelection(idx);
        }
    }

    private void simpan() {
        long nominal = ambilNominal();
        if (nominal <= 0) {
            toast("Nominal transaksi harus lebih dari Rp0.");
            return;
        }
        Transaksi t = lama != null ? lama : new Transaksi();
        t.userId = userId;
        t.tipe = tipe;
        t.nominal = nominal;
        t.kategori = kategori;
        t.detail = spnSub.getSelectedItem() == null ? kategori : spnSub.getSelectedItem().toString();
        t.catatan = etCatatan.getText().toString().trim();
        if (lama == null) {
            // Transaksi baru: tanggal pilihan + jam saat ini
            Calendar sekarang = Calendar.getInstance();
            tanggal.set(Calendar.HOUR_OF_DAY, sekarang.get(Calendar.HOUR_OF_DAY));
            tanggal.set(Calendar.MINUTE, sekarang.get(Calendar.MINUTE));
        }
        t.waktu = tanggal.getTimeInMillis();

        if (lama != null) {
            db.ubahTransaksi(t);
            toast("Transaksi diperbarui!");
        } else {
            db.tambahTransaksi(t);
            toast("Transaksi berhasil disimpan!");
        }
        finish();
    }
}
