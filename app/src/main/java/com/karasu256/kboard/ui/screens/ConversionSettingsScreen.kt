package com.karasu256.kboard.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.karasu256.kboard.R

@Composable
internal fun ConversionSettingsScreen(onBack: () -> Unit, onOpenEmail: () -> Unit) {
    SettingsScreen(R.string.conversion, onBack) {
        item {
            SettingsSection(
                listOf(SettingsItem(Icons.Outlined.Email, stringResource(R.string.email_suggestions), onOpenEmail))
            )
        }
    }
}
