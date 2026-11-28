package com.example.tabunganku;

import android.annotation.TargetApi;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Halaman Login (halaman pertama yang terbuka). */
public class MainActivity extends BaseActivity {

    private EditText etUsername;
    private EditText etPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Sudah login sebelumnya? Langsung ke Beranda.
        if (session.isLoggedIn() && db.getUser(session.getUserId()) != null) {
            startActivity(new Intent(this, HomeActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);
        aturInsets();

        etUsername = (EditText) findViewById(R.id.et_username);
        etPassword = (EditText) findViewById(R.id.et_password);
        pasangMata(etPassword, (ImageView) findViewById(R.id.btn_eye));

        Button btnLogin = (Button) findViewById(R.id.btn_login);
        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prosesLogin();
            }
        });

        etPassword.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    prosesLogin();
                    return true;
                }
                return false;
            }
        });

        findViewById(R.id.btn_daftar).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, RegisterActivity.class));
            }
        });

        findViewById(R.id.btn_lupa).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialogLupaPassword();
            }
        });

        findViewById(R.id.btn_biometrik).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loginBiometrik();
            }
        });
    }

    private void prosesLogin() {
        String user = etUsername.getText().toString().trim();
        String pass = etPassword.getText().toString();
        if (user.isEmpty() || pass.isEmpty()) {
            toast("Username dan password wajib diisi.");
            return;
        }
        long id = db.login(user, pass);
        if (id == -1) {
            toast("Username atau password salah.");
            return;
        }
        masuk(id, user);
    }

    private void masuk(long id, String username) {
        session.login(id, username.toLowerCase());
        Intent i = new Intent(this, HomeActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    // ------------------------------------------------------------------
    // Lupa password (offline: reset langsung di perangkat)
    // ------------------------------------------------------------------
    private void dialogLupaPassword() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), 0);

        final EditText etUser = new EditText(this);
        etUser.setHint("Username");
        etUser.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        etUser.setText(etUsername.getText().toString().trim());
        box.addView(etUser);

        final EditText etBaru = new EditText(this);
        etBaru.setHint("Password baru (min. 8 karakter)");
        etBaru.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        box.addView(etBaru);

        new AlertDialog.Builder(this)
                .setTitle("Reset Password")
                .setMessage("Aplikasi ini bekerja offline, jadi password direset langsung di perangkat ini.")
                .setView(box)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Reset", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String u = etUser.getText().toString().trim();
                        String p = etBaru.getText().toString();
                        if (u.isEmpty() || !db.usernameAda(u)) {
                            toast("Username tidak ditemukan.");
                        } else if (p.length() < 8) {
                            toast("Password baru minimal 8 karakter.");
                        } else {
                            db.resetPassword(u, p);
                            toast("Password berhasil diubah. Silakan login.");
                        }
                    }
                })
                .show();
    }

    // ------------------------------------------------------------------
    // Biometrik (sidik jari / wajah) — Android 9 ke atas
    // ------------------------------------------------------------------
    private void loginBiometrik() {
        final String terakhir = session.getLastUsername();
        if (terakhir == null) {
            toast("Login manual sekali dulu, setelah itu biometrik bisa dipakai.");
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            toast("Biometrik butuh Android 9 ke atas.");
            return;
        }
        tampilkanBiometrik(terakhir);
    }

    @TargetApi(Build.VERSION_CODES.P)
    private void tampilkanBiometrik(final String username) {
        try {
            BiometricPrompt prompt = new BiometricPrompt.Builder(this)
                    .setTitle("Login TabunganKu")
                    .setSubtitle("Masuk sebagai @" + username)
                    .setNegativeButton("Batal", getMainExecutor(), new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            // dibatalkan pengguna
                        }
                    })
                    .build();

            prompt.authenticate(new CancellationSignal(), getMainExecutor(),
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                            long id = db.idDariUsername(username);
                            if (id == -1) {
                                toast("Akun tidak ditemukan.");
                            } else {
                                masuk(id, username);
                            }
                        }

                        @Override
                        public void onAuthenticationError(int errorCode, CharSequence errString) {
                            // 5 = dibatalkan sistem, 10 = dibatalkan pengguna
                            if (errorCode != 5 && errorCode != 10) {
                                toast("Biometrik tidak tersedia: " + errString);
                            }
                        }
                    });
        } catch (Exception e) {
            toast("Biometrik belum bisa dipakai di perangkat ini.");
        }
    }
}
