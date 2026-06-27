package com.example.eventapp.ui.theme

import android.content.Context
import androidx.compose.runtime.mutableStateOf

object ThemeState {
    var isDarkTheme = mutableStateOf(false)

    private const val PREFS_NAME = "app_prefs"
    private const val KEY_DARK_THEME = "dark_theme"

    fun loadTheme(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        isDarkTheme.value = prefs.getBoolean(KEY_DARK_THEME, false)
    }

    fun setDarkTheme(context: Context, value: Boolean) {
        isDarkTheme.value = value
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_DARK_THEME, value).apply()
    }
}