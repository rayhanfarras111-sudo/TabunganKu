package com.example.tabunganku;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import java.io.File;

/** Dasar semua halaman: koneksi database, sesi login, dan penyesuaian status bar. */
public abstract class BaseActivity extends Activity {

    protected DatabaseHelper db;
    protected Session session;
    protected long userId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = DatabaseHelper.get(this);
        session = new Session(this);
        userId = session.getUserId();
    }

    /** Halaman yang butuh login: kalau belum login, lempar ke halaman login. */
    protected boolean wajibLogin() {
        if (!session.isLoggedIn()) {
            keLogin();
            return false;
        }
        return true;
    }

    protected void keLogin() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    protected void keHome() {
        Intent i = new Intent(this, HomeActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    /**
     * Beri jarak aman dari status bar / navigation bar / keyboard.
     * View root harus punya id "root"; kalau ada bottom_nav, ia yang dapat jarak bawah.
     */
    protected void aturInsets() {
        final View root = findViewById(R.id.root);
        if (root == null) return;
        final View nav = findViewById(R.id.bottom_nav);
        final int rl = root.getPaddingLeft();
        final int rt = root.getPaddingTop();
        final int rr = root.getPaddingRight();
        final int rb = root.getPaddingBottom();
        final int nb = nav == null ? 0 : nav.getPaddingBottom();

        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            @SuppressWarnings("deprecation")
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int l = insets.getSystemWindowInsetLeft();
                int t = insets.getSystemWindowInsetTop();
                int r = insets.getSystemWindowInsetRight();
                int b = insets.getSystemWindowInsetBottom();
                if (nav != null) {
                    v.setPadding(rl + l, rt + t, rr + r, rb);
                    nav.setPadding(nav.getPaddingLeft(), nav.getPaddingTop(), nav.getPaddingRight(), nb + b);
                } else {
                    v.setPadding(rl + l, rt + t, rr + r, rb + b);
                }
                return insets;
            }
        });
        root.requestApplyInsets();
    }

    protected void toast(String pesan) {
        Toast.makeText(this, pesan, Toast.LENGTH_SHORT).show();
    }

    protected int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    /** Tampilkan / sembunyikan isi kolom password. */
    protected void pasangMata(final EditText et, final ImageView mata) {
        mata.setOnClickListener(new View.OnClickListener() {
            boolean tampil = false;

            @Override
            public void onClick(View v) {
                tampil = !tampil;
                et.setTransformationMethod(tampil
                        ? HideReturnsTransformationMethod.getInstance()
                        : PasswordTransformationMethod.getInstance());
                et.setSelection(et.getText().length());
                mata.setImageResource(tampil ? R.drawable.ic_eye_off : R.drawable.ic_eye);
            }
        });
    }


    protected void tampilkanAvatar(ImageView iv, DatabaseHelper.User user) {
        if (user != null && user.foto != null) {
            File f = new File(user.foto);
            if (f.exists()) {
                Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath());
                if (bmp != null) {
                    iv.setImageBitmap(bmp);
                    return;
                }
            }
        }
        iv.setImageResource(R.drawable.ic_avatar_default);
    }
}
