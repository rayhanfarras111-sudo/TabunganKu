package com.example.tabunganku;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Membaca TOTAL pengeluaran dan menebak kategori dari teks hasil OCR struk.
 *
 * Kelas ini Java murni (tanpa dependensi Android) supaya mudah diuji.
 *
 * Cara kerja singkat:
 *  1. Baris-baris hasil OCR disusun ulang berdasarkan posisinya di foto, sehingga
 *     label "TOTAL" dan angkanya kembali satu baris walau ML Kit memisahkannya
 *     ke blok yang berbeda.
 *  2. Setiap baris diberi skor sebagai label total (GRAND TOTAL > TOTAL > JUMLAH),
 *     baris SUBTOTAL / TOTAL ITEM / TOTAL DISKON dan sejenisnya diabaikan.
 *  3. Hasil dicocokkan dengan TUNAI - KEMBALI. Kalau cocok, tingkat keyakinan naik.
 */
public final class StrukParser {

    private StrukParser() {
    }

    // =====================================================================
    // MODEL
    // =====================================================================

    /** Satu baris teks hasil OCR beserta posisinya pada foto. */
    public static final class Baris {
        public final String teks;
        public final int kiri;
        public final int atas;
        public final int bawah;

        public Baris(String teks, int kiri, int atas, int bawah) {
            this.teks = teks == null ? "" : teks;
            this.kiri = kiri;
            this.atas = atas;
            this.bawah = bawah;
        }

        int tengahY() {
            return (atas + bawah) / 2;
        }

        int tinggi() {
            return Math.max(1, bawah - atas);
        }
    }

    /** Hasil pembacaan struk. */
    public static final class Hasil {
        /** Total terbaca. 0 = tidak ketemu. */
        public long total = 0;
        /** true bila total berasal dari label yang jelas / cocok dengan tunai - kembali. */
        public boolean yakin = false;
        /** Penjelasan singkat dari mana total diambil (untuk ditampilkan/log). */
        public String sumber = "";
        /** Salah satu: Makan, Belanja, Transport, Tagihan. */
        public String kategori = "Belanja";
        /** Tanggal & jam di struk (ms). 0 = tidak terbaca. */
        public long waktu = 0;
        /** Nominal lain yang ada di struk (untuk tombol pilihan cepat). */
        public final List<Long> kandidat = new ArrayList<>();
    }

    private static final class Uang {
        final long nilai;
        final boolean polos; // tanpa pemisah ribuan, mis. "778600"

        Uang(long nilai, boolean polos) {
            this.nilai = nilai;
            this.polos = polos;
        }
    }

    private static final class Kand {
        final long nilai;
        final int skor;
        final String sumber;

        Kand(long nilai, int skor, String sumber) {
            this.nilai = nilai;
            this.skor = skor;
            this.sumber = sumber;
        }
    }

    // =====================================================================
    // KONSTANTA
    // =====================================================================

    private static final long MIN_TOTAL = 500;
    private static final long MAKS_TOTAL = 999_999_999L;

    // Label dibandingkan dalam bentuk huruf saja ("SUB TOTAL" -> "SUBTOTAL").
    private static final String[] BUKAN_TOTAL = {
            "SUBTOTAL", "SUBTOT", "TOTALITEM", "TOTALQTY", "TOTALDISK", "TOTALHEMAT",
            "TOTALPPN", "TOTALPAJAK", "TOTALPOTONGAN", "TOTALONGKIR", "TOTALONGKOS",
            "TOTALBARANG", "TOTALPRODUK", "TOTALPENGIRIMAN", "TOTALBIAYAPENGIRIMAN",
            "TOTALPENGHEMATAN", "TOTALSAVING", "TOTALPOIN", "TOTALPOINT",
            "TOTALSERVICE", "TOTALLAYANAN", "HARGAJUAL", "JUMLAHITEM", "JUMLAHBARANG",
            "JUMLAHQTY"
    };

