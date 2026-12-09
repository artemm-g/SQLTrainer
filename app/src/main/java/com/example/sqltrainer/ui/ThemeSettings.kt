package com.example.sqltrainer.ui

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

/** Выбор темы оформления. Значение хранится в отдельном файле SharedPreferences и не сбрасывается вместе с прогрессом. */
object ThemeSettings {
    const val DARK = "dark"
    const val LIGHT = "light"
    const val SYSTEM = "system"
    private const val PREFS = "ui_settings"
    private const val KEY = "theme_mode"

    fun mode(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, DARK) ?: DARK

    fun save(context: Context, mode: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, mode).apply()
        apply(context)
    }

    /** Применяет сохранённый режим; при смене режима AppCompat сам пересоздаёт открытые экраны. */
    fun apply(context: Context) {
        AppCompatDelegate.setDefaultNightMode(
            when (mode(context)) {
                LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                else -> AppCompatDelegate.MODE_NIGHT_YES
            }
        )
    }
}
