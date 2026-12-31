package com.karasu256.kboard.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.karasu256.kboard.R
import com.karasu256.kboard.features.settings.appSettings
import com.karasu256.kboard.ui.components.ConfirmDialog

@Composable
internal fun AdvancedSettingsScreen(onBack: () -> Unit) {
    val settings = LocalContext.current.appSettings
    var confirming by remember { mutableStateOf(false) }
    SettingsScreen(R.string.advanced_settings, onBack) {
        item {
            SettingsSection(
                listOf(
                    SettingsItem(Icons.Outlined.RestartAlt, stringResource(R.string.reset_settings), { confirming = true })
                )
            )
        }
    }
    if (confirming) {
        ConfirmDialog(
            title = R.string.reset_settings,
            confirm = R.string.reset,
            onConfirm = settings::reset,
            onDismiss = { confirming = false },
        )
    }
}
