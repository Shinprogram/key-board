package com.shinprogram.keyboard.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.shinprogram.keyboard.engine.InputMode

/**
 * Lightweight SharedPreferences wrapper for global keyboard settings. Lives
 * outside the Application class because the IME service may also access it
 * directly without instantiating the [ShinKeyboardApp].
 */
object AppPreferences {

    private const val PREFS_NAME = "shin_keyboard_prefs"

    // Keys
    private const val KEY_INPUT_MODE = "input_mode"
    private const val KEY_NUMBER_ROW = "number_row"
    private const val KEY_KEYBOARD_HEIGHT = "keyboard_height_dp"
    private const val KEY_KEY_RADIUS = "key_radius_dp"
    private const val KEY_KEY_BORDER = "key_border"
    private const val KEY_KEY_TEXT_COLOR = "key_text_color"
    private const val KEY_KEY_BG_COLOR = "key_bg_color"
    private const val KEY_THEME = "theme"
    private const val KEY_BG_URI = "bg_image_uri"
    private const val KEY_BG_BLUR = "bg_blur"
    private const val KEY_BG_ALPHA = "bg_alpha"
    private const val KEY_HAPTIC = "haptic_feedback"
    private const val KEY_POPUP = "popup_preview"
    private const val KEY_ONBOARDED = "onboarded"

    @Volatile private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs == null) {
            synchronized(this) {
                if (prefs == null) {
                    prefs = context.applicationContext
                        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                }
            }
        }
    }

    private fun p(): SharedPreferences = prefs ?: error("AppPreferences not initialized; call init(context) first.")

    // -------- Input --------

    var inputMode: InputMode
        get() = InputMode.fromName(p().getString(KEY_INPUT_MODE, InputMode.TELEX.name))
        set(value) { p().edit { putString(KEY_INPUT_MODE, value.name) } }

    // -------- Layout --------

    var showNumberRow: Boolean
        get() = p().getBoolean(KEY_NUMBER_ROW, false)
        set(value) { p().edit { putBoolean(KEY_NUMBER_ROW, value) } }

    /** Keyboard height in dp. Range 180..320, default 240. */
    var keyboardHeightDp: Int
        get() = p().getInt(KEY_KEYBOARD_HEIGHT, 240)
        set(value) { p().edit { putInt(KEY_KEYBOARD_HEIGHT, value.coerceIn(180, 320)) } }

    /** Corner radius for keys in dp. */
    var keyRadiusDp: Int
        get() = p().getInt(KEY_KEY_RADIUS, 8)
        set(value) { p().edit { putInt(KEY_KEY_RADIUS, value.coerceIn(0, 24)) } }

    var keyBorder: Boolean
        get() = p().getBoolean(KEY_KEY_BORDER, false)
        set(value) { p().edit { putBoolean(KEY_KEY_BORDER, value) } }

    // -------- Theme --------

    var theme: String
        get() = p().getString(KEY_THEME, "auto") ?: "auto"
        set(value) { p().edit { putString(KEY_THEME, value) } }

    var keyTextColor: Int
        get() = p().getInt(KEY_KEY_TEXT_COLOR, 0)
        set(value) { p().edit { putInt(KEY_KEY_TEXT_COLOR, value) } }

    var keyBgColor: Int
        get() = p().getInt(KEY_KEY_BG_COLOR, 0)
        set(value) { p().edit { putInt(KEY_KEY_BG_COLOR, value) } }

    var backgroundImageUri: String?
        get() = p().getString(KEY_BG_URI, null)
        set(value) { p().edit { putString(KEY_BG_URI, value) } }

    var backgroundBlur: Int
        get() = p().getInt(KEY_BG_BLUR, 0)
        set(value) { p().edit { putInt(KEY_BG_BLUR, value.coerceIn(0, 25)) } }

    var backgroundAlpha: Int
        get() = p().getInt(KEY_BG_ALPHA, 255)
        set(value) { p().edit { putInt(KEY_BG_ALPHA, value.coerceIn(0, 255)) } }

    // -------- Interaction --------

    var hapticFeedback: Boolean
        get() = p().getBoolean(KEY_HAPTIC, true)
        set(value) { p().edit { putBoolean(KEY_HAPTIC, value) } }

    var popupPreview: Boolean
        get() = p().getBoolean(KEY_POPUP, true)
        set(value) { p().edit { putBoolean(KEY_POPUP, value) } }

    // -------- Onboarding --------

    var onboarded: Boolean
        get() = p().getBoolean(KEY_ONBOARDED, false)
        set(value) { p().edit { putBoolean(KEY_ONBOARDED, value) } }
}
