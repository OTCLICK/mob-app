package com.example.mobapp.data

import android.content.Context
import android.content.SharedPreferences

class SharedPrefsRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)

    fun setEmail(email: String) {
        prefs.edit().putString("email", email).apply()
    }

    fun getEmail(): String? = prefs.getString("email", null)

    fun setFontSize(size: Int) {
        prefs.edit().putInt("font_size", size).apply()
    }

    fun getFontSize(): Int = prefs.getInt("font_size", 14)

    fun setLastBackupTime(time: Long) {
        prefs.edit().putLong("last_backup_time", time).apply()
    }
}