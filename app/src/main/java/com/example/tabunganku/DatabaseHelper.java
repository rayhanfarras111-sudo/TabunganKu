package com.example.tabunganku;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

/**
 * Database SQLite lokal: tabel users + tabel transaksi.
 * Password disimpan sebagai hash SHA-256 + salt (bukan teks asli).
 */
public class DatabaseHelper
        extends SQLiteOpenHelper {

    private static final String DB_NAME =
            "tabunganku.db";
    private static final int DB_VERSION = 2;

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper get(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    /** Data satu pengguna. */
    public static class User {
        public long id;
        public String nama;
        public String username;
        public String foto; // path file foto profil (boleh null)
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "username TEXT NOT NULL UNIQUE,"
                + "nama TEXT NOT NULL,"
                + "password TEXT NOT NULL,"
                + "salt TEXT NOT NULL,"
                + "foto TEXT)");
        db.execSQL("CREATE TABLE transaksi ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "user_id INTEGER NOT NULL,"
                + "tipe TEXT NOT NULL,"
                + "nominal INTEGER NOT NULL,"
                + "kategori TEXT NOT NULL,"
                + "detail TEXT,"
                + "catatan TEXT,"
                + "waktu INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX idx_transaksi_user ON transaksi(user_id, waktu)");

        // Akun demo + 1 transaksi contoh
        long demoId = insertUser(db, "Rayhan Farras Yuhanda", "rayhan", "12345678");
        ContentValues cv = new ContentValues();
        cv.put("user_id", demoId);
        cv.put("tipe", Transaksi.MASUK);
        cv.put("nominal", 10000);
        cv.put("kategori", "Gaji");
        cv.put("detail", "Gaji");
        cv.put("catatan", "");
        cv.put("waktu", System.currentTimeMillis());
        db.insert("transaksi", null, cv);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Migrasi database lama yang memakai kolom "name" menjadi "nama".
        if (oldVersion < 2 && tableExists(db, "users")) {
            boolean hasNama = columnExists(db, "users", "nama");
            boolean hasName = columnExists(db, "users", "name");
            if (!hasNama && hasName) {
                db.execSQL("ALTER TABLE users RENAME COLUMN name TO nama");
            } else if (!hasNama) {
                db.execSQL("ALTER TABLE users ADD COLUMN nama TEXT");
            }
        }
    }

    private static boolean tableExists(SQLiteDatabase db, String table) {
        Cursor c = db.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?",
                new String[]{table});
        try { return c.moveToFirst(); } finally { c.close(); }
    }

    private static boolean columnExists(SQLiteDatabase db, String table, String column) {
        Cursor c = db.rawQuery("PRAGMA table_info(" + table + ")", null);
        try {
            int nameIndex = c.getColumnIndex("name");
            while (c.moveToNext()) {
                if (column.equalsIgnoreCase(c.getString(nameIndex))) return true;
            }
            return false;
        } finally { c.close(); }
    }

    // ------------------------------------------------------------------
    // Password
    // ------------------------------------------------------------------
    private static String hash(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] out = md.digest((salt + password).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : out) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static String newSalt() {
        byte[] b = new byte[16];
        new SecureRandom().nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    private static long insertUser(SQLiteDatabase db, String nama, String username, String password) {
        String salt = newSalt();
        ContentValues cv = new ContentValues();
        cv.put("username", username.toLowerCase());
        cv.put("nama", nama);
        cv.put("salt", salt);
        cv.put("password", hash(password, salt));
        return db.insert("users", null, cv);
    }

    // ------------------------------------------------------------------
    // Akun
    // ------------------------------------------------------------------
    public boolean usernameAda(String username) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT 1 FROM users WHERE username = ?", new String[]{username.toLowerCase()});
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    /** @return id user baru, atau -1 kalau username sudah dipakai. */
    public long daftar(String nama, String username, String password) {
        if (usernameAda(username)) return -1;
        return insertUser(getWritableDatabase(), nama, username, password);
    }

    /** @return id user kalau cocok, atau -1 kalau salah. */
    public long login(String username, String password) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, password, salt FROM users WHERE username = ?",
                new String[]{username.toLowerCase()});
        try {
            if (!c.moveToFirst()) return -1;
            String stored = c.getString(1);
            String salt = c.getString(2);
            return stored.equals(hash(password, salt)) ? c.getLong(0) : -1;
        } finally {
            c.close();
        }
    }

    /** @return id user dari username, atau -1. */
    public long idDariUsername(String username) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id FROM users WHERE username = ?", new String[]{username.toLowerCase()});
        try {
            return c.moveToFirst() ? c.getLong(0) : -1;
        } finally {
            c.close();
        }
    }

    public boolean resetPassword(String username, String passwordBaru) {
        String salt = newSalt();
        ContentValues cv = new ContentValues();
        cv.put("salt", salt);
        cv.put("password", hash(passwordBaru, salt));
        return getWritableDatabase().update("users", cv, "username = ?",
                new String[]{username.toLowerCase()}) > 0;
    }

    public User getUser(long id) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, nama, username, foto FROM users WHERE id = ?", new String[]{String.valueOf(id)});
        try {
            if (!c.moveToFirst()) return null;
            User u = new User();
            u.id = c.getLong(0);
            u.nama = c.getString(1);
            u.username = c.getString(2);
            u.foto = c.getString(3);
            return u;
        } finally {
            c.close();
        }
    }

    /** @return false kalau username sudah dipakai orang lain. */
    public boolean updateProfil(long id, String nama, String username) {
        long other = idDariUsername(username);
        if (other != -1 && other != id) return false;
        ContentValues cv = new ContentValues();
        cv.put("nama", nama);
        cv.put("username", username.toLowerCase());
        getWritableDatabase().update("users", cv, "id = ?", new String[]{String.valueOf(id)});
        return true;
    }

    public void updateFoto(long id, String path) {
        ContentValues cv = new ContentValues();
        cv.put("foto", path);
        getWritableDatabase().update("users", cv, "id = ?", new String[]{String.valueOf(id)});
    }

    // ------------------------------------------------------------------
    // Transaksi
    // ------------------------------------------------------------------
    private static ContentValues toValues(Transaksi t) {
        ContentValues cv = new ContentValues();
        cv.put("user_id", t.userId);
        cv.put("tipe", t.tipe);
        cv.put("nominal", t.nominal);
        cv.put("kategori", t.kategori);
        cv.put("detail", t.detail);
        cv.put("catatan", t.catatan);
        cv.put("waktu", t.waktu);
        return cv;
    }

    private static Transaksi fromCursor(Cursor c) {
        Transaksi t = new Transaksi();
        t.id = c.getLong(0);
        t.userId = c.getLong(1);
        t.tipe = c.getString(2);
        t.nominal = c.getLong(3);
        t.kategori = c.getString(4);
        t.detail = c.getString(5) == null ? "" : c.getString(5);
        t.catatan = c.getString(6) == null ? "" : c.getString(6);
        t.waktu = c.getLong(7);
        return t;
    }

    private static final String KOLOM = "id, user_id, tipe, nominal, kategori, detail, catatan, waktu";

    public long tambahTransaksi(Transaksi t) {
        return getWritableDatabase().insert("transaksi", null, toValues(t));
    }

    public void ubahTransaksi(Transaksi t) {
        getWritableDatabase().update("transaksi", toValues(t), "id = ?", new String[]{String.valueOf(t.id)});
    }

    public void hapusTransaksi(long id) {
        getWritableDatabase().delete("transaksi", "id = ?", new String[]{String.valueOf(id)});
    }

    public Transaksi getTransaksi(long id) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT " + KOLOM + " FROM transaksi WHERE id = ?", new String[]{String.valueOf(id)});
        try {
            return c.moveToFirst() ? fromCursor(c) : null;
        } finally {
            c.close();
        }
    }

    /**
     * Ambil daftar transaksi milik user.
     *
     * @param tipe   "Pemasukan" / "Pengeluaran" / null (semua)
     * @param cari   kata kunci (kategori, detail, catatan) / null
     * @param dari   batas awal waktu (ms), pakai 0 untuk tanpa batas
     * @param sampai batas akhir waktu (ms), pakai Long.MAX_VALUE untuk tanpa batas
     * @param terbaru true = urut terbaru dulu
     * @param limit  jumlah maksimal, 0 = tanpa batas
     */
    public List<Transaksi> daftarTransaksi(long userId, String tipe, String cari,
                                           long dari, long sampai, boolean terbaru, int limit) {
        StringBuilder sql = new StringBuilder("SELECT " + KOLOM + " FROM transaksi WHERE user_id = ? AND waktu >= ? AND waktu <= ?");
        List<String> args = new ArrayList<>();
        args.add(String.valueOf(userId));
        args.add(String.valueOf(dari));
        args.add(String.valueOf(sampai));
        if (tipe != null) {
            sql.append(" AND tipe = ?");
            args.add(tipe);
        }
        if (cari != null && !cari.trim().isEmpty()) {
            sql.append(" AND (kategori LIKE ? OR detail LIKE ? OR catatan LIKE ?)");
            String like = "%" + cari.trim() + "%";
            args.add(like);
            args.add(like);
            args.add(like);
        }
        sql.append(" ORDER BY waktu ").append(terbaru ? "DESC" : "ASC").append(", id ").append(terbaru ? "DESC" : "ASC");
        if (limit > 0) sql.append(" LIMIT ").append(limit);

        List<Transaksi> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]));
        try {
            while (c.moveToNext()) out.add(fromCursor(c));
        } finally {
            c.close();
        }
        return out;
    }

    /** Total nominal per tipe pada rentang waktu tertentu. */
    public long total(long userId, String tipe, long dari, long sampai) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT COALESCE(SUM(nominal), 0) FROM transaksi WHERE user_id = ? AND tipe = ? AND waktu >= ? AND waktu <= ?",
                new String[]{String.valueOf(userId), tipe, String.valueOf(dari), String.valueOf(sampai)});
        try {
            return c.moveToFirst() ? c.getLong(0) : 0;
        } finally {
            c.close();
        }
    }

    public long saldo(long userId) {
        return total(userId, Transaksi.MASUK, 0, Long.MAX_VALUE) - total(userId, Transaksi.KELUAR, 0, Long.MAX_VALUE);
    }
}
