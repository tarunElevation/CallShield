package com.callshield.app

import android.content.Context
import android.content.SharedPreferences

class PreferenceManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("CallShieldPrefs", Context.MODE_PRIVATE)

    var isAutoDetectEnabled: Boolean
        get() = prefs.getBoolean("auto_detect", true)
        set(value) = prefs.edit().putBoolean("auto_detect", value).apply()

    var isBeepEnabled: Boolean
        get() = prefs.getBoolean("beep_enabled", true)
        set(value) = prefs.edit().putBoolean("beep_enabled", value).apply()

    var isUpdatesEnabled: Boolean
        get() = prefs.getBoolean("updates_enabled", true)
        set(value) = prefs.edit().putBoolean("updates_enabled", value).apply()

    var audioSource: Int
        get() = prefs.getInt("audio_source", 1)
        set(value) = prefs.edit().putInt("audio_source", value).apply()
}
