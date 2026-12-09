package com.example.sqltrainer

import android.app.Application
import com.example.sqltrainer.ui.ThemeSettings

class SqlTrainerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemeSettings.apply(this)
    }
}
