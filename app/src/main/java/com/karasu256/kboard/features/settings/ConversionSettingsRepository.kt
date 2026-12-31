package com.karasu256.kboard.features.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.karasu256.kboard.features.storage.PreferenceRepository

internal class ConversionSettingsRepository(
    private val preferences: PreferenceRepository,
    private val halfWidthSpaceKey: String = "half_width_space",
) : SettingsRepository {
    var saved by mutableStateOf(preferences.boolean(halfWidthSpaceKey) ?: true)
        private set
    var draft by mutableStateOf(saved)

    override val hasUnsavedChanges get() = draft != saved

    override fun save() {
        preferences.setBoolean(halfWidthSpaceKey, draft)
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
