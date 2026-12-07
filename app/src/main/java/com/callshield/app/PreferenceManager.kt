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

    fun level(src: Int): Int = prefs.getInt("level_$src", -1)

    fun recommended(): Int {
        val order = listOf(6, 1, 7, 5, 9)
        val best = order.filter { level(it) >= 200 }.maxByOrNull { level(it) }
        return best ?: order.firstOrNull { level(it) < 0 } ?: 6
    }

    // A silent call switches to the next source to try.
    fun saveLevel(src: Int, amp: Int) {
        prefs.edit().putInt("level_$src", amp).apply()
        if (amp < 200) audioSource = recommended()
    }

    var appLock: Boolean
        get() = prefs.getBoolean("app_lock", false)
        set(v) = prefs.edit().putBoolean("app_lock", v).apply()

    var keepDays: Int
        get() = prefs.getInt("keep_days", 0)
        set(v) = prefs.edit().putInt("keep_days", v).apply()

    var excluded: String
        get() = prefs.getString("excluded", "") ?: ""
        set(v) = prefs.edit().putString("excluded", v).apply()

    var audioSource: Int
        get() = prefs.getInt("audio_source", 6)
        set(value) = prefs.edit().putInt("audio_source", value).apply()
}
