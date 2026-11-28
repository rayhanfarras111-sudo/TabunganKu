package com.example.tabunganku;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/** Fungsi bantu untuk format angka, rupiah, tanggal & jam. */
public class Format {

    private static final String[] BULAN = {
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des"};

    /** 10000 -> "10.000" */
    public static String angka(long n) {
        String s = Long.toString(Math.abs(n));
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (int i = s.length() - 1; i >= 0; i--) {
            sb.append(s.charAt(i));
            count++;
            if (count % 3 == 0 && i > 0) sb.append('.');
        }
        sb.reverse();
        return (n < 0 ? "-" : "") + sb;
    }

    /** 10000 -> "Rp10.000" */
    public static String rupiah(long n) {
        return (n < 0 ? "-Rp" : "Rp") + angka(Math.abs(n));
    }

    public static String tanggal(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        return c.get(Calendar.DAY_OF_MONTH) + " " + BULAN[c.get(Calendar.MONTH)] + " " + c.get(Calendar.YEAR);
    }

    public static String bulanTahun(int year, int month) {
        return BULAN[month] + " " + year;
    }

    public static String jam(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        int offset = TimeZone.getDefault().getRawOffset() / 3600000;
        String zona = offset == 7 ? "WIB" : offset == 8 ? "WITA" : offset == 9 ? "WIT" : "";
        String t = String.format(Locale.US, "%02d.%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
        return zona.isEmpty() ? t : t + " " + zona;
    }

    public static String sapaan() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String waktu;
        if (h >= 4 && h < 11) waktu = "pagi";
        else if (h >= 11 && h < 15) waktu = "siang";
        else if (h >= 15 && h < 18) waktu = "sore";
        else waktu = "malam";
        return "Halo, selamat " + waktu + "! 👋";
    }

    public static long awalBulan(int year, int month) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month, 1, 0, 0, 0);
        return c.getTimeInMillis();
    }

    public static long akhirBulan(int year, int month) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month, 1, 0, 0, 0);
        c.add(Calendar.MONTH, 1);
        return c.getTimeInMillis() - 1;
    }
}
