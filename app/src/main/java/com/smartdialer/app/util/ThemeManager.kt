package com.smartdialer.app.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object ThemeManager {
    private const val PREFS = "theme_prefs"
    private const val KEY_NIGHT_MODE = "night_mode"
    private const val KEY_ACCENT_COLOR = "accent_color"

    enum class NightMode { LIGHT, DARK, SYSTEM }

    val accentOptions = mapOf(
        "Teal" to "#009688",
        "Indigo" to "#3F51B5",
        "Purple" to "#9C27B0",
        "Orange" to "#FF9800",
        "Red" to "#F44336",
        "Green" to "#4CAF50"
    )

    fun applyNightMode(context: Context, mode: NightMode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_NIGHT_MODE, mode.name).apply()
        AppCompatDelegate.setDefaultNightMode(
            when (mode) {
                NightMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                NightMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
                NightMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        )
    }

    fun getSavedNightMode(context: Context): NightMode {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_NIGHT_MODE, NightMode.SYSTEM.name)
        return NightMode.valueOf(saved ?: NightMode.SYSTEM.name)
    }

    fun setAccentColor(context: Context, colorHex: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_ACCENT_COLOR, colorHex).apply()
        // A full implementation applies this via a DynamicColors-style recreate() of open
        // activities, or by driving colorPrimary through a themed Resources wrapper.
        // Kept as a stored preference here; MainActivity reads it on create to tint the
        // BottomNavigationView and FAB programmatically rather than requiring per-screen
        // XML theme overlays.
    }

    fun getAccentColor(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ACCENT_COLOR, accentOptions.getValue("Teal")) ?: accentOptions.getValue("Teal")
}
