package com.example.tabunganku;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    EditText etUsername, etPassword;
    Button btnLogin;
    TextView tvRegister;

    DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvRegister = findViewById(R.id.tvRegister);

        databaseHelper = new DatabaseHelper(this);

        btnLogin.setOnClickListener(v -> {
            String username =
                    etUsername.getText().toString().trim();
            String password =
                    etPassword.getText().toString().trim();

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this,
                        "Username dan password harus diisi",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            boolean cocok =
                    databaseHelper.cekLogin(username, password);

            if (cocok) {
                Toast.makeText(this,
                        "Login berhasil!",
                        Toast.LENGTH_SHORT).show();

                // Menyimpan username yang sedang login
                getSharedPreferences("ProfilTabunganKu", MODE_PRIVATE)
                        .edit()
                        .putString("username_login", username)
                        .apply();


                Intent intent = new Intent(
                        MainActivity.this, HomeActivity.class);
                startActivity(intent);
            } else {
                Toast.makeText(this,
                        "Username atau password salah",
                        Toast.LENGTH_SHORT).show();
            }
        });

        tvRegister.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }
}
