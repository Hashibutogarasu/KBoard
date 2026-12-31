package com.karasu256.kboard.features.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.karasu256.kboard.data.ConversionDriver
import com.karasu256.kboard.features.storage.PreferenceRepository

internal class DriverRegistry(
    private val preferences: PreferenceRepository,
    private val disabledKey: String = "disabled_drivers",
    private val minimumEnabled: Int = 1,
) : SettingsRepository {
    val drivers = ConversionDriver.entries

    private var saved by mutableStateOf(
        preferences.strings(disabledKey).orEmpty()
            .mapNotNull { name -> drivers.firstOrNull { it.name == name } }
            .toSet()
    )
    private var draft by mutableStateOf(saved)

    override val hasUnsavedChanges get() = draft != saved

    fun isEnabled(driver: ConversionDriver) = driver !in saved

    fun isSelected(driver: ConversionDriver) = driver !in draft

    fun canToggle(driver: ConversionDriver) = driver in draft || drivers.size - draft.size > minimumEnabled

    fun toggle(driver: ConversionDriver) {
        if (!canToggle(driver)) return
        draft = if (driver in draft) draft - driver else draft + driver
    }

    override fun save() {
        preferences.setStrings(disabledKey, draft.map { it.name }.toSet())
        saved = draft
    }

    override fun reset() {
        draft = emptySet()
        save()
    }

    override fun discard() {
        draft = saved
    }
}