    private static final String[] LABEL_A = {
            "GRANDTOTAL", "TOTALBAYAR", "TOTALPEMBAYARAN", "TOTALTAGIHAN", "TOTALBELANJA",
            "TOTALAKHIR", "TOTALTRANSAKSI", "TOTALDIBAYAR", "TOTALPEMBELIAN", "TOTALBIAYA",
            "TOTALPESANAN", "TOTALTRANSFER", "AMOUNTDUE", "TOTALAMOUNT", "NETTOTAL", "NETTO"
    };

    private static final String[] LABEL_B = {"TOTAL", "TAGIHAN"};

    private static final String[] LABEL_C = {"JUMLAHBAYAR", "JUMLAH"};

    private static final String[] KATA_TUNAI = {"TUNAI", "CASH", "BAYAR", "DIBAYAR"};
    private static final String[] KATA_KEMBALI = {"KEMBALI", "CHANGE"};

    private static final Pattern RE_RP =
            Pattern.compile("\\bRP\\.?\\s*(?=[0-9OIL])");

    // Token angka yang huruf O/I/L-nya kemungkinan salah baca dari 0/1.
    private static final Pattern RE_ANGKA_RUSAK =
            Pattern.compile("(?<![A-Z])(?=[0-9OIL.,]*[0-9])[0-9OIL][0-9OIL.,]*[0-9OIL](?![A-Z])");

    private static final Pattern RE_TANGGAL = Pattern.compile(
            "\\b\\d{1,2}[/\\-.]\\d{1,2}[/\\-.]\\d{2,4}\\b|\\b\\d{4}[/\\-]\\d{1,2}[/\\-]\\d{1,2}\\b");

    private static final Pattern RE_JAM =
            Pattern.compile("\\b\\d{1,2}:\\d{2}(?::\\d{2})?\\b");

    // 1.250.000 | 778,600 | 778600 (polos, 4-9 digit)
    private static final Pattern RE_UANG = Pattern.compile(
            "(?<![\\d.,])(\\d{1,3}(?:[.,]\\d{3})+)(?!\\d)"
                    + "|(?<![\\d.,/:\\-])(\\d{4,9})(?![\\d/:\\-])");

    private static final Pattern RE_DESIMAL = Pattern.compile("^(.+)[.,]\\d{1,2}$");

    // =====================================================================
    // PINTU MASUK
    // =====================================================================

    /**
     * @param teksMentah seluruh teks OCR (result.getText())
     * @param garis      baris-baris OCR beserta posisinya; boleh null/kosong
     */
    public static Hasil baca(String teksMentah, List<Baris> garis) {
        return baca(teksMentah, garis, System.currentTimeMillis());
    }

