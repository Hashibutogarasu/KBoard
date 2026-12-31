package com.karasu256.kboard.features.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.karasu256.kboard.data.ThemeSettings
import com.karasu256.kboard.features.storage.PreferenceRepository

internal class ThemeSettingsRepository(
    private val preferences: PreferenceRepository,
    private val primaryKey: String = "primary",
    private val secondaryKey: String = "secondary",
) : SettingsRepository {
    var saved by mutableStateOf(
        ThemeSettings(
            primary = preferences.int(primaryKey),
            secondary = preferences.int(secondaryKey),
        )
    )
        private set
    var draft by mutableStateOf(saved)

    override val hasUnsavedChanges get() = draft != saved

    override fun save() {
        preferences.setInt(primaryKey, draft.primary)
        preferences.setInt(secondaryKey, draft.secondary)
        saved = draft
    }

    override fun reset() {
        draft = ThemeSettings()
        save()
    }

    override fun discard() {
        draft = saved
    }
}
