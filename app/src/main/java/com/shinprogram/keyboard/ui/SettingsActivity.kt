package com.shinprogram.keyboard.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SeekBarPreference
import androidx.preference.SwitchPreferenceCompat
import com.shinprogram.keyboard.R
import com.shinprogram.keyboard.data.AppPreferences

class SettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.settings_container, SettingsFragment())
                .commit()
        }
    }

    class SettingsFragment : PreferenceFragmentCompat() {
        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            setPreferencesFromResource(R.xml.preferences, rootKey)
            // Keep AppPreferences in sync with whatever the framework's
            // Preference store has stored, since we use a custom backing store.
            findPreference<ListPreference>("input_mode")?.setOnPreferenceChangeListener { _, value ->
                AppPreferences.inputMode = com.shinprogram.keyboard.engine.InputMode.fromName(value as String)
                true
            }
            findPreference<SwitchPreferenceCompat>("number_row")?.setOnPreferenceChangeListener { _, value ->
                AppPreferences.showNumberRow = value as Boolean
                true
            }
            findPreference<SeekBarPreference>("keyboard_height_dp")?.setOnPreferenceChangeListener { _, value ->
                AppPreferences.keyboardHeightDp = value as Int
                true
            }
            findPreference<SeekBarPreference>("key_radius_dp")?.setOnPreferenceChangeListener { _, value ->
                AppPreferences.keyRadiusDp = value as Int
                true
            }
            findPreference<SwitchPreferenceCompat>("key_border")?.setOnPreferenceChangeListener { _, value ->
                AppPreferences.keyBorder = value as Boolean
                true
            }
            findPreference<ListPreference>("theme")?.setOnPreferenceChangeListener { _, value ->
                AppPreferences.theme = value as String
                true
            }
            findPreference<SwitchPreferenceCompat>("haptic_feedback")?.setOnPreferenceChangeListener { _, value ->
                AppPreferences.hapticFeedback = value as Boolean
                true
            }
            findPreference<SwitchPreferenceCompat>("popup_preview")?.setOnPreferenceChangeListener { _, value ->
                AppPreferences.popupPreview = value as Boolean
                true
            }
        }

        override fun onResume() {
            super.onResume()
            // Reflect current state in the preference UI.
            findPreference<ListPreference>("input_mode")?.value = AppPreferences.inputMode.name
            findPreference<SwitchPreferenceCompat>("number_row")?.isChecked = AppPreferences.showNumberRow
            findPreference<SeekBarPreference>("keyboard_height_dp")?.value = AppPreferences.keyboardHeightDp
            findPreference<SeekBarPreference>("key_radius_dp")?.value = AppPreferences.keyRadiusDp
            findPreference<SwitchPreferenceCompat>("key_border")?.isChecked = AppPreferences.keyBorder
            findPreference<ListPreference>("theme")?.value = AppPreferences.theme
            findPreference<SwitchPreferenceCompat>("haptic_feedback")?.isChecked = AppPreferences.hapticFeedback
            findPreference<SwitchPreferenceCompat>("popup_preview")?.isChecked = AppPreferences.popupPreview
        }

        @Suppress("UNUSED_PARAMETER")
        private fun bind(pref: Preference?) { /* placeholder for future */ }
    }
}