    /** Sama seperti di atas; {@code sekarang} dipisah supaya bisa diuji. */
    public static Hasil baca(String teksMentah, List<Baris> garis, long sekarang) {

        Hasil hasil = new Hasil();

        List<String> barisMentah = pecahBaris(teksMentah);
        List<String> barisGeo = susunBerdasarkanPosisi(garis);

        if (barisMentah.isEmpty() && barisGeo.isEmpty()) {
            return hasil;
        }

        List<Kand> kandidat = new ArrayList<>();
        List<long[]> pasanganTunai = new ArrayList<>(); // {tunai, kembali}

        if (!barisGeo.isEmpty()) {
            analisis(barisGeo, kandidat, pasanganTunai);
        }
        if (!barisMentah.isEmpty() && !barisMentah.equals(barisGeo)) {
            analisis(barisMentah, kandidat, pasanganTunai);
        }

        // TUNAI - KEMBALI
        for (long[] p : pasanganTunai) {
            long turunan = p[0] - p[1];
            if (turunan >= MIN_TOTAL && turunan <= MAKS_TOTAL) {
                kandidat.add(new Kand(turunan, 85, "tunai dikurangi kembalian"));
            }
        }

        // Gabungkan nilai yang sama.
        Map<Long, Kand> terbaik = new LinkedHashMap<>();
        Map<Long, Integer> jumlah = new HashMap<>();
        for (Kand k : kandidat) {
            Integer n = jumlah.get(k.nilai);
            jumlah.put(k.nilai, n == null ? 1 : n + 1);
            Kand lama = terbaik.get(k.nilai);
            if (lama == null || k.skor > lama.skor) {
                terbaik.put(k.nilai, k);
            }
        }

        long pilihan = 0;
        int skorPilihan = -1;
        String sumberPilihan = "";

        for (Map.Entry<Long, Kand> e : terbaik.entrySet()) {
            Kand k = e.getValue();
            int skor = k.skor + 8 * Math.min(2, jumlah.get(k.nilai) - 1);

            // Dikonfirmasi oleh tunai - kembali?
            boolean cocokTunai = false;
            for (long[] p : pasanganTunai) {
                if (p[0] - p[1] == k.nilai) {
                    cocokTunai = true;
                    break;
                }
            }
            if (cocokTunai && !"tunai dikurangi kembalian".equals(k.sumber)) {
                skor += 30;
            }

            if (skor > skorPilihan) {
                skorPilihan = skor;
                pilihan = k.nilai;
                sumberPilihan = k.sumber;
                if (cocokTunai && !"tunai dikurangi kembalian".equals(k.sumber)) {
                    sumberPilihan += " (cocok dengan tunai - kembali)";
                }
            }
        }

        // Cadangan terakhir: nominal besar yang muncul lebih dari sekali.
        if (pilihan == 0) {
            Map<Long, Integer> hitung = new HashMap<>();
            for (String b : barisMentah) {
                for (Uang u : cariUang(bersihkan(b))) {
                    if (!u.polos && u.nilai >= 1000 && u.nilai <= MAKS_TOTAL) {
                        Integer n = hitung.get(u.nilai);
                        hitung.put(u.nilai, n == null ? 1 : n + 1);
                    }
                }
            }
            for (Map.Entry<Long, Integer> e : hitung.entrySet()) {
                if (e.getValue() >= 2 && e.getKey() > pilihan) {
                    pilihan = e.getKey();
                    sumberPilihan = "nominal yang muncul berulang";
                    skorPilihan = 30;
                }
            }
        }

        hasil.total = pilihan;
        hasil.yakin = pilihan > 0 && skorPilihan >= 70;
        hasil.sumber = sumberPilihan;
        hasil.kategori = tebakKategori(barisMentah.isEmpty() ? barisGeo : barisMentah);
        hasil.waktu = cariWaktu(barisMentah, barisGeo, sekarang);
        isiKandidat(hasil, pilihan, terbaik, barisMentah, barisGeo);

        return hasil;
    }

    // =====================================================================
    // ANALISIS SATU DAFTAR BARIS
    // =====================================================================

