package com.shinprogram.keyboard.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.app.AppCompatActivity
import com.shinprogram.keyboard.R
import com.shinprogram.keyboard.data.AppPreferences

class OnboardingActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)
        AppPreferences.init(this)

        findViewById<View>(R.id.onb_enable).setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        findViewById<View>(R.id.onb_pick).setOnClickListener {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }
        findViewById<View>(R.id.onb_settings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.onb_stickers).setOnClickListener {
            startActivity(Intent(this, StickerStudioActivity::class.java))
        }
        findViewById<View>(R.id.onb_dismiss).setOnClickListener {
            AppPreferences.onboarded = true
            finish()
        }
    }
}
