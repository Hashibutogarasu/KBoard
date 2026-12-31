package com.karasu256.kboard.features.settings

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal class ConversionSettingsRepository(
    private val preferences: SharedPreferences,
    private val emailKey: String = "email_suggestions",
    private val addressesKey: String = "addresses",
) : SettingsRepository {
    var saved by mutableStateOf(preferences.getBoolean(emailKey, false))
        private set
    var draft by mutableStateOf(saved)
    val addresses: Set<String> get() = preferences.getStringSet(addressesKey, null).orEmpty()

    fun addAddress(address: String) {
        preferences.edit().putStringSet(addressesKey, addresses + address).apply()
        draft = true
        save()
    }

    override val hasUnsavedChanges get() = draft != saved

    override fun save() {
        preferences.edit().putBoolean(emailKey, draft).apply()
        saved = draft
    }

    override fun reset() {
        preferences.edit().remove(addressesKey).apply()
        draft = false
        save()
    }

    override fun discard() {
        draft = saved
    }
}