    private static void analisis(List<String> baris, List<Kand> out, List<long[]> pasanganTunai) {

        int n = baris.size();

        String[] bersih = new String[n];
        String[] huruf = new String[n];
        Long[] murni = new Long[n];

        for (int i = 0; i < n; i++) {
            bersih[i] = bersihkan(baris.get(i));
            huruf[i] = hurufSaja(bersih[i]);
            murni[i] = angkaMurni(bersih[i]);
        }

        long tunai = 0;
        long kembali = 0;

        for (int i = 0; i < n; i++) {

            int skor = skorLabel(huruf[i]);
            boolean adaTotal = skor > 0;
            boolean kataTunai = !adaTotal && mengandung(huruf[i], KATA_TUNAI)
                    && !huruf[i].contains("TOTAL") && !huruf[i].contains("JUMLAH");
            boolean kataKembali = mengandung(huruf[i], KATA_KEMBALI);

            Long uang = uangTerakhir(bersih[i], adaTotal || kataTunai || kataKembali);

            if (kataKembali && uang != null && kembali == 0) {
                kembali = uang;
            } else if (kataTunai && uang != null && tunai == 0) {
                tunai = uang;
            }

            if (!adaTotal) {
                continue;
            }

            boolean adaRp = bersih[i].contains("RP ");
            int bonusPosisi = (i * 6) / Math.max(1, n);

            if (uang != null) {
                out.add(new Kand(uang, skor + (adaRp ? 5 : 0) + bonusPosisi,
                        "baris \"" + ringkas(baris.get(i)) + "\""));
                continue;
            }

            // Label tanpa angka: coba baris tepat di bawahnya yang isinya angka saja.
            for (int j = i + 1; j <= i + 2 && j < n; j++) {
                if (skorLabel(huruf[j]) > 0 || mengandung(huruf[j], KATA_TUNAI)
                        || mengandung(huruf[j], KATA_KEMBALI)) {
                    break;
                }
                if (murni[j] != null) {
                    if (murni[j] >= MIN_TOTAL && murni[j] <= MAKS_TOTAL) {
                        out.add(new Kand(murni[j], skor - 10 + bonusPosisi,
                                "angka di bawah label \"" + ringkas(baris.get(i)) + "\""));
                    }
                    break;
                }
            }
        }

        // ---- Kolom terpisah: deretan label, lalu deretan angka ----
        int i = 0;
        while (i < n) {
            if (murni[i] == null) {
                i++;
                continue;
            }
            int a = i;
            while (i < n && murni[i] != null) {
                i++;
            }
            int jumlahAngka = i - a;

            int c = a;
            while (c > 0 && murni[c - 1] == null && hurufSaja(bersih[c - 1]).length() > 0) {
                c--;
            }
            int jumlahLabel = a - c;

            if (jumlahLabel < jumlahAngka || jumlahAngka < 2) {
                continue;
            }

            for (int k = 0; k < jumlahAngka; k++) {
                int baris_label = a - jumlahAngka + k;
                long nilai = murni[a + k];
                String h = huruf[baris_label];
                int skor = skorLabel(h);

                if (skor > 0 && nilai >= MIN_TOTAL && nilai <= MAKS_TOTAL) {
                    out.add(new Kand(nilai, skor - 15,
                            "label dan angka terpisah (\"" + ringkas(baris.get(baris_label)) + "\")"));
                } else if (mengandung(h, KATA_KEMBALI) && kembali == 0) {
                    kembali = nilai;
                } else if (mengandung(h, KATA_TUNAI) && !h.contains("TOTAL")
                        && !h.contains("JUMLAH") && tunai == 0) {
                    tunai = nilai;
                }
            }
        }

        if (tunai > 0 && kembali > 0 && tunai > kembali) {
            pasanganTunai.add(new long[]{tunai, kembali});
        }
    }

    private static int skorLabel(String huruf) {
        for (String x : BUKAN_TOTAL) {
            if (huruf.contains(x)) {
                return 0;
            }
        }
        for (String x : LABEL_A) {
            if (huruf.contains(x)) {
                return 100;
            }
        }
        if (mengandung(huruf, KATA_TUNAI) || mengandung(huruf, KATA_KEMBALI)) {
            // "JUMLAH BAYAR" tetap dianggap label total (lemah), kata bayar lain tidak.
            return huruf.contains("JUMLAHBAYAR") ? 40 : 0;
        }
        for (String x : LABEL_B) {
            if (huruf.contains(x)) {
                return 70;
            }
        }
        for (String x : LABEL_C) {
            if (huruf.contains(x)) {
                return 40;
            }
        }
        return 0;
    }

    // =====================================================================
    // PENYUSUNAN BARIS
    // =====================================================================

    private static List<String> pecahBaris(String teks) {
        List<String> daftar = new ArrayList<>();
        if (teks == null) {
            return daftar;
        }
        for (String b : teks.split("\\r?\\n")) {
            if (!b.trim().isEmpty()) {
                daftar.add(b.trim());
            }
        }
        return daftar;
    }

