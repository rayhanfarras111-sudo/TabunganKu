# TabunganKu (Java)

Aplikasi pencatat keuangan Android **murni Java + XML layout + SQLite**, tanpa library tambahan.
Tampilan mengikuti screenshot: Login, Daftar, Beranda, Riwayat, Tambah/Edit Transaksi, dan Profil.
Logo TabunganKu dipakai sebagai ikon aplikasi dan di halaman Login.

## Cara menjalankan
1. Ekstrak ZIP ini.
2. Android Studio → **Open** → pilih folder `TabunganKu`.
3. Tunggu Gradle Sync selesai (butuh internet untuk pertama kali). Kalau muncul tawaran
   *Upgrade Android Gradle Plugin*, boleh diterima.
4. Pilih emulator / HP (USB debugging) → klik **Run ▶**.

## Akun demo
- Username: `rayhan`
- Password: `12345678`

Atau buat akun baru lewat **Daftar di sini**.

## Struktur kode (`com.example.tabunganku`)
| File | Fungsi |
|---|---|
| `MainActivity` | Login (+ lupa password & biometrik) |
| `RegisterActivity` | Daftar akun, indikator kekuatan password |
| `HomeActivity` | Beranda: saldo, ringkasan bulan ini, transaksi terbaru |
| `RiwayatActivity` | Filter jenis/periode, cari, urutkan, edit, hapus |
| `TransaksiActivity` | Tambah / edit transaksi |
| `ProfilActivity` | Ubah nama & username, ganti foto, keluar akun |
| `DatabaseHelper` | SQLite: tabel `users` dan `transaksi` |
| `BaseActivity`, `BottomNav`, `TransaksiUi`, `Session`, `Format`, `Kategori`, `Transaksi` | Helper |

Layout ada di `res/layout/` (`activity_main.xml`, `activity_home.xml`, `activity_riwayat.xml`,
`activity_transaksi.xml`, `activity_profil.xml`, `activity_register.xml`).

#