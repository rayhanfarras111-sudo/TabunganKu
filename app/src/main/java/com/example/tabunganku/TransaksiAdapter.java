package com.example.tabunganku;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Adapter RecyclerView untuk daftar transaksi (juga menampilkan kartu "kosong" kalau tidak ada data). */
public class TransaksiAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TIPE_ITEM = 0;
    private static final int TIPE_KOSONG = 1;

    private final Activity activity;
    private final TransaksiUi.Aksi aksi; // null = tanpa tombol Edit/Hapus
    private List<Transaksi> data = new ArrayList<Transaksi>();
    private String judulKosong = "";
    private String isiKosong = "";

    public TransaksiAdapter(Activity activity, TransaksiUi.Aksi aksi) {
        this.activity = activity;
        this.aksi = aksi;
    }

    public void setData(List<Transaksi> baru, String judulKosong, String isiKosong) {
        this.data = baru;
        this.judulKosong = judulKosong;
        this.isiKosong = isiKosong;
        notifyDataSetChanged();
    }

    /** ViewHolder untuk satu kartu transaksi. */
    static class ItemHolder extends RecyclerView.ViewHolder {
        ItemHolder(View itemView) {
            super(itemView);
        }
    }

    /** ViewHolder untuk kartu "kosong". */
    static class KosongHolder extends RecyclerView.ViewHolder {
        KosongHolder(View itemView) {
            super(itemView);
        }
    }

    @Override
    public int getItemViewType(int position) {
        return data.isEmpty() ? TIPE_KOSONG : TIPE_ITEM;
    }

    @Override
    public int getItemCount() {
        return data.isEmpty() ? 1 : data.size();
    }

    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        if (viewType == TIPE_KOSONG) {
            return new KosongHolder(TransaksiUi.buatKosong(activity, parent));
        }
        View v = LayoutInflater.from(activity).inflate(R.layout.item_transaksi, parent, false);
        RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Math.round(12 * activity.getResources().getDisplayMetrics().density);
        v.setLayoutParams(lp);
        return new ItemHolder(v);
    }

    @Override
    public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof KosongHolder) {
            TransaksiUi.isiKosong(holder.itemView, judulKosong, isiKosong);
        } else {
            TransaksiUi.isi(activity, holder.itemView, data.get(position), aksi);
        }
    }
}