package com.karasu256.kboard.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.karasu256.kboard.R
import com.karasu256.kboard.features.settings.appSettings

@Composable
internal fun EmailSettingsScreen(onBack: () -> Unit, onAddAccount: () -> Unit) {
    val repository = LocalContext.current.appSettings.email
    val settings = repository.draft
    SettingsScreen(R.string.email_suggestions, onBack, repository) {
        item {
            SettingsSection(
                listOf(
                    SettingsItem(
                        Icons.Outlined.Email,
                        stringResource(R.string.email_address),
                        onClick = { repository.draft = settings.copy(enabled = !settings.enabled) },
                        checked = settings.enabled,
                    )
                )
            )
        }
        item {
            val accounts = settings.addresses.sorted().map { address ->
                SettingsItem(
                    Icons.Outlined.AccountCircle,
                    address,
                    onClick = {},
                    onDelete = { repository.draft = settings.copy(addresses = settings.addresses - address) },
                )
            }
            val add = SettingsItem(Icons.Outlined.PersonAdd, stringResource(R.string.add_account), onAddAccount)
            SettingsSection(accounts + add)
        }
    }
}
