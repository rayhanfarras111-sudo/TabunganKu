package com.example.tabunganku;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;
import java.util.Locale;

public class TransaksiActivity extends AppCompatActivity {

    TextView btnKembali;
    RadioGroup rgJenisTransaksi;
    RadioButton rbPemasukan, rbPengeluaran;
    EditText etNominal, etTanggal, etCatatan;
    Spinner spKategori;
    Button btnSimpanTransaksi;

    DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaksi);

        btnKembali = findViewById(R.id.btnKembali);
        rgJenisTransaksi = findViewById(R.id.rgJenisTransaksi);
        rbPemasukan = findViewById(R.id.rbPemasukan);
        rbPengeluaran = findViewById(R.id.rbPengeluaran);
        etNominal = findViewById(R.id.etNominal);
        spKategori = findViewById(R.id.spKategori);
        etTanggal = findViewById(R.id.etTanggal);
        etCatatan = findViewById(R.id.etCatatan);
        btnSimpanTransaksi = findViewById(R.id.btnSimpanTransaksi);

        databaseHelper = new DatabaseHelper(this);

        // Pilihan kategori transaksi
        String[] kategori = {
                "Pilih Kategori",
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

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                kategori
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        spKategori.setAdapter(adapter);

        // Memilih tanggal
        etTanggal.setFocusable(false);
        etTanggal.setClickable(true);

        etTanggal.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();

            DatePickerDialog datePicker = new DatePickerDialog(
                    TransaksiActivity.this,
                    (view, year, month, dayOfMonth) -> {
                        String tanggal = String.format(
                                Locale.getDefault(),
                                "%04d-%02d-%02d",
                                year, month + 1, dayOfMonth
                        );

                        etTanggal.setText(tanggal);
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            );

            datePicker.show();
        });

        // Kembali ke Beranda
        btnKembali.setOnClickListener(v -> finish());

        // Menyimpan transaksi
        btnSimpanTransaksi.setOnClickListener(v -> {
            String nominalText =
                    etNominal.getText().toString().trim();
            String tanggal =
                    etTanggal.getText().toString().trim();
            String catatan =
                    etCatatan.getText().toString().trim();

            if (rgJenisTransaksi.getCheckedRadioButtonId()
                    == -1) {
                Toast.makeText(this,
                        "Pilih jenis transaksi",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (nominalText.isEmpty()) {
                etNominal.setError("Nominal harus diisi");
                etNominal.requestFocus();
                return;
            }

            double nominal;

            try {
                nominal = Double.parseDouble(nominalText);
            } catch (NumberFormatException e) {
                etNominal.setError("Nominal harus berupa angka");
                return;
            }

            if (!Double.isFinite(nominal) || nominal <= 0) {
                etNominal.setError("Nominal harus lebih dari 0");
                return;
            }

            if (spKategori.getSelectedItemPosition() == 0) {
                Toast.makeText(this,
                        "Pilih kategori transaksi",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (tanggal.isEmpty()) {
                Toast.makeText(this,
                        "Pilih tanggal transaksi",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            String jenis;

            if (rbPemasukan.isChecked()) {
                jenis = "Pemasukan";
            } else if (rbPengeluaran.isChecked()) {
                jenis = "Pengeluaran";
            } else {
                Toast.makeText(this,
                        "Jenis transaksi tidak valid",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            String kategoriTerpilih =
                    spKategori.getSelectedItem().toString();

            boolean berhasil = databaseHelper.tambahTransaksi(
                    jenis,
                    nominal,
                    kategoriTerpilih,
                    tanggal,
                    catatan
            );

            if (berhasil) {
                Toast.makeText(this,
                        "Transaksi berhasil disimpan",
                        Toast.LENGTH_SHORT).show();

                finish();
            } else {
                Toast.makeText(this,
                        "Transaksi gagal disimpan",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
}
