package com.karasu256.kboard.features.storage

import com.karasu256.kboard.data.ConversionDriver
import com.karasu256.kboard.data.DriverSettings

class DriverSettingsRepository(
    private val preferences: PreferenceRepository,
    private val key: String = "drivers",
) {
    fun load() = DriverSettings(
        preferences.strings(key).orEmpty().mapNotNull { entry ->
            val name = entry.substringBefore('=')
            ConversionDriver.entries.firstOrNull { it.name == name }
                ?.let { it to entry.substringAfter('=').toBoolean() }
        }.toMap()
    )

    fun save(settings: DriverSettings) {
        preferences.setStrings(key, settings.states.map { (driver, enabled) -> "${driver.name}=$enabled" }.toSet())
    }
}
