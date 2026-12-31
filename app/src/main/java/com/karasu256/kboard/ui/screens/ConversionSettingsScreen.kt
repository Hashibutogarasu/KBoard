package com.karasu256.kboard.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.karasu256.kboard.R
import com.karasu256.kboard.features.settings.appSettings

@Composable
internal fun ConversionSettingsScreen(onBack: () -> Unit, onEnableEmail: () -> Unit) {
    val repository = LocalContext.current.appSettings.conversion
    SettingsScreen(R.string.conversion, onBack, repository) {
        item {
            SettingsSection(
                listOf(
                    SettingsItem(
                        Icons.Outlined.Email,
                        R.string.email_address,
                        onClick = {
                            repository.draft = !repository.draft
                            if (repository.draft) onEnableEmail()
                        },
                        checked = repository.draft,
                    )
                )
            )
        }
    }
}
