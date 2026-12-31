package com.karasu256.kboard.features.settings

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit

internal class ConversionSettingsRepository(
    private val preferences: SharedPreferences,
    private val halfWidthSpaceKey: String = "half_width_space",
) : SettingsRepository {
    var saved by mutableStateOf(preferences.getBoolean(halfWidthSpaceKey, true))
        private set
    var draft by mutableStateOf(saved)

    override val hasUnsavedChanges get() = draft != saved

    override fun save() {
        preferences.edit { putBoolean(halfWidthSpaceKey, draft) }
        saved = draft
    }

    override fun reset() {
        draft = true
        save()
    }

    override fun discard() {
        draft = saved
    }
}
