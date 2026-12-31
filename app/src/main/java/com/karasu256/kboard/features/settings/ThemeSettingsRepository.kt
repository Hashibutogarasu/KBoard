package com.karasu256.kboard.features.settings

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.karasu256.kboard.data.ThemeSettings

internal class ThemeSettingsRepository(
    private val preferences: SharedPreferences,
    private val primaryKey: String = "primary",
    private val secondaryKey: String = "secondary",
) : SettingsRepository {
    var saved by mutableStateOf(
        ThemeSettings(
            primary = preferences.color(primaryKey),
            secondary = preferences.color(secondaryKey),
        )
    )
        private set
    var draft by mutableStateOf(saved)

    override val hasUnsavedChanges get() = draft != saved

    override fun save() {
        val editor = preferences.edit()
        editor.putColor(primaryKey, draft.primary)
        editor.putColor(secondaryKey, draft.secondary)
        editor.apply()
        saved = draft
    }

    override fun reset() {
        draft = ThemeSettings()
        save()
    }

    override fun discard() {
        draft = saved
    }

    private fun SharedPreferences.color(key: String) = if (contains(key)) getInt(key, 0) else null

    private fun SharedPreferences.Editor.putColor(key: String, color: Int?) {
        if (color == null) remove(key) else putInt(key, color)
    }
}
