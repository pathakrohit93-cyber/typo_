package com.example.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists the user's last edit settings and active session state across app launches:
 * - Study Lamp Dark Mode (isDarkMode)
 * - Mechanical Click Sound On/Off (isSoundEnabled)
 * - Haptic Key Vibration On/Off (isVibrationEnabled)
 * - Active Ribbon Ink Color (ribbonColor)
 * - Last edited Note ID (lastNoteId) and cursor offset (lastCursorOffset)
 */
class TypewriterSettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isDarkMode: Boolean
        get() = prefs.getBoolean(KEY_DARK_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_DARK_MODE, value).apply()

    var isSoundEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUND_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_SOUND_ENABLED, value).apply()

    var isVibrationEnabled: Boolean
        get() = prefs.getBoolean(KEY_VIBRATION_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_VIBRATION_ENABLED, value).apply()

    var ribbonColor: RibbonInkColor
        get() {
            val savedName = prefs.getString(KEY_RIBBON_COLOR, RibbonInkColor.BLACK.name)
            return RibbonInkColor.fromNameOrLegacy(savedName)
        }
        set(value) = prefs.edit().putString(KEY_RIBBON_COLOR, value.name).apply()

    var paperBackground: PaperBackgroundStyle
        get() = PaperBackgroundStyle.CRISP_WHITE
        set(value) = prefs.edit().putString(KEY_PAPER_BACKGROUND, PaperBackgroundStyle.CRISP_WHITE.name).apply()

    var lastEditedNoteId: Long
        get() = prefs.getLong(KEY_LAST_NOTE_ID, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_NOTE_ID, value).apply()

    fun getLastCursorOffset(noteId: Long): Int {
        if (noteId <= 0L) return -1
        return prefs.getInt("${KEY_CURSOR_PREFIX}$noteId", -1)
    }

    fun saveLastCursorOffset(noteId: Long, cursorOffset: Int) {
        if (noteId <= 0L) return
        prefs.edit()
            .putLong(KEY_LAST_NOTE_ID, noteId)
            .putInt("${KEY_CURSOR_PREFIX}$noteId", cursorOffset)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "underwood_typewriter_settings"
        private const val KEY_DARK_MODE = "is_dark_mode"
        private const val KEY_SOUND_ENABLED = "is_sound_enabled"
        private const val KEY_VIBRATION_ENABLED = "is_vibration_enabled"
        private const val KEY_RIBBON_COLOR = "ribbon_color"
        private const val KEY_PAPER_BACKGROUND = "paper_background_style"
        private const val KEY_LAST_NOTE_ID = "last_edited_note_id"
        private const val KEY_CURSOR_PREFIX = "last_cursor_offset_"
    }
}
