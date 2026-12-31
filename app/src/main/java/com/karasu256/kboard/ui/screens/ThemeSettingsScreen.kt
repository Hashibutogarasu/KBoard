package com.karasu256.kboard.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.skydoves.colorpicker.compose.BrightnessSlider
import com.github.skydoves.colorpicker.compose.HsvColorPicker
import com.github.skydoves.colorpicker.compose.rememberColorPickerController
import com.karasu256.kboard.R
import com.karasu256.kboard.features.settings.appSettings

private enum class ThemeColor { Primary, Secondary }

@Composable
internal fun ThemeSettingsScreen(onBack: () -> Unit) {
    val repository = LocalContext.current.appSettings.theme
    var editing by remember { mutableStateOf<ThemeColor?>(null) }
    val primary = repository.draft.primary?.let(::Color) ?: MaterialTheme.colorScheme.primary
    val secondary = repository.draft.secondary?.let(::Color) ?: MaterialTheme.colorScheme.secondary
    SettingsScreen(R.string.theme, onBack, repository) {
        item {
            SettingsSection(
                listOf(
                    SettingsItem(
                        Icons.Rounded.Circle,
                        stringResource(R.string.primary_color),
                        onClick = { editing = ThemeColor.Primary },
                        iconTint = primary,
                    ),
                    SettingsItem(
                        Icons.Rounded.Circle,
                        stringResource(R.string.secondary_color),
                        onClick = { editing = ThemeColor.Secondary },
                        iconTint = secondary,
                    ),
                )
            )
        }
    }
    when (editing) {
        ThemeColor.Primary -> ColorPickerDialog(R.string.primary_color, primary, { editing = null }) {
            repository.draft = repository.draft.copy(primary = it)
        }
        ThemeColor.Secondary -> ColorPickerDialog(R.string.secondary_color, secondary, { editing = null }) {
            repository.draft = repository.draft.copy(secondary = it)
        }
        null -> Unit
    }
}

@Composable
private fun ColorPickerDialog(
    @StringRes title: Int,
    initial: Color,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val controller = rememberColorPickerController()
    var picked by remember { mutableStateOf<Color?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                HsvColorPicker(
                    modifier = Modifier.fillMaxWidth().height(240.dp),
                    controller = controller,
                    onColorChanged = { if (it.fromUser) picked = it.color },
                    initialColor = initial,
                )
                BrightnessSlider(
                    modifier = Modifier.fillMaxWidth().height(32.dp),
                    controller = controller,
                    initialColor = initial,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                picked?.let { onConfirm(it.toArgb()) }
                onDismiss()
            }) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
