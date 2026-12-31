package com.karasu256.kboard.features.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.karasu256.kboard.R
import com.karasu256.kboard.data.ConversionDriver
import com.karasu256.kboard.data.RegisteredDriver
import com.karasu256.kboard.features.storage.PreferenceRepository

internal class DriverRegistry(
    private val preferences: PreferenceRepository,
    private val disabledKey: String = "disabled_drivers",
    private val minimumEnabled: Int = 1,
    val drivers: List<RegisteredDriver> = listOf(
        RegisteredDriver(ConversionDriver.Mozc, Icons.Outlined.Translate, R.string.mozc_driver),
        RegisteredDriver(
            ConversionDriver.RealTime,
            Icons.Outlined.AutoAwesome,
            R.string.real_time_driver,
            R.string.real_time_driver_description,
        ),
        RegisteredDriver(
            ConversionDriver.Correction,
            Icons.Outlined.Rule,
            R.string.correction_driver,
            R.string.correction_driver_description,
            converts = false,
        ),
    ),
) : SettingsRepository {

    private var saved by mutableStateOf(
        preferences.strings(disabledKey).orEmpty()
            .mapNotNull { name -> drivers.firstOrNull { it.driver.name == name }?.driver }
            .toSet()
    )
    private var draft by mutableStateOf(saved)

    override val hasUnsavedChanges get() = draft != saved

    fun isEnabled(driver: ConversionDriver) = driver !in saved

    fun isSelected(driver: ConversionDriver) = driver !in draft

    fun canToggle(driver: ConversionDriver): Boolean {
        val converting = drivers.filter { it.converts }.map { it.driver }
        return driver in draft || driver !in converting || converting.count { it !in draft } > minimumEnabled
    }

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
