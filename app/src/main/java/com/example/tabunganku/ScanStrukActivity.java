package com.example.tabunganku;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Menerima foto struk (Bagikan / Teruskan dari WhatsApp atau Galeri),
 * membaca totalnya dengan ML Kit, lalu menyimpannya sebagai Pengeluaran.
 * Logika pembacaan total ada di {@link StrukParser}.
 */
@SuppressLint({"SetTextI18n", "HardcodedText"})
public class ScanStrukActivity extends Activity {

    private static final String TAG = "HASIL_OCR";

    private ImageView imageStruk;
    private TextView statusOCR;
    private EditText inputNominal;
    private EditText inputCatatan;
    private Spinner spinnerKategori;

    private TextView labelKandidat;
    private HorizontalScrollView scrollKandidat;
    private LinearLayout barisKandidat;

    private Uri fotoUri;

    // Tanggal transaksi: dari struk bila terbaca, kalau tidak hari ini.
    private long waktuStruk = 0;
    private boolean pakaiWaktuStruk = false;
    private TextView txtTanggal;
    private Button tombolTanggal;
    private TextRecognizer recognizer;

    // Memakai daftar kategori yang sama dengan halaman Transaksi.
    private final String[] kategori = Kategori.PENGELUARAN;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Cek login di awal, supaya pengguna tidak mengisi form lalu baru ditolak.
        if (!new Session(this).isLoggedIn()) {

            Toast.makeText(
                    this,
                    "Masuk dulu ke TabunganKu, lalu bagikan ulang foto struknya.",
                    Toast.LENGTH_LONG
            ).show();

            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        recognizer = TextRecognition.getClient(
                TextRecognizerOptions.DEFAULT_OPTIONS
        );

        buatTampilan();
        terimaFoto();
    }

    // ==========================================
    // TAMPILAN
    // ==========================================

    private void buatTampilan() {

        ScrollView scroll = new ScrollView(this);

        LinearLayout halaman = new LinearLayout(this);
        halaman.setOrientation(LinearLayout.VERTICAL);
        halaman.setPadding(40, 35, 40, 40);
        halaman.setBackgroundColor(0xFFF5F8FC);

        scroll.addView(halaman);

        TextView judul = new TextView(this);
        judul.setText("Scan Struk Belanja");
        judul.setTextSize(24);
        judul.setTextColor(0xFF172B4D);
        judul.setGravity(Gravity.CENTER);
        judul.setTypeface(null, Typeface.BOLD);
        halaman.addView(judul);

        TextView deskripsi = new TextView(this);
        deskripsi.setText(
                "Foto struk akan dibaca otomatis. " +
                        "Periksa hasilnya sebelum menyimpan transaksi."
        );
        deskripsi.setTextSize(14);
        deskripsi.setTextColor(0xFF667085);
        deskripsi.setGravity(Gravity.CENTER);
        deskripsi.setPadding(0, 12, 0, 25);
        halaman.addView(deskripsi);

        imageStruk = new ImageView(this);
        imageStruk.setAdjustViewBounds(true);
        imageStruk.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageStruk.setBackgroundColor(0xFFE8EDF4);

        LinearLayout.LayoutParams imageParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        550
                );

        imageParams.bottomMargin = 25;
        halaman.addView(imageStruk, imageParams);

        statusOCR = new TextView(this);
        statusOCR.setText("Menunggu foto struk...");
        statusOCR.setTextSize(14);
        statusOCR.setTextColor(0xFF26734D);
        statusOCR.setPadding(0, 10, 0, 20);
        halaman.addView(statusOCR);

        tambahLabel(halaman, "Nominal Pengeluaran");

        inputNominal = tambahInput(
                halaman,
                "Contoh: 778600"
        );
        inputNominal.setSingleLine(true);
        inputNominal.setInputType(InputType.TYPE_CLASS_NUMBER);

        // Pilihan nominal lain yang ditemukan di struk (muncul setelah OCR).
        labelKandidat = new TextView(this);
        labelKandidat.setText("Nominal lain di struk (ketuk untuk memilih):");
        labelKandidat.setTextSize(13);
        labelKandidat.setTextColor(0xFF667085);
        labelKandidat.setPadding(0, 14, 0, 4);
        labelKandidat.setVisibility(android.view.View.GONE);
        halaman.addView(labelKandidat);

        scrollKandidat = new HorizontalScrollView(this);
        scrollKandidat.setHorizontalScrollBarEnabled(false);
        scrollKandidat.setVisibility(android.view.View.GONE);

