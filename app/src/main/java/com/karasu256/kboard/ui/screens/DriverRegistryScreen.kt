package com.karasu256.kboard.ui.screens

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.karasu256.kboard.R
import com.karasu256.kboard.features.settings.appSettings

@Composable
internal fun DriverRegistryScreen(onBack: () -> Unit) {
    val registry = LocalContext.current.appSettings.drivers
    SettingsScreen(R.string.driver_registry, onBack, registry) {
        items(registry.categories) { category ->
            val items = category.map { registered ->
                SettingsItem(
                    registered.icon,
                    stringResource(registered.label),
                    onClick = { registry.toggle(registered.driver) },
                    checked = registry.isSelected(registered.driver),
                    enabled = registry.canToggle(registered.driver),
                    description = registered.description?.let { stringResource(it) },
                )
            }
            SettingsSection(items)
        }
    }
}
