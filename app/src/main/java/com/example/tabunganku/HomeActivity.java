package com.example.tabunganku;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.initialization.InitializationStatus;
import com.google.android.gms.ads.initialization.OnInitializationCompleteListener;

import java.util.Calendar;
import java.util.List;

/** Beranda: saldo, ringkasan bulan ini, transaksi terbaru (RecyclerView), dan banner AdMob. */
public class HomeActivity extends BaseActivity {

    // ID banner UJI dari Google. Ganti dengan ID unit iklan asli saat rilis.
    private static final String ID_BANNER = "ca-app-pub-3940256099942544/6300978111";

    private TextView txtSaldo, txtMasuk, txtKeluar, txtGreeting;
    private ImageView imgAvatar, btnEyeSaldo;
    private RecyclerView listTerbaru;
    private TransaksiAdapter adapter;
    private View dotNotif;
    private AdView adView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!wajibLogin()) return;
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 100);
        }
        setContentView(R.layout.activity_home);
        aturInsets();
        BottomNav.pasang(this, BottomNav.HOME);

        txtSaldo = (TextView) findViewById(R.id.txt_saldo);
        txtMasuk = (TextView) findViewById(R.id.txt_masuk);
        txtKeluar = (TextView) findViewById(R.id.txt_keluar);
        txtGreeting = (TextView) findViewById(R.id.txt_greeting);
        imgAvatar = (ImageView) findViewById(R.id.img_avatar);
        btnEyeSaldo = (ImageView) findViewById(R.id.btn_eye_saldo);
        listTerbaru = (RecyclerView) findViewById(R.id.list_terbaru);
        dotNotif = findViewById(R.id.dot_notif);

        // RecyclerView + Adapter (tanpa tombol Edit/Hapus di Beranda)
        adapter = new TransaksiAdapter(this, null);
        listTerbaru.setLayoutManager(new LinearLayoutManager(this));
        listTerbaru.setNestedScrollingEnabled(false);
        listTerbaru.setAdapter(adapter);

        pasangIklan();

        btnEyeSaldo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                session.setSaldoTersembunyi(!session.isSaldoTersembunyi());
                tampilkanSaldo();
            }
        });

        findViewById(R.id.btn_tambah).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(HomeActivity.this, TransaksiActivity.class));
            }
        });

        findViewById(R.id.btn_lihat_semua).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(HomeActivity.this, RiwayatActivity.class));
            }
        });

        findViewById(R.id.btn_bell).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dotNotif.setVisibility(View.GONE);
                new AlertDialog.Builder(HomeActivity.this)
                        .setTitle("🔔 Notifikasi")
                        .setMessage("Belum ada notifikasi baru.\n\nCatat transaksimu secara rutin ya supaya keuanganmu tetap terkontrol!")
                        .setPositiveButton("Oke", null)
                        .show();
            }
        });
    }

    /** Menyiapkan SDK AdMob dan memuat banner di bagian bawah Beranda. */
    private void pasangIklan() {
        MobileAds.initialize(this, new OnInitializationCompleteListener() {
            @Override
            public void onInitializationComplete(InitializationStatus initializationStatus) {
            }
        });

        adView = new AdView(this);
        adView.setAdUnitId(ID_BANNER);
        adView.setAdSize(AdSize.BANNER);

        FrameLayout wadah = (FrameLayout) findViewById(R.id.banner_container);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        wadah.addView(adView, lp);

        adView.loadAd(new AdRequest.Builder().build());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adView != null) adView.resume();
        if (!session.isLoggedIn()) return;
        muatData();
    }

    @Override
    protected void onPause() {
        if (adView != null) adView.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (adView != null) adView.destroy();
        super.onDestroy();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }

    private void tampilkanSaldo() {
        boolean sembunyi = session.isSaldoTersembunyi();
        txtSaldo.setText(sembunyi ? "Rp ••••••" : Format.rupiah(db.saldo(userId)));
        btnEyeSaldo.setImageResource(sembunyi ? R.drawable.ic_eye_off : R.drawable.ic_eye);
    }

    private void muatData() {
        tampilkanAvatar(imgAvatar, db.getUser(userId));
        txtGreeting.setText(Format.sapaan());
        tampilkanSaldo();

        Calendar c = Calendar.getInstance();
        long awal = Format.awalBulan(c.get(Calendar.YEAR), c.get(Calendar.MONTH));
        long akhir = Format.akhirBulan(c.get(Calendar.YEAR), c.get(Calendar.MONTH));
        txtMasuk.setText(Format.rupiah(db.total(userId, Transaksi.MASUK, awal, akhir)));
        txtKeluar.setText(Format.rupiah(db.total(userId, Transaksi.KELUAR, awal, akhir)));

        List<Transaksi> data = db.daftarTransaksi(userId, null, null, 0, Long.MAX_VALUE, true, 3);
        adapter.setData(data,
                "Belum ada transaksi",
                "Tekan tombol Tambah Transaksi untuk mencatat pemasukan atau pengeluaran pertamamu.");
    }
}