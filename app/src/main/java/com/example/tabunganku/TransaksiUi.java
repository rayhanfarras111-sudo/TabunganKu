package com.example.tabunganku;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

/** Mengisi tampilan kartu transaksi dan kartu kosong (dipakai oleh TransaksiAdapter). */
public class TransaksiUi {

    public interface Aksi {
        void onEdit(Transaksi t);

        void onHapus(Transaksi t);
    }

    /**
     * Mengisi satu kartu transaksi.
     * @param aksi kalau null, tombol Edit/Hapus disembunyikan.
     */
    public static void isi(Activity a, View v, final Transaksi t, final Aksi aksi) {
        String judul = (t.detail == null || t.detail.isEmpty()) ? t.kategori : t.detail;
        ((TextView) v.findViewById(R.id.txt_ikon)).setText(Kategori.ikon(t.kategori));
        ((TextView) v.findViewById(R.id.txt_judul)).setText(judul);
        ((TextView) v.findViewById(R.id.txt_badge)).setText(t.kategori);
        ((TextView) v.findViewById(R.id.txt_info)).setText(
                t.tipe + " • " + Format.tanggal(t.waktu) + " • " + Format.jam(t.waktu));

        TextView nominal = (TextView) v.findViewById(R.id.txt_nominal);
        if (t.isMasuk()) {
            nominal.setText("+ " + Format.rupiah(t.nominal));
            nominal.setTextColor(a.getColor(R.color.blue));
            // wajib di-reset karena RecyclerView memakai ulang tampilan
            v.findViewById(R.id.txt_ikon).setBackgroundResource(R.drawable.bg_icon_tile);
        } else {
            nominal.setText("- " + Format.rupiah(t.nominal));
            nominal.setTextColor(a.getColor(R.color.red));
            v.findViewById(R.id.txt_ikon).setBackgroundResource(R.drawable.bg_icon_tile_red);
        }

        View rowAksi = v.findViewById(R.id.row_aksi);
        if (aksi != null) {
            rowAksi.setVisibility(View.VISIBLE);
            v.findViewById(R.id.btn_edit).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    aksi.onEdit(t);
                }
            });
            v.findViewById(R.id.btn_hapus).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    aksi.onHapus(t);
                }
            });
        } else {
            rowAksi.setVisibility(View.GONE);
        }
    }

    public static View buatKosong(Activity a, ViewGroup parent) {
        return LayoutInflater.from(a).inflate(R.layout.item_kosong, parent, false);
    }

    public static void isiKosong(View v, String judul, String isi) {
        ((TextView) v.findViewById(R.id.txt_kosong_judul)).setText(judul);
        ((TextView) v.findViewById(R.id.txt_kosong_isi)).setText(isi);
    }
}