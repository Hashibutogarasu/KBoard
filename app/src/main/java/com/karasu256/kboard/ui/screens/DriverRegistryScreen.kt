package com.karasu256.kboard.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.karasu256.kboard.R
import com.karasu256.kboard.data.ConversionDriver
import com.karasu256.kboard.features.settings.appSettings

@Composable
internal fun DriverRegistryScreen(onBack: () -> Unit) {
    val registry = LocalContext.current.appSettings.drivers
    SettingsScreen(R.string.driver_registry, onBack, registry) {
        item {
            val items = registry.drivers.map { driver ->
                val (icon, label) = when (driver) {
                    ConversionDriver.Mozc -> Icons.Outlined.Translate to R.string.mozc_driver
                    ConversionDriver.RealTime -> Icons.Outlined.AutoAwesome to R.string.real_time_driver
                }
                SettingsItem(
                    icon,
                    stringResource(label),
                    onClick = { registry.toggle(driver) },
                    checked = registry.isSelected(driver),
                    enabled = registry.canToggle(driver),
                    description = when (driver) {
                        ConversionDriver.Mozc -> null
                        ConversionDriver.RealTime -> stringResource(R.string.real_time_driver_description)
                    },
                )
            }
            SettingsSection(items)
        }
    }
}
