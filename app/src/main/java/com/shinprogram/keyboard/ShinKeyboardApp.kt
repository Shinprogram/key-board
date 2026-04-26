package com.shinprogram.keyboard

import android.app.Application
import com.shinprogram.keyboard.data.AppPreferences

class ShinKeyboardApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppPreferences.init(this)
    }
}
