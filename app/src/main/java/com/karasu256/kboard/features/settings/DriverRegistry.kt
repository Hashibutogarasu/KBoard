package com.karasu256.kboard.features.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.karasu256.kboard.R
import com.karasu256.kboard.api.CandidateCoreDriver
import com.karasu256.kboard.api.ConversionCorrectionDriver
import com.karasu256.kboard.data.ConversionDriver
import com.karasu256.kboard.data.DriverSettings
import com.karasu256.kboard.data.RegisteredDriver
import com.karasu256.kboard.features.correction.ReadingCorrectionDriver
import com.karasu256.kboard.features.mozc.MozcDriver
import com.karasu256.kboard.features.realtime.ZenzDriver
import com.karasu256.kboard.features.shuntiime.ShuntiIMEDriver
import com.karasu256.kboard.features.storage.DriverSettingsRepository
import com.karasu256.kboard.realtime.IAIRealtimeDriver

internal class DriverRegistry(
    private val repository: DriverSettingsRepository,
    private val minimumCores: Int = 1,
    drivers: List<RegisteredDriver> = listOf(
        RegisteredDriver(
            ConversionDriver.Mozc,
            MozcDriver::class.java,
            Icons.Outlined.Translate,
            R.string.mozc_driver,
        ),
        RegisteredDriver(
            ConversionDriver.RealTime,
            ZenzDriver::class.java,
            Icons.Outlined.AutoAwesome,
            R.string.zenz_driver,
            R.string.real_time_driver_description,
        ),
        RegisteredDriver(
            ConversionDriver.ShuntiIME,
            ShuntiIMEDriver::class.java,
            Icons.Outlined.Keyboard,
            R.string.shunti_ime_driver,
            enabledByDefault = false,
        ),
        RegisteredDriver(
            ConversionDriver.Correction,
            ReadingCorrectionDriver::class.java,
            Icons.Outlined.Rule,
            R.string.correction_driver,
            R.string.correction_driver_description,
        ),
    ),
    interfaces: List<Class<*>> = listOf(
        CandidateCoreDriver::class.java,
        IAIRealtimeDriver::class.java,
        ConversionCorrectionDriver::class.java,
    ),
) : SettingsRepository {
    private val grouped =
        drivers.groupBy { driver -> interfaces.firstOrNull { it.isAssignableFrom(driver.type) } }
    private val cores = grouped[CandidateCoreDriver::class.java].orEmpty().map { it.driver }
    private val defaults = DriverSettings(drivers.associate { it.driver to it.enabledByDefault })
    val categories = grouped.values.toList()
    val models = grouped[IAIRealtimeDriver::class.java].orEmpty()

    private var saved by mutableStateOf(restore(repository.load()))
    private var draft by mutableStateOf(saved)

    override val hasUnsavedChanges get() = draft != saved

    fun isEnabled(driver: ConversionDriver) = saved.states[driver] == true

    fun isSelected(driver: ConversionDriver) = draft.states[driver] == true

    fun canToggle(driver: ConversionDriver) =
        !isSelected(driver) || driver !in cores || enabledCores(draft) > minimumCores

    fun toggle(driver: ConversionDriver) {
        if (!canToggle(driver)) return
        draft = draft.copy(states = draft.states + (driver to !isSelected(driver)))
    }

    override fun save() {
        repository.save(draft)
        saved = draft
    }

    override fun reset() {
        draft = defaults
        save()
    }

    override fun discard() {
        draft = saved
    }

    private fun restore(stored: DriverSettings): DriverSettings {
        val settings = DriverSettings(defaults.states + stored.states)
        if (enabledCores(settings) >= minimumCores) return settings
        return DriverSettings(settings.states + defaults.states.filterKeys { it in cores })
    }

    private fun enabledCores(settings: DriverSettings) = cores.count { settings.states[it] == true }
}
