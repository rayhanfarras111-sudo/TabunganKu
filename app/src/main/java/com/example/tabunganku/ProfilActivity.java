package com.example.tabunganku;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** Profil: ubah nama/username, ganti foto (kamera/galeri), dan keluar akun. */
public class ProfilActivity extends BaseActivity {

    private static final int REQ_FOTO = 101;    // galeri
    private static final int REQ_KAMERA = 102;  // kamera

    private ImageView imgAvatar;
    private TextView txtNama, txtUser;
    private EditText etNama, etUsername;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!wajibLogin()) return;
        setContentView(R.layout.activity_profil);
        aturInsets();
        BottomNav.pasang(this, BottomNav.PROFIL);

        imgAvatar = (ImageView) findViewById(R.id.img_avatar);
        txtNama = (TextView) findViewById(R.id.txt_nama);
        txtUser = (TextView) findViewById(R.id.txt_user);
        etNama = (EditText) findViewById(R.id.et_nama);
        etUsername = (EditText) findViewById(R.id.et_username);

        // Versi aplikasi
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            long build = android.os.Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode;
            ((TextView) findViewById(R.id.txt_versi)).setText("Versi " + pi.versionName + " (Build " + build + ")");
        } catch (Exception ignored) {
        }

        DatabaseHelper.User u = db.getUser(userId);
        if (u == null) {
            session.logout();
            keLogin();
            return;
        }
        etNama.setText(u.nama);
        etUsername.setText(u.username);
        tampilkanProfil(u);

        findViewById(R.id.btn_kembali).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btn_foto).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pilihFoto();
            }
        });

        findViewById(R.id.btn_simpan).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                simpanPerubahan();
            }
        });

        findViewById(R.id.btn_keluar).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(ProfilActivity.this)
                        .setTitle("Keluar dari akun?")
                        .setMessage("Kamu perlu login lagi untuk membuka TabunganKu.")
                        .setNegativeButton("Batal", null)
                        .setPositiveButton("Keluar", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                session.logout();
                                keLogin();
                            }
                        })
                        .show();
            }
        });
    }

    private void tampilkanProfil(DatabaseHelper.User u) {
        txtNama.setText(u.nama);
        txtUser.setText("@" + u.username);
        tampilkanAvatar(imgAvatar, u);
    }

    private void simpanPerubahan() {
        String nama = etNama.getText().toString().trim();
        String user = etUsername.getText().toString().trim().toLowerCase();
        if (nama.isEmpty() || user.isEmpty()) {
            toast("Nama dan username tidak boleh kosong.");
            return;
        }
        if (!user.matches("[a-z0-9_.]{3,20}")) {
            toast("Username 3-20 karakter: huruf, angka, titik atau underscore.");
            return;
        }
        if (!db.updateProfil(userId, nama, user)) {
            toast("Username sudah dipakai orang lain.");
            return;
        }
        session.setLastUsername(user);
        etUsername.setText(user);
        tampilkanProfil(db.getUser(userId));
        toast("Perubahan berhasil disimpan!");
    }

    // ------------------------------------------------------------------
    // Foto profil: pilihan Kamera / Galeri
    // ------------------------------------------------------------------
    private void pilihFoto() {
        String[] opsi = {"Ambil Foto", "Pilih dari Galeri"};
        new AlertDialog.Builder(this)
                .setTitle("Ganti foto profil")
                .setItems(opsi, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) bukaKamera();
                        else bukaGaleri();
                    }
                })
                .show();
    }

    private void bukaGaleri() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        try {
            startActivityForResult(Intent.createChooser(i, "Pilih foto profil"), REQ_FOTO);
        } catch (ActivityNotFoundException e) {
            toast("Tidak ada aplikasi galeri di perangkat ini.");
        }
    }

    /** File sementara tempat aplikasi kamera menulis hasil foto. */
    private File fileKamera() {
        File dir = new File(getCacheDir(), "kamera");
        dir.mkdirs();
        return new File(dir, "foto_kamera.jpg");
    }

    private Uri uriKamera() {
        return FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", fileKamera());
    }

    private void bukaKamera() {
        Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        i.putExtra(MediaStore.EXTRA_OUTPUT, uriKamera());
        i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivityForResult(i, REQ_KAMERA);
        } catch (ActivityNotFoundException e) {
            toast("Tidak ada aplikasi kamera di perangkat ini.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FOTO && resultCode == RESULT_OK && data != null && data.getData() != null) {
            simpanFoto(data.getData());
        } else if (requestCode == REQ_KAMERA && resultCode == RESULT_OK) {
            simpanFoto(uriKamera());
            fileKamera().delete();
        }
    }

    private void simpanFoto(Uri uri) {
        File temp = new File(getCacheDir(), "foto_temp");
        try {
            // 1) salin dulu ke file sementara (supaya bisa baca EXIF & decode dua kali)
            InputStream in = getContentResolver().openInputStream(uri);
            if (in == null) throw new Exception("stream kosong");
            OutputStream out = new FileOutputStream(temp);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.close();
            in.close();

            // 2) decode dengan ukuran kecil
            BitmapFactory.Options opt = new BitmapFactory.Options();
            opt.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(temp.getAbsolutePath(), opt);
            int sisiMin = Math.min(opt.outWidth, opt.outHeight);
            int sample = 1;
            while (sisiMin / (sample * 2) >= 512) sample *= 2;
            opt = new BitmapFactory.Options();
            opt.inSampleSize = sample;
            Bitmap bmp = BitmapFactory.decodeFile(temp.getAbsolutePath(), opt);
            if (bmp == null) throw new Exception("gagal decode");

            // 3) putar sesuai EXIF
            int orientasi = new ExifInterface(temp.getAbsolutePath())
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            int derajat = orientasi == ExifInterface.ORIENTATION_ROTATE_90 ? 90
                    : orientasi == ExifInterface.ORIENTATION_ROTATE_180 ? 180
                      : orientasi == ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
            if (derajat != 0) {
                Matrix m = new Matrix();
                m.postRotate(derajat);
                bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
            }

            // 4) potong persegi di tengah, lalu simpan
            int sisi = Math.min(bmp.getWidth(), bmp.getHeight());
            Bitmap kotak = Bitmap.createBitmap(bmp, (bmp.getWidth() - sisi) / 2, (bmp.getHeight() - sisi) / 2, sisi, sisi);
            File tujuan = new File(getFilesDir(), "avatar_" + userId + "_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream fos = new FileOutputStream(tujuan);
            kotak.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            fos.close();

            // hapus foto lama
            DatabaseHelper.User lama = db.getUser(userId);
            if (lama != null && lama.foto != null) new File(lama.foto).delete();

            db.updateFoto(userId, tujuan.getAbsolutePath());
            tampilkanProfil(db.getUser(userId));
            toast("Foto profil diperbarui!");
        } catch (Exception e) {
            toast("Gagal memuat foto. Coba foto lain.");
        } finally {
            temp.delete();
        }
    }
}