        barisKandidat = new LinearLayout(this);
        barisKandidat.setOrientation(LinearLayout.HORIZONTAL);
        scrollKandidat.addView(barisKandidat);
        halaman.addView(scrollKandidat);

        tambahLabel(halaman, "Tanggal Transaksi");

        txtTanggal = new TextView(this);
        txtTanggal.setTextSize(15);
        txtTanggal.setTextColor(0xFF172B4D);
        halaman.addView(txtTanggal);

        tombolTanggal = new Button(this);
        tombolTanggal.setAllCaps(false);
        tombolTanggal.setTextSize(13);
        tombolTanggal.setVisibility(android.view.View.GONE);

        tombolTanggal.setOnClickListener(v -> {
            pakaiWaktuStruk = !pakaiWaktuStruk;
            perbaruiTanggal();
        });

        LinearLayout.LayoutParams tanggalParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        halaman.addView(tombolTanggal, tanggalParams);
        perbaruiTanggal();

        tambahLabel(halaman, "Kategori");

        spinnerKategori = new Spinner(this);

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        kategori
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerKategori.setAdapter(adapter);
        spinnerKategori.setSelection(1);
        halaman.addView(spinnerKategori);

        tambahLabel(halaman, "Catatan");

        inputCatatan = tambahInput(
                halaman,
                "Tambahkan catatan transaksi"
        );

        Button tombolSimpan = new Button(this);
        tombolSimpan.setText("Simpan Transaksi");
        tombolSimpan.setTextColor(0xFFFFFFFF);

        tombolSimpan.setBackgroundTintList(
                ColorStateList.valueOf(0xFF26734D)
        );

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        buttonParams.topMargin = 30;
        halaman.addView(tombolSimpan, buttonParams);

        tombolSimpan.setOnClickListener(v -> simpanTransaksi());

