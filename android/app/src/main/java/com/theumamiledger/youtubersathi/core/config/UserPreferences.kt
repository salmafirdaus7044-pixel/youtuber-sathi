package com.theumamiledger.youtubersathi.core.config

import android.content.Context
import com.theumamiledger.youtubersathi.core.ui.theme.ThemeMode

class UserPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getThemeMode(): ThemeMode =
        ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.key))

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.key).apply()
    }

    companion object {
        private const val PREFS_NAME = "youtuber_sathi_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
    }
}
