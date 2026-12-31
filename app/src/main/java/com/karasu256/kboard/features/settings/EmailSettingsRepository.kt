package com.karasu256.kboard.features.settings

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.karasu256.kboard.data.EmailSettings

internal class EmailSettingsRepository(
    private val preferences: SharedPreferences,
    private val enabledKey: String = "email_suggestions",
    private val addressesKey: String = "addresses",
) : SettingsRepository {
    var saved by mutableStateOf(
        EmailSettings(
            enabled = preferences.getBoolean(enabledKey, false),
            addresses = preferences.getStringSet(addressesKey, null).orEmpty().toSet(),
        )
    )
        private set
    var draft by mutableStateOf(saved)

    override val hasUnsavedChanges get() = draft != saved

    override fun save() {
        preferences.edit().putBoolean(enabledKey, draft.enabled)
            .putStringSet(addressesKey, draft.addresses).apply()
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