        setContentView(scroll);
    }

    private void tambahLabel(LinearLayout halaman, String teks) {

        TextView label = new TextView(this);
        label.setText(teks);
        label.setTextSize(15);
        label.setTextColor(0xFF172B4D);
        label.setTypeface(null, Typeface.BOLD);
        label.setPadding(0, 15, 0, 8);

        halaman.addView(label);
    }

    private EditText tambahInput(
            LinearLayout halaman,
            String hint
    ) {

        EditText input = new EditText(this);
        input.setSingleLine(false);
        input.setHint(hint);
        input.setTextSize(15);
        input.setPadding(20, 12, 20, 12);
        input.setBackgroundColor(0xFFFFFFFF);

        halaman.addView(input);

        return input;
    }

    // ==========================================
    // MENERIMA FOTO
    // ==========================================

    private void terimaFoto() {

        Intent intent = getIntent();

        if (!Intent.ACTION_SEND.equals(intent.getAction())) {
            statusOCR.setText("Belum ada foto yang diterima.");
            return;
        }

        Uri uri;

        if (Build.VERSION.SDK_INT >= 33) {

            uri = intent.getParcelableExtra(
                    Intent.EXTRA_STREAM,
                    Uri.class
            );

        } else {

            //noinspection deprecation
            uri = intent.getParcelableExtra(
                    Intent.EXTRA_STREAM
            );
        }

        if (uri == null && intent.getClipData() != null
                && intent.getClipData().getItemCount() > 0) {

            uri = intent.getClipData()
                    .getItemAt(0)
                    .getUri();
        }

        if (uri == null) {

            statusOCR.setText("Foto struk tidak ditemukan.");

            Toast.makeText(
                    this,
                    "Gagal menerima foto.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        fotoUri = uri;
        bacaFoto();
    }

    // ==========================================
    // MEMUAT FOTO (ukuran aman + orientasi benar)
    // ==========================================

    private Bitmap muatBitmap(Uri uri) throws Exception {

        // 1) Ukur dulu, supaya foto kamera 12MP+ tidak menghabiskan memori.
        BitmapFactory.Options batas = new BitmapFactory.Options();
        batas.inJustDecodeBounds = true;

        try (InputStream stream = getContentResolver().openInputStream(uri)) {

            if (stream == null) {
                throw new Exception("Foto tidak dapat dibuka.");
            }

            BitmapFactory.decodeStream(stream, null, batas);
        }

        // Batas ~8 juta piksel; struk panjang (screenshot) tetap tajam.
        int sample = 1;

        while ((long) (batas.outWidth / sample)
                * (batas.outHeight / sample) > 8_000_000L) {
            sample *= 2;
        }

        // 2) Decode sebenarnya.
        BitmapFactory.Options opsi = new BitmapFactory.Options();
        opsi.inSampleSize = sample;

        Bitmap bitmap;

        try (InputStream stream = getContentResolver().openInputStream(uri)) {

            if (stream == null) {
                throw new Exception("Foto tidak dapat dibuka.");
            }

            bitmap = BitmapFactory.decodeStream(stream, null, opsi);
        }

        if (bitmap == null) {
            throw new Exception("Format foto tidak didukung.");
        }

        // 3) Putar sesuai EXIF. BitmapFactory mengabaikannya, akibatnya foto
        //    dari kamera/galeri sering terbaca miring dan OCR gagal.
        int derajat = bacaRotasi(uri);

        if (derajat != 0) {

            Matrix matrix = new Matrix();
            matrix.postRotate(derajat);

            Bitmap putar = Bitmap.createBitmap(
                    bitmap, 0, 0,
                    bitmap.getWidth(), bitmap.getHeight(),
                    matrix, true
            );

            if (putar != bitmap) {
                bitmap.recycle();
            }

            bitmap = putar;
        }

        return bitmap;
    }

    private int bacaRotasi(Uri uri) {

        // ExifInterface(InputStream) baru tersedia di Android 7.0 (API 24).
        if (Build.VERSION.SDK_INT < 24) {
            return 0;
        }

        try (InputStream stream = getContentResolver().openInputStream(uri)) {

            if (stream == null) {
                return 0;
            }

            ExifInterface exif = new ExifInterface(stream);

            int orientasi = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
            );

            switch (orientasi) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return 90;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return 180;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return 270;
                default:
                    return 0;
            }

        } catch (Exception e) {

            Log.w(TAG, "EXIF tidak terbaca", e);
            return 0;
        }
    }

    // ==========================================
    // MEMBACA FOTO DENGAN ML KIT
    // ==========================================

    private void bacaFoto() {

        try {

            Bitmap bitmap = muatBitmap(fotoUri);

            imageStruk.setImageBitmap(bitmap);

            statusOCR.setText(
                    "Sedang membaca tulisan pada struk..."
            );

            InputImage image = InputImage.fromBitmap(bitmap, 0);

            recognizer.process(image)
                    .addOnSuccessListener(this, result -> {

                        Log.d(
                                TAG,
                                "Teks yang dibaca ML Kit:\n" + result.getText()
                        );

                        prosesHasilOCR(result);

                    })
                    .addOnFailureListener(this, e -> {

                        Log.e(TAG, "OCR gagal", e);

                        statusOCR.setText(
                                "Gagal membaca foto struk."
                        );

                        Toast.makeText(
                                this,
                                "OCR gagal: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    });

        } catch (Exception e) {

            Log.e(TAG, "Foto tidak dapat diproses", e);

            statusOCR.setText("Foto tidak dapat diproses.");

            Toast.makeText(
                    this,
                    e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // ==========================================
    // MENGOLAH HASIL OCR
    // ==========================================

    private void prosesHasilOCR(Text result) {

        String teksOCR = result.getText();

        if (teksOCR == null || teksOCR.trim().isEmpty()) {

            statusOCR.setText(
                    "Tidak ada tulisan yang terdeteksi. Isi nominal secara manual."
            );

            return;
        }

        // Kumpulkan tiap baris beserta posisinya, supaya "TOTAL" dan
        // angkanya bisa dipasangkan walau ML Kit memisahkannya ke blok berbeda.
        List<StrukParser.Baris> garis = new ArrayList<>();

        for (Text.TextBlock blok : result.getTextBlocks()) {

            for (Text.Line baris : blok.getLines()) {

                Rect kotak = baris.getBoundingBox();

                if (kotak != null) {
                    garis.add(new StrukParser.Baris(
                            baris.getText(),
                            kotak.left,
                            kotak.top,
                            kotak.bottom
                    ));
                }
            }
        }

        StrukParser.Hasil hasil = StrukParser.baca(teksOCR, garis);

        Log.d(
                TAG,
                "Total=" + hasil.total
                        + " yakin=" + hasil.yakin
                        + " sumber=" + hasil.sumber
                        + " kategori=" + hasil.kategori
                        + " waktu=" + hasil.waktu
                        + " kandidat=" + hasil.kandidat
        );

        if (hasil.total > 0) {

            inputNominal.setText(String.valueOf(hasil.total));

            statusOCR.setText(
                    hasil.yakin
                            ? "Total terbaca dari " + hasil.sumber
                              + ". Periksa kembali sebelum menyimpan."
                            : "Total kurang pasti. Periksa, atau pilih nominal lain di bawah."
            );

        } else {

            inputNominal.setText("");

            statusOCR.setText(
                    hasil.kandidat.isEmpty()
                            ? "Nominal total belum terbaca. Silakan isi manual."
                            : "Nominal total belum terbaca. Pilih dari nominal di bawah atau isi manual."
            );
        }

        tampilkanKandidat(hasil.kandidat);
        pilihKategori(hasil.kategori);

        if (hasil.waktu > 0) {
            waktuStruk = hasil.waktu;
            pakaiWaktuStruk = true;
        }

        perbaruiTanggal();

        inputCatatan.setText("Transaksi dari scan struk");
    }

    private void tampilkanKandidat(List<Long> daftar) {

        barisKandidat.removeAllViews();

        if (daftar.isEmpty()) {
            labelKandidat.setVisibility(android.view.View.GONE);
            scrollKandidat.setVisibility(android.view.View.GONE);
            return;
        }

        for (Long nominal : daftar) {

            final long nilai = nominal;

            Button chip = new Button(this);
            chip.setAllCaps(false);
            chip.setTextSize(13);
            chip.setText(Format.rupiah(nilai));

            chip.setOnClickListener(v ->
                    inputNominal.setText(String.valueOf(nilai))
            );

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            params.rightMargin = 12;
            barisKandidat.addView(chip, params);
        }

        labelKandidat.setVisibility(android.view.View.VISIBLE);
        scrollKandidat.setVisibility(android.view.View.VISIBLE);
    }

    private void perbaruiTanggal() {

        boolean dariStruk = pakaiWaktuStruk && waktuStruk > 0;

        long ms = dariStruk ? waktuStruk : System.currentTimeMillis();

        txtTanggal.setText(
                Format.tanggal(ms) + " \u2022 " + Format.jam(ms)
                        + (dariStruk ? "  (dari struk)" : "  (hari ini)")
        );

        if (waktuStruk > 0) {

            tombolTanggal.setVisibility(android.view.View.VISIBLE);

            tombolTanggal.setText(
                    dariStruk ? "Pakai tanggal hari ini" : "Pakai tanggal struk"
            );
        }
    }

    private void pilihKategori(String nama) {

        for (int i = 0; i < kategori.length; i++) {

            if (kategori[i].equals(nama)) {
                spinnerKategori.setSelection(i);
                return;
            }
        }
    }

    // ==========================================
    // MENYIMPAN TRANSAKSI
    // ==========================================

    private void simpanTransaksi() {

        String nominalText = inputNominal.getText()
                .toString().trim();

        String catatan = inputCatatan.getText()
                .toString().trim();

        if (nominalText.isEmpty()) {

            inputNominal.setError("Nominal harus diisi");
            return;
        }

        long nominal;

        try {

            nominal = Long.parseLong(
                    nominalText.replaceAll("[^0-9]", "")
            );

        } catch (Exception e) {

            inputNominal.setError("Nominal tidak valid");
            return;
        }

        if (nominal <= 0) {

            inputNominal.setError(
                    "Nominal harus lebih dari nol"
            );

            return;
        }

        long userId = new Session(this).getUserId();

        if (userId <= 0) {

            Toast.makeText(
                    this,
                    "Silakan login terlebih dahulu.",
                    Toast.LENGTH_LONG
            ).show();

            startActivity(new Intent(this, MainActivity.class));
            finish();

            return;
        }

        Transaksi transaksi = new Transaksi();

        transaksi.userId = userId;
        transaksi.tipe = Transaksi.KELUAR;
        transaksi.nominal = nominal;
        transaksi.kategori =
                spinnerKategori.getSelectedItem().toString();

        transaksi.detail = "Scan struk belanja";
        transaksi.catatan = catatan;
        transaksi.waktu = (pakaiWaktuStruk && waktuStruk > 0)
                ? waktuStruk
                : System.currentTimeMillis();

        long id = DatabaseHelper.get(this)
                .tambahTransaksi(transaksi);

        if (id > 0) {

            Toast.makeText(
                    this,
                    "Transaksi berhasil disimpan: " + Format.rupiah(nominal),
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

    @Override
    protected void onDestroy() {

        if (recognizer != null) {
            recognizer.close();
        }

        super.onDestroy();
    }
}
