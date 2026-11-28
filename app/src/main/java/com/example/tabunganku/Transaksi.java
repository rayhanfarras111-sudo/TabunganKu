package com.example.tabunganku;

/** Model satu transaksi keuangan. */
public class Transaksi {
    public static final String MASUK = "Pemasukan";
    public static final String KELUAR = "Pengeluaran";

    public long id;
    public long userId;
    public String tipe = MASUK;
    public long nominal;
    public String kategori = "Gaji";
    public String detail = "";
    public String catatan = "";
    public long waktu = System.currentTimeMillis();

    public boolean isMasuk() {
        return MASUK.equals(tipe);
    }
}
