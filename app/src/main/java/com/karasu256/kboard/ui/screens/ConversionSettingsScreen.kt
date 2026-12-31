package com.karasu256.kboard.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.SpaceBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.karasu256.kboard.R
import com.karasu256.kboard.features.settings.appSettings

@Composable
internal fun ConversionSettingsScreen(onBack: () -> Unit, onOpenEmail: () -> Unit) {
    val repository = LocalContext.current.appSettings.conversion
    SettingsScreen(R.string.conversion, onBack, repository) {
        item {
            SettingsSection(
                listOf(
                    SettingsItem(
                        Icons.Outlined.SpaceBar,
                        stringResource(R.string.always_half_width_space),
                        onClick = { repository.draft = !repository.draft },
                        checked = repository.draft,
                    )
                )
            )
        }
        item {
            SettingsSection(
                listOf(SettingsItem(Icons.Outlined.Email, stringResource(R.string.email_suggestions), onOpenEmail))
            )
        }
    }
}
