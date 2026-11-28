package com.example.tabunganku;

import android.content.Context;
import android.content.SharedPreferences;

/** Menyimpan siapa yang sedang login (SharedPreferences). */
public class Session {

    private final SharedPreferences prefs;

    public Session(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(
                        "tabunganku_session",
                        Context.MODE_PRIVATE);
    }

    public void login(long userId, String username) {
        prefs.edit()
                .putLong("user_id", userId)
                .putString("last_user", username)
                .apply();
    }

    public void logout() {
        prefs.edit().remove("user_id").apply();
    }

    public boolean isLoggedIn() {
        return prefs.getLong("user_id", -1) > 0;
    }

    public long getUserId() {

        return prefs.getLong("user_id", -1);
    }

    /** Username terakhir yang berhasil login (dipakai untuk login biometrik). */
    public String getLastUsername() {
        return prefs.getString("last_user", null);
    }

    public void setLastUsername(String username) {
        prefs.edit().putString("last_user", username).apply();
    }

    public boolean isSaldoTersembunyi() {
        return prefs.getBoolean("hide_saldo", false);
    }

    public void setSaldoTersembunyi(boolean hide) {
        prefs.edit().putBoolean("hide_saldo", hide).apply();
    }
}
