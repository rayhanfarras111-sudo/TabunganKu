package com.example.tabunganku;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "TabunganKu.db";
    private static final int DATABASE_VERSION = 3;

    private static final String TABLE_AKUN = "akun";
    private static final String TABLE_TRANSAKSI = "transaksi";

    private final Context context;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        this.context = context.getApplicationContext();
    }

    // Membuat tabel ketika database pertama kali dibuat
    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL("CREATE TABLE " + TABLE_AKUN + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "nama TEXT NOT NULL, " +
                "username TEXT NOT NULL UNIQUE, " +
                "password TEXT NOT NULL)");

        db.execSQL("CREATE TABLE " + TABLE_TRANSAKSI + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "jenis TEXT NOT NULL, " +
                "nominal REAL NOT NULL, " +
                "kategori TEXT NOT NULL, " +
                "tanggal TEXT NOT NULL, " +
                "catatan TEXT, " +
                "username TEXT NOT NULL DEFAULT '')");
    }

    // Memperbarui struktur database lama tanpa menghapus tabel akun
    @Override
    public void onUpgrade(SQLiteDatabase db,
                          int oldVersion, int newVersion) {

        if (oldVersion < 2) {
            db.execSQL("CREATE TABLE IF NOT EXISTS " +
                    TABLE_TRANSAKSI + " (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "jenis TEXT NOT NULL, " +
                    "nominal REAL NOT NULL, " +
                    "kategori TEXT NOT NULL, " +
                    "tanggal TEXT NOT NULL, " +
                    "catatan TEXT)");
        }

        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE " + TABLE_TRANSAKSI +
                    " ADD COLUMN username TEXT NOT NULL DEFAULT ''");
        }
    }

    // Mengambil username akun yang sedang login
    private String getUsernameLogin() {
        SharedPreferences preferences =
                context.getSharedPreferences(
                        "ProfilTabunganKu",
                        Context.MODE_PRIVATE);

        return preferences.getString("username_login", "");
    }

    // Mendaftarkan akun baru
    public boolean tambahAkun(String nama,
                              String username,
                              String password) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("nama", nama);
        values.put("username", username);
        values.put("password", password);

        long hasil = db.insert(TABLE_AKUN, null, values);

        return hasil != -1;
    }

    // Memeriksa apakah username sudah terdaftar
    public boolean usernameTerdaftar(String username) {

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_AKUN,
                new String[]{"id"},
                "username = ?",
                new String[]{username},
                null, null, null);

        boolean terdaftar = cursor.moveToFirst();
        cursor.close();

        return terdaftar;
    }

    // Memeriksa login
    public boolean cekLogin(String username, String password) {

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_AKUN,
                new String[]{"id"},
                "username = ? AND password = ?",
                new String[]{username, password},
                null, null, null);

        boolean cocok = cursor.moveToFirst();
        cursor.close();

        return cocok;
    }

    // Mengambil nama akun
    public String getNamaAkun(String username) {

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_AKUN,
                new String[]{"nama"},
                "username = ?",
                new String[]{username},
                null, null, null);

        String nama = "";

        if (cursor.moveToFirst()) {
            nama = cursor.getString(0);
        }

        cursor.close();
        return nama;
    }

    // Mengubah nama akun
    public boolean updateNamaAkun(String username,
                                  String namaBaru) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("nama", namaBaru);

        int hasil = db.update(
                TABLE_AKUN,
                values,
                "username = ?",
                new String[]{username});

        return hasil > 0;
    }

    // Menambahkan transaksi milik akun yang sedang login
    public boolean tambahTransaksi(String jenis,
                                   double nominal,
                                   String kategori,
                                   String tanggal,
                                   String catatan) {

        String username = getUsernameLogin();

        if (username.isEmpty()) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("jenis", jenis);
        values.put("nominal", nominal);
        values.put("kategori", kategori);
        values.put("tanggal", tanggal);
        values.put("catatan", catatan);
        values.put("username", username);

        long hasil = db.insert(TABLE_TRANSAKSI, null, values);

        return hasil != -1;
    }

    // Menghitung total pemasukan
    public double getTotalPemasukan() {
        return hitungTotal("Pemasukan");
    }

    // Menghitung total pengeluaran
    public double getTotalPengeluaran() {
        return hitungTotal("Pengeluaran");
    }

    // Menghitung transaksi milik akun yang sedang login
    private double hitungTotal(String jenis) {

        String username = getUsernameLogin();

        if (username.isEmpty()) {
            return 0;
        }

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COALESCE(SUM(nominal), 0) " +
                        "FROM " + TABLE_TRANSAKSI +
                        " WHERE jenis = ? AND username = ?",
                new String[]{jenis, username});

        double total = 0;

        if (cursor.moveToFirst()) {
            total = cursor.getDouble(0);
        }

        cursor.close();
        return total;
    }

    // Mengambil riwayat transaksi sesuai filter
    public Cursor getTransaksi(String filter) {

        String username = getUsernameLogin();

        SQLiteDatabase db = getReadableDatabase();

        if (username.isEmpty()) {
            return db.rawQuery(
                    "SELECT id, jenis, nominal, kategori, " +
                            "tanggal, catatan FROM " + TABLE_TRANSAKSI +
                            " WHERE 1 = 0",
                    null);
        }

        if (filter == null ||
                filter.equals("Semua Transaksi")) {

            return db.rawQuery(
                    "SELECT id, jenis, nominal, kategori, " +
                            "tanggal, catatan FROM " + TABLE_TRANSAKSI +
                            " WHERE username = ? ORDER BY id DESC",
                    new String[]{username});
        }

        return db.rawQuery(
                "SELECT id, jenis, nominal, kategori, " +
                        "tanggal, catatan FROM " + TABLE_TRANSAKSI +
                        " WHERE username = ? AND jenis = ? " +
                        "ORDER BY id DESC",
                new String[]{username, filter});
    }

    // Menghitung jumlah transaksi sesuai filter
    public int getJumlahTransaksi(String filter) {

        String username = getUsernameLogin();

        if (username.isEmpty()) {
            return 0;
        }

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor;

        if (filter == null ||
                filter.equals("Semua Transaksi")) {

            cursor = db.rawQuery(
                    "SELECT COUNT(*) FROM " + TABLE_TRANSAKSI +
                            " WHERE username = ?",
                    new String[]{username});

        } else {

            cursor = db.rawQuery(
                    "SELECT COUNT(*) FROM " + TABLE_TRANSAKSI +
                            " WHERE username = ? AND jenis = ?",
                    new String[]{username, filter});
        }

        int jumlah = 0;

        if (cursor.moveToFirst()) {
            jumlah = cursor.getInt(0);
        }

        cursor.close();
        return jumlah;
    }


    // Menghapus transaksi milik akun yang sedang login
    public boolean hapusTransaksi(int idTransaksi) {

        String username = getUsernameLogin();

        if (username.isEmpty()) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        int hasil = db.delete(
                TABLE_TRANSAKSI,
                "id = ? AND username = ?",
                new String[]{
                        String.valueOf(idTransaksi),
                        username
                }
        );

        return hasil > 0;
    }


    // Mengubah transaksi milik akun yang sedang login
    public boolean updateTransaksi(
            int idTransaksi,
            String jenis,
            double nominal,
            String kategori,
            String tanggal,
            String catatan) {

        String username = getUsernameLogin();

        if (username.isEmpty()) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("jenis", jenis);
        values.put("nominal", nominal);
        values.put("kategori", kategori);
        values.put("tanggal", tanggal);
        values.put("catatan", catatan);

        int hasil = db.update(
                TABLE_TRANSAKSI,
                values,
                "id = ? AND username = ?",
                new String[]{
                        String.valueOf(idTransaksi),
                        username
                });

        return hasil > 0;
    }


}
