package com.example.tabunganku;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Membaca isi notifikasi m-banking (SeaBank, BRImo) dan menebak:
 * pemasukan atau pengeluaran, berapa nominalnya, dan keterangannya.
 *
 * Kelas ini murni Java (tanpa Android), supaya mudah diuji.
 * Mengembalikan null kalau notifikasinya bukan transaksi yang dikenali.
 */
public class NotifParser {

    public static class Hasil {
        public String tipe;        // "Pemasukan" atau "Pengeluaran"
        public long nominal;
        public String keterangan;  // contoh: "Transfer dari ALIA KHOIRUNISA"
    }

    private static final String MASUK = "Pemasukan";
    private static final String KELUAR = "Pengeluaran";

    // "Rp631.000" / "Rp 1.250.000,00"
    private static final Pattern POLA_RP =
            Pattern.compile("Rp\\s?([0-9][0-9.,]*)", Pattern.CASE_INSENSITIVE);

    // "sebesar 16.500" (QRIS SeaBank tidak memakai "Rp")
    private static final Pattern POLA_SEBESAR =
            Pattern.compile("sebesar\\s+([0-9][0-9.,]*)", Pattern.CASE_INSENSITIVE);

    private static final Pattern POLA_DARI =
            Pattern.compile("\\bdari\\s+(.+?)\\s*(?:\\.|$)", Pattern.CASE_INSENSITIVE);

    private static final Pattern POLA_KEPADA =
            Pattern.compile("\\bkepada\\s+(.+?)\\s+pada\\b", Pattern.CASE_INSENSITIVE);

    private static final Pattern POLA_UNTUK =
            Pattern.compile("\\buntuk\\s+(.+?),", Pattern.CASE_INSENSITIVE);

    public static Hasil baca(String judul, String isi) {

        String j = judul == null ? "" : judul.trim();
        String t = isi == null ? "" : isi.trim();
        String semua = (j + " " + t).toLowerCase(Locale.ROOT);

        String tipe;

        if (semua.contains("menerima transfer") || semua.contains("transfer masuk")) {
            tipe = MASUK;
        } else if (semua.contains("melakukan transfer")
                || semua.contains("top up")
                || semua.contains("topup")
                || semua.contains("pembayaran qris")) {
            tipe = KELUAR;
        } else {
            return null;
        }

        long nominal = ambilNominal(t);
        if (nominal <= 0) nominal = ambilNominal(j);
        if (nominal <= 0) return null;

        Hasil h = new Hasil();
        h.tipe = tipe;
        h.nominal = nominal;
        h.keterangan = buatKeterangan(tipe, j, t);
        return h;
    }

    private static long ambilNominal(String teks) {

        Matcher m = POLA_RP.matcher(teks);
        if (!m.find()) {
            m = POLA_SEBESAR.matcher(teks);
            if (!m.find()) return 0;
        }

        String angka = m.group(1);

        // buang desimal ",00" bila ada
        angka = angka.replaceAll(",\\d{1,2}$", "");
        // buang titik/koma pemisah ribuan
        angka = angka.replaceAll("[.,]", "");

        try {
            return Long.parseLong(angka);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String buatKeterangan(String tipe, String judul, String isi) {

        Matcher m;

        if (MASUK.equals(tipe)) {
            m = POLA_DARI.matcher(isi);
            if (m.find()) return "Transfer dari " + m.group(1).trim();
            return judul.isEmpty() ? "Transfer masuk" : judul;
        }

        m = POLA_KEPADA.matcher(isi);
        if (m.find()) return "Transfer ke " + m.group(1).trim();

        m = POLA_UNTUK.matcher(isi);
        if (m.find()) return "QRIS " + m.group(1).trim();

        return judul.isEmpty() ? "Pengeluaran" : judul;
    }
}
