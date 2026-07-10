package com.example.ui.util

import android.content.Context
import android.content.SharedPreferences

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("plantia_prefs", Context.MODE_PRIVATE)

    var isOnboardingCompleted: Boolean
        get() = prefs.getBoolean("onboarding_completed", false)
        set(value) = prefs.edit().putBoolean("onboarding_completed", value).apply()

    var isPremium: Boolean
        get() = prefs.getBoolean("is_premium", false)
        set(value) = prefs.edit().putBoolean("is_premium", value).apply()

    var lastTestedBitmap: String?
        get() = prefs.getString("last_bitmap_key", null)
        set(value) = prefs.edit().putString("last_bitmap_key", value).apply()

    var isDarkTheme: Boolean
        get() = prefs.getBoolean("is_dark_theme", false)
        set(value) = prefs.edit().putBoolean("is_dark_theme", value).apply()
}
