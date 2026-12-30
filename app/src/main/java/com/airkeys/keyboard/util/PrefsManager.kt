package com.airkeys.keyboard.util

import android.content.Context
import android.content.SharedPreferences

class PrefsManager(context: Context) {

    val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var themeMode: Int
        get() = prefs.getInt(KEY_THEME, THEME_AUTO)
        set(value) = prefs.edit().putInt(KEY_THEME, value).apply()

    var heightLevel: Int
        get() = prefs.getInt(KEY_HEIGHT, 1) // 0=Compact, 1=Standard, 2=Tall
        set(value) = prefs.edit().putInt(KEY_HEIGHT, value.coerceIn(0, 2)).apply()

    var showEmojiStrip: Boolean
        get() = prefs.getBoolean(KEY_EMOJI_STRIP, true)
        set(value) = prefs.edit().putBoolean(KEY_EMOJI_STRIP, value).apply()

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTICS, value).apply()

    var hapticStrength: Int
        get() = prefs.getInt(KEY_HAPTIC_STRENGTH, 1) // 0=Light, 1=Medium, 2=Strong
        set(value) = prefs.edit().putInt(KEY_HAPTIC_STRENGTH, value.coerceIn(0, 2)).apply()

    var soundsEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUNDS, false)
        set(value) = prefs.edit().putBoolean(KEY_SOUNDS, value).apply()

    var popupsEnabled: Boolean
        get() = prefs.getBoolean(KEY_POPUPS, true)
        set(value) = prefs.edit().putBoolean(KEY_POPUPS, value).apply()

    var autoCapsEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_CAPS, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_CAPS, value).apply()

    var doubleSpacePeriodEnabled: Boolean
        get() = prefs.getBoolean(KEY_DOUBLE_SPACE, true)
        set(value) = prefs.edit().putBoolean(KEY_DOUBLE_SPACE, value).apply()

    fun getKeyboardHeightDp(): Int = when (heightLevel) {
        0 -> 208
        2 -> 252
        else -> 228
    }

    companion object {
        const val PREFS_NAME = "airkeys_prefs"
        const val THEME_AUTO = 0
        const val THEME_LIGHT = 1
        const val THEME_DARK = 2

        const val KEY_THEME = "theme_mode"
        const val KEY_HEIGHT = "height_level"
        const val KEY_EMOJI_STRIP = "show_emoji_strip"
        const val KEY_HAPTICS = "haptics_enabled"
        const val KEY_HAPTIC_STRENGTH = "haptic_strength"
        const val KEY_SOUNDS = "sounds_enabled"
        const val KEY_POPUPS = "popups_enabled"
        const val KEY_AUTO_CAPS = "auto_caps_enabled"
        const val KEY_DOUBLE_SPACE = "double_space_period"
    }
}
