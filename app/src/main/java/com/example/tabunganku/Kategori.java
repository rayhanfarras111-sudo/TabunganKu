package com.example.tabunganku;

/** Daftar kategori + sub-kategori + ikon emoji. */
public class Kategori {

    public static final String[] PEMASUKAN = {"Gaji", "Bonus", "Hadiah", "Investasi"};
    public static final String[] PENGELUARAN = {"Makan", "Belanja", "Transport", "Tagihan"};

    public static String[] daftar(String tipe) {
        return Transaksi.MASUK.equals(tipe) ? PEMASUKAN : PENGELUARAN;
    }

    public static String ikon(String kategori) {
        if (kategori == null) return "💵";
        switch (kategori) {
            case "Gaji": return "💵";
            case "Bonus": return "🎁";
            case "Hadiah": return "🧧";
            case "Investasi": return "📈";
            case "Makan": return "🍴";
            case "Belanja": return "🛍️";
            case "Transport": return "🚗";
            case "Tagihan": return "🧾";
            default: return "💰";
        }
    }

    public static String[] sub(String tipe, String kategori) {
        if (Transaksi.MASUK.equals(tipe)) {
            switch (kategori) {
                case "Gaji": return new String[]{"Gaji Pokok", "Tunjangan", "Uang Lembur"};
                case "Bonus": return new String[]{"Bonus Kinerja", "THR", "Insentif Sales"};
                case "Hadiah": return new String[]{"Hadiah / Hibah", "Pemberian Orang Tua", "Tip"};
                case "Investasi": return new String[]{"Hasil Investasi", "Deviden", "Bunga Tabungan"};
                default: return new String[]{"Pemasukan Lain"};
            }
        }
        switch (kategori) {
            case "Makan": return new String[]{"Makan & Minum", "Kopi & Teh", "Camilan"};
            case "Belanja": return new String[]{"Belanja Bulanan", "Kebutuhan Rumah", "Pakaian"};
            case "Transport": return new String[]{"Transportasi", "Bensin", "Ojek Online"};
            case "Tagihan": return new String[]{"Tagihan Listrik", "Internet & Wi-Fi", "Air PDAM", "Sewa"};
            default: return new String[]{"Pengeluaran Lain"};
        }
    }
}
