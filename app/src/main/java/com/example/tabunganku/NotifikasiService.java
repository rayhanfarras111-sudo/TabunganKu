package com.example.tabunganku;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import androidx.core.app.NotificationCompat;

/**
 * Membaca notifikasi dari aplikasi bank (SeaBank, BRImo). Kalau isinya
 * transaksi, TabunganKu menampilkan notifikasi usulan. Transaksi baru
 * disimpan setelah pengguna mengetuk dan menyetujuinya.
 */
public class NotifikasiService extends NotificationListenerService {

    private static final String TAG = "NOTIF_BANK";

    private static final String PKG_SEABANK = "id.co.bankbkemobile.digitalbank";
    private static final String PKG_BRIMO = "id.co.bri.brimo";

    private static final String CHANNEL_ID = "usulan_transaksi";

    // Mencegah usulan ganda kalau bank memperbarui notifikasi yang sama.
    private static String sigTerakhir = "";
    private static long waktuTerakhir = 0;

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {

        if (sbn == null) return;

        String pkg = sbn.getPackageName();

        if (!PKG_SEABANK.equals(pkg) && !PKG_BRIMO.equals(pkg)) return;

        Notification n = sbn.getNotification();
        if (n == null || n.extras == null) return;

        Bundle e = n.extras;

        String judul = teks(e.getCharSequence(Notification.EXTRA_TITLE));
        String isi = teks(e.getCharSequence(Notification.EXTRA_BIG_TEXT));

        if (isi.isEmpty()) {
            isi = teks(e.getCharSequence(Notification.EXTRA_TEXT));
        }

        // Untuk uji coba: lihat di Logcat dengan filter NOTIF_BANK.
        // Hapus baris ini kalau sudah selesai, karena isinya data keuangan.
        Log.d(TAG, pkg + " | " + judul + " | " + isi);

        if (!new Session(this).isLoggedIn()) return;

        NotifParser.Hasil hasil = NotifParser.baca(judul, isi);
        if (hasil == null) return;

        String sig = pkg + "|" + judul + "|" + isi;
        long sekarang = System.currentTimeMillis();

        if (sig.equals(sigTerakhir) && sekarang - waktuTerakhir < 15000) return;

        sigTerakhir = sig;
        waktuTerakhir = sekarang;

        tampilkanUsulan(hasil);
    }

    private void tampilkanUsulan(NotifParser.Hasil hasil) {

        NotificationManager nm =
                (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        if (nm == null) return;

        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Usulan transaksi",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            nm.createNotificationChannel(channel);
        }

        int id = (int) (System.currentTimeMillis() & 0x7FFFFFFF);

        Intent buka = new Intent(this, KonfirmasiNotifActivity.class);
        buka.putExtra(KonfirmasiNotifActivity.EXTRA_TIPE, hasil.tipe);
        buka.putExtra(KonfirmasiNotifActivity.EXTRA_NOMINAL, hasil.nominal);
        buka.putExtra(KonfirmasiNotifActivity.EXTRA_KET, hasil.keterangan);
        buka.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        PendingIntent pi = PendingIntent.getActivity(
                this,
                id,
                buka,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String judul = (Transaksi.MASUK.equals(hasil.tipe)
                ? "Pemasukan " : "Pengeluaran ")
                + Format.rupiah(hasil.nominal) + " terdeteksi";

        NotificationCompat.Builder b =
                new NotificationCompat.Builder(this, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_bell)
                        .setContentTitle(judul)
                        .setContentText(hasil.keterangan + " - ketuk untuk menyimpan")
                        .setContentIntent(pi)
                        .setAutoCancel(true);

        nm.notify(id, b.build());
    }

    private static String teks(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }
}
