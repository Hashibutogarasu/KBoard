package com.karasu256.kboard.features.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.karasu256.kboard.features.storage.PreferenceRepository

internal class KeyboardSettingsRepository(
    private val preferences: PreferenceRepository,
    private val conversionKey: String = "english_conversion",
) : SettingsRepository {
    var saved by mutableStateOf(preferences.boolean(conversionKey) ?: false)
        private set
    var draft by mutableStateOf(saved)

    override val hasUnsavedChanges get() = draft != saved

    override fun save() {
        preferences.setBoolean(conversionKey, draft)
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
