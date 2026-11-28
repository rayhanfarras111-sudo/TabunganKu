package com.example.tabunganku;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

/** Menu bawah: Beranda | Riwayat | Profil. */
public class BottomNav {

    public static final int HOME = 0;
    public static final int RIWAYAT = 1;
    public static final int PROFIL = 2;

    private static final int BIRU = 0xFF2563EB;
    private static final int ABU = 0xFF94A3B8;

    public static void pasang(final Activity a, final int aktif) {
        int[] tombol = {R.id.nav_home, R.id.nav_riwayat, R.id.nav_profil};
        int[] ikon = {R.id.nav_home_icon, R.id.nav_riwayat_icon, R.id.nav_profil_icon};
        int[] label = {R.id.nav_home_label, R.id.nav_riwayat_label, R.id.nav_profil_label};
        int[] titik = {R.id.nav_home_dot, R.id.nav_riwayat_dot, R.id.nav_profil_dot};

        for (int i = 0; i < 3; i++) {
            final int tujuan = i;
            boolean on = (i == aktif);
            ImageView iv = (ImageView) a.findViewById(ikon[i]);
            TextView tv = (TextView) a.findViewById(label[i]);
            View dot = a.findViewById(titik[i]);

            iv.setColorFilter(on ? BIRU : ABU, PorterDuff.Mode.SRC_IN);
            tv.setTextColor(on ? BIRU : ABU);
            tv.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
            dot.setVisibility(on ? View.VISIBLE : View.INVISIBLE);

            a.findViewById(tombol[i]).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pindah(a, aktif, tujuan);
                }
            });
        }
    }

    private static void pindah(Activity a, int dari, int ke) {
        if (dari == ke) return;
        Class<?> kelas = ke == HOME ? HomeActivity.class
                : ke == RIWAYAT ? RiwayatActivity.class
                : ProfilActivity.class;
        Intent i = new Intent(a, kelas);
        if (ke == HOME) {
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        }
        a.startActivity(i);
        a.overridePendingTransition(0, 0);
        if (dari != HOME) a.finish();
    }
}