    /** Gabungkan potongan teks yang sejajar secara vertikal menjadi satu baris. */
    static List<String> susunBerdasarkanPosisi(List<Baris> garis) {

        List<String> hasil = new ArrayList<>();
        if (garis == null || garis.isEmpty()) {
            return hasil;
        }

        List<Baris> urut = new ArrayList<>(garis);
        Collections.sort(urut, new Comparator<Baris>() {
            @Override
            public int compare(Baris a, Baris b) {
                return Integer.compare(a.tengahY(), b.tengahY());
            }
        });

        List<List<Baris>> baris = new ArrayList<>();
        double pusat = 0;
        double tinggi = 0;

        for (Baris b : urut) {
            if (b.teks.trim().isEmpty()) {
                continue;
            }
            boolean sebaris = false;
            if (!baris.isEmpty()) {
                double batas = 0.6 * Math.min(tinggi, b.tinggi());
                sebaris = Math.abs(b.tengahY() - pusat) <= batas;
            }
            if (sebaris) {
                List<Baris> terakhir = baris.get(baris.size() - 1);
                terakhir.add(b);
                double jml = terakhir.size();
                pusat = pusat + (b.tengahY() - pusat) / jml;
                tinggi = tinggi + (b.tinggi() - tinggi) / jml;
            } else {
                List<Baris> baru = new ArrayList<>();
                baru.add(b);
                baris.add(baru);
                pusat = b.tengahY();
                tinggi = b.tinggi();
            }
        }

        for (List<Baris> satu : baris) {
            Collections.sort(satu, new Comparator<Baris>() {
                @Override
                public int compare(Baris a, Baris b) {
                    return Integer.compare(a.kiri, b.kiri);
                }
            });
            StringBuilder sb = new StringBuilder();
            for (Baris b : satu) {
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                sb.append(b.teks.trim());
            }
            hasil.add(sb.toString());
        }
        return hasil;
    }

    // =====================================================================
    // PEMBERSIHAN & PENGAMBILAN ANGKA
    // =====================================================================

    /** Huruf besar, "Rp" dirapikan, O/I/L di dalam angka dikembalikan jadi 0/1. */
    static String perbaikiAngka(String baris) {

        String s = baris.toUpperCase();
        s = RE_RP.matcher(s).replaceAll("RP ");

        Matcher m = RE_ANGKA_RUSAK.matcher(s);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String t = m.group()
                    .replace('O', '0')
                    .replace('I', '1')
                    .replace('L', '1');
            m.appendReplacement(sb, Matcher.quoteReplacement(t));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /** perbaikiAngka + tanggal & jam dibuang (supaya tidak dikira nominal). */
    static String bersihkan(String baris) {

        String s = perbaikiAngka(baris);
        s = RE_TANGGAL.matcher(s).replaceAll(" ");
        s = RE_JAM.matcher(s).replaceAll(" ");
        return s;
    }

    private static String hurufSaja(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '0') {
                sb.append('O');
            } else if (c >= 'A' && c <= 'Z') {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static boolean mengandung(String huruf, String[] kata) {
        for (String k : kata) {
            if (huruf.contains(k)) {
                return true;
            }
        }
        return false;
    }

    private static List<Uang> cariUang(String bersih) {
        List<Uang> daftar = new ArrayList<>();
        Matcher m = RE_UANG.matcher(bersih);
        while (m.find()) {
            boolean polos = m.group(1) == null;
            String angka = (polos ? m.group(2) : m.group(1)).replace(".", "").replace(",", "");
            try {
                long nilai = Long.parseLong(angka);
                if (nilai > 0) {
                    daftar.add(new Uang(nilai, polos));
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return daftar;
    }

    /**
     * Angka terakhir di baris (angka di struk rata kanan).
     * Angka polos tanpa titik hanya dipakai bila baris punya label yang jelas atau "Rp".
     */
    private static Long uangTerakhir(String bersih, boolean adaLabel) {
        boolean izinPolos = adaLabel || bersih.contains("RP ");
        Long hasil = null;
        for (Uang u : cariUang(bersih)) {
            if (u.polos && !izinPolos) {
                continue;
            }
            if (u.nilai < MIN_TOTAL || u.nilai > MAKS_TOTAL) {
                continue;
            }
            hasil = u.nilai;
        }
        return hasil;
    }

    /** Baris yang isinya hanya angka (boleh "Rp" di depan), mis. "21.400", "0", "Rp 778.600". */
    private static Long angkaMurni(String bersih) {
        String s = bersih.replace("RP", "").replace(":", "").trim();
        if (s.isEmpty() || !s.matches("[\\d.,]+")) {
            return null;
        }
        // desimal di belakang ("1.250.000,00" -> "1.250.000", "0,00" -> "0")
        Matcher d = RE_DESIMAL.matcher(s);
        if (d.matches()) {
            s = d.group(1);
        }
        if (!s.matches("\\d{1,3}(?:[.,]\\d{3})+|\\d{1,9}")) {
            return null;
        }
        try {
            return Long.parseLong(s.replace(".", "").replace(",", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String ringkas(String s) {
        String t = s.trim();
        return t.length() > 40 ? t.substring(0, 40) + "..." : t;
    }

    // =====================================================================
    // DAFTAR PILIHAN NOMINAL
    // =====================================================================

    private static void isiKandidat(Hasil hasil, long pilihan, Map<Long, Kand> terbaik,
                                    List<String> a, List<String> b) {

        Map<Long, Integer> urutan = new LinkedHashMap<>();

        List<String> semua = new ArrayList<>(a);
        semua.addAll(b);

        for (String baris : semua) {
            for (Uang u : cariUang(bersihkan(baris))) {
                if (!u.polos && u.nilai >= 1000 && u.nilai <= MAKS_TOTAL
                        && !urutan.containsKey(u.nilai)) {
                    Kand k = terbaik.get(u.nilai);
                    urutan.put(u.nilai, k == null ? 0 : k.skor);
                }
            }
        }

        List<Map.Entry<Long, Integer>> daftar = new ArrayList<>(urutan.entrySet());
        final long dipilih = pilihan;
        Collections.sort(daftar, new Comparator<Map.Entry<Long, Integer>>() {
            @Override
            public int compare(Map.Entry<Long, Integer> x, Map.Entry<Long, Integer> y) {
                if (x.getKey() == dipilih) return -1;
                if (y.getKey() == dipilih) return 1;
                int c = Integer.compare(y.getValue(), x.getValue());
                return c != 0 ? c : Long.compare(y.getKey(), x.getKey());
            }
        });

        for (Map.Entry<Long, Integer> e : daftar) {
            if (hasil.kandidat.size() >= 5) {
                break;
            }
            hasil.kandidat.add(e.getKey());
        }
    }

    // =====================================================================
    // TANGGAL & JAM STRUK
    // =====================================================================

    private static final String NAMA_BULAN =
            "JANUARI|FEBRUARI|MARET|APRIL|MEI|JUNI|JULI|AGUSTUS|SEPTEMBER|OKTOBER|NOVEMBER|DESEMBER"
                    + "|JANUARY|FEBRUARY|MARCH|MAY|JUNE|JULY|AUGUST|OCTOBER|DECEMBER"
                    + "|JAN|FEB|MAR|APR|JUN|JUL|AGU|AGT|AUG|SEPT|SEP|OKT|OCT|NOV|DES|DEC";

    // 01.12.24 | 28/11/2026 | 28-11-2026   (grup 1-3)   atau   2024-11-28 (grup 4-6)
    private static final Pattern RE_TGL_ANGKA = Pattern.compile(
            "(?<!\\d)(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{4}|\\d{2})(?!\\d)"
                    + "|(?<!\\d)(\\d{4})[/\\-](\\d{1,2})[/\\-](\\d{1,2})(?!\\d)");

    // 28 Nov 2026 | 1 Desember 2024   (grup 1-3)
    private static final Pattern RE_TGL_NAMA = Pattern.compile(
            "(?<!\\d)(\\d{1,2})[\\s\\-./]*(" + NAMA_BULAN + ")\\b\\.?,?[\\s\\-./]*(\\d{4}|\\d{2})(?!\\d)");

    // jam tepat setelah tanggal: "-15:53", " 14.03", ", 10:45:09", " PUKUL 09.30"
    private static final Pattern RE_JAM_SETELAH = Pattern.compile(
            "^[\\s,\\-T@/]*(?:PUKUL\\s*|JAM\\s*|PKL\\.?\\s*)?([01]?\\d|2[0-3])[:.]([0-5]\\d)(?!\\d)");

    /** Ambil tanggal (+ jam bila ada) pertama yang masuk akal. 0 bila tidak ada. */
    static long cariWaktu(List<String> mentah, List<String> geo, long sekarang) {
        long w = cariWaktuDi(mentah, sekarang);
        return w != 0 ? w : cariWaktuDi(geo, sekarang);
    }

    private static long cariWaktuDi(List<String> baris, long sekarang) {

        for (String b : baris) {

            String s = perbaikiAngka(b);

            long terdekat = 0;
            int posisi = Integer.MAX_VALUE;

            Matcher m = RE_TGL_ANGKA.matcher(s);
            while (m.find()) {
                long w;
                if (m.group(1) != null) {
                    w = susunWaktu(angka(m.group(1)), angka(m.group(2)), angka(m.group(3)),
                            s.substring(m.end()), sekarang, true);
                } else {
                    w = susunWaktu(angka(m.group(6)), angka(m.group(5)), angka(m.group(4)),
                            s.substring(m.end()), sekarang, false);
                }
                if (w != 0) {
                    terdekat = w;
                    posisi = m.start();
                    break;
                }
            }

            Matcher n = RE_TGL_NAMA.matcher(s);
            while (n.find()) {
                if (n.start() >= posisi) {
                    break;
                }
                long w = susunWaktu(angka(n.group(1)), bulanDariNama(n.group(2)), angka(n.group(3)),
                        s.substring(n.end()), sekarang, false);
                if (w != 0) {
                    terdekat = w;
                    break;
                }
            }

            if (terdekat != 0) {
                return terdekat;
            }
        }
        return 0;
    }

    private static int angka(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static int bulanDariNama(String nama) {
        switch (nama.substring(0, 3)) {
            case "JAN": return 1;
            case "FEB": return 2;
            case "MAR": return 3;
            case "APR": return 4;
            case "MEI": case "MAY": return 5;
            case "JUN": return 6;
            case "JUL": return 7;
            case "AGU": case "AGT": case "AUG": return 8;
            case "SEP": return 9;
            case "OKT": case "OCT": return 10;
            case "NOV": return 11;
            case "DES": case "DEC": return 12;
            default: return -1;
        }
    }

    /**
     * Rakit tanggal + jam. Mengembalikan 0 bila tanggal tidak valid atau di masa depan.
     *
     * @param bolehTukar tanggal angka: kalau bulan > 12 dan hari <= 12 dianggap format AS (bulan/hari)
     */
    private static long susunWaktu(int hari, int bulan, int tahun, String sisa,
                                   long sekarang, boolean bolehTukar) {

        if (bolehTukar && bulan > 12 && hari >= 1 && hari <= 12) {
            int t = hari;
            hari = bulan;
            bulan = t;
        }

        if (tahun >= 0 && tahun < 100) {
            tahun += 2000;
        }

        if (hari < 1 || hari > 31 || bulan < 1 || bulan > 12 || tahun < 2010) {
            return 0;
        }

        int jam = -1;
        int menit = 0;

        Matcher j = RE_JAM_SETELAH.matcher(sisa);
        if (j.find()) {
            jam = angka(j.group(1));
            menit = angka(j.group(2));
        }

        try {
            Calendar c = Calendar.getInstance();
            c.setLenient(false);
            c.clear();
            c.set(tahun, bulan - 1, hari, jam >= 0 ? jam : 12, jam >= 0 ? menit : 0, 0);
            long ms = c.getTimeInMillis();

            if (ms > sekarang + 24L * 3600 * 1000) {
                return 0; // masa depan: pasti salah baca
            }

            // Tanpa jam di struk: kalau tanggalnya hari ini, pakai jam sekarang.
            if (jam < 0) {
                Calendar a = Calendar.getInstance();
                a.setTimeInMillis(sekarang);
                if (a.get(Calendar.YEAR) == tahun && a.get(Calendar.MONTH) == bulan - 1
                        && a.get(Calendar.DAY_OF_MONTH) == hari) {
                    return sekarang;
                }
            }
            return ms;

        } catch (IllegalArgumentException e) {
            return 0; // mis. 31 Februari
        }
    }

    // =====================================================================
    // TEBAK KATEGORI
    // =====================================================================

    private static final String[] KATA_TAGIHAN = {
            "PLN", "LISTRIK", "PDAM", "INDIHOME", "TELKOM", "TELKOMSEL", "PULSA", "TOKEN",
            "BPJS", "WIFI", "INTERNET", "ASURANSI", "CICILAN", "FIRSTMEDIA"
    };
    private static final String[] KATA_TRANSPORT = {
            "PERTAMINA", "SHELL", "SPBU", "PERTALITE", "PERTAMAX", "BENSIN", "SOLAR", "PARKIR",
            "TOL", "GOJEK", "GRAB", "MAXIM", "KRL", "COMMUTER", "TRANSJAKARTA", "KERETA", "BLUEBIRD"
    };
    private static final String[] KATA_MAKAN = {
            "RESTO", "RESTORAN", "RESTAURANT", "CAFE", "KAFE", "COFFEE", "KOPI", "WARUNG", "WARTEG",
            "BAKSO", "AYAM", "NASI", "MIE", "MAKAN", "KFC", "MCD", "MCDONALDS", "PIZZA", "BURGER",
            "STARBUCKS", "JCO", "BAKERY", "ROTI", "SATE", "SOTO", "GEPREK", "PB1", "BAKMI"
    };
    private static final String[] KATA_BELANJA = {
            "INDOMARET", "ALFAMART", "ALFAMIDI", "SUPERMARKET", "SWALAYAN", "HYPERMART", "LOTTE",
            "GIANT", "TRANSMART", "CARREFOUR", "SUPERINDO", "MINIMARKET", "TOKO", "MART", "APOTEK",
            "FARMASI", "GUARDIAN", "WATSONS"
    };

    // Nama toko / merek: bobot besar di baris mana pun, mengalahkan nama barang.
    private static final String[] MEREK = {
            "INDOMARET", "ALFAMART", "ALFAMIDI", "TRANSMART", "CARREFOUR", "SUPERINDO", "HYPERMART",
            "PERTAMINA", "SHELL", "SPBU", "GOJEK", "GRAB", "MAXIM", "BLUEBIRD",
            "KFC", "MCD", "MCDONALDS", "STARBUCKS", "JCO",
            "PLN", "INDIHOME", "TELKOM", "TELKOMSEL", "PDAM", "BPJS"
    };

    private static String tebakKategori(List<String> baris) {

        String[] nama = {"Tagihan", "Transport", "Makan", "Belanja"};
        String[][] kata = {KATA_TAGIHAN, KATA_TRANSPORT, KATA_MAKAN, KATA_BELANJA};
        int[] skor = new int[nama.length];

        for (int i = 0; i < baris.size(); i++) {
            // nama toko biasanya ada di baris-baris awal -> bobot lebih besar
            int bobot = i < 3 ? 3 : 1;
            String[] kataBaris = baris.get(i).toUpperCase().split("[^A-Z0-9]+");
            for (String w : kataBaris) {
                if (w.isEmpty()) {
                    continue;
                }
                boolean merek = false;
                for (String m : MEREK) {
                    if (w.equals(m)) {
                        merek = true;
                        break;
                    }
                }
                for (int k = 0; k < kata.length; k++) {
                    for (String x : kata[k]) {
                        if (w.equals(x)) {
                            skor[k] += merek ? 6 : bobot;
                        }
                    }
                }
            }
        }

        int terbaik = -1;
        int nilai = 0;
        for (int k = 0; k < nama.length; k++) {
            if (skor[k] > nilai) {
                nilai = skor[k];
                terbaik = k;
            }
        }
        return terbaik < 0 ? "Belanja" : nama[terbaik];
    }
}
