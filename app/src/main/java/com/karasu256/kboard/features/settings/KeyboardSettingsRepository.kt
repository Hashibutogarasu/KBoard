package com.karasu256.kboard.features.settings

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit

internal class KeyboardSettingsRepository(
    private val preferences: SharedPreferences,
    private val conversionKey: String = "english_conversion",
) : SettingsRepository {
    var saved by mutableStateOf(preferences.getBoolean(conversionKey, false))
        private set
    var draft by mutableStateOf(saved)

    override val hasUnsavedChanges get() = draft != saved

    override fun save() {
        preferences.edit { putBoolean(conversionKey, draft) }
        saved = draft
    }

    override fun reset() {
        draft = false
        save()
    }

    override fun discard() {
        draft = saved
    }
}
