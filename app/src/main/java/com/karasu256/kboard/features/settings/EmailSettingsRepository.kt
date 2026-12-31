package com.karasu256.kboard.features.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.karasu256.kboard.data.EmailSettings
import com.karasu256.kboard.features.storage.PreferenceRepository

internal class EmailSettingsRepository(
    private val preferences: PreferenceRepository,
    private val enabledKey: String = "email_suggestions",
    private val addressesKey: String = "addresses",
) : SettingsRepository {
    var saved by mutableStateOf(
        EmailSettings(
            enabled = preferences.boolean(enabledKey) ?: false,
            addresses = preferences.strings(addressesKey).orEmpty(),
        )
    )
        private set
    var draft by mutableStateOf(saved)

    override val hasUnsavedChanges get() = draft != saved

    override fun save() {
        preferences.setBoolean(enabledKey, draft.enabled)
        preferences.setStrings(addressesKey, draft.addresses)
        saved = draft
    }

    override fun reset() {
        draft = EmailSettings()
        save()
    }

    override fun discard() {
        draft = saved
    }
}
