package com.karasu256.kboard.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.karasu256.kboard.R
import com.karasu256.kboard.data.ConversionDriver
import com.karasu256.kboard.data.WordWeight
import com.karasu256.kboard.features.settings.appSettings
import kotlin.math.roundToInt

@Composable
internal fun WeightSettingsScreen(onBack: () -> Unit) {
    val weights = LocalContext.current.appSettings.weights
    var editing by remember { mutableStateOf<WordWeight?>(null) }
    editing?.let { word ->
        WeightDialog(
            word = word,
            model = modelName(word.model),
            range = weights.range,
            onConfirm = { weights.setWeight(word.id, it) },
            onDismiss = { editing = null },
        )
    }
    SettingsScreen(R.string.weight_settings, onBack, weights) {
        val words = weights.draft.words
        if (words.isEmpty()) {
            item { Text(stringResource(R.string.weights_empty), style = MaterialTheme.typography.bodyLarge) }
        }
        words.groupBy { it.model }.forEach { (model, entries) ->
            item {
                val name = modelName(model)
                val icon = if (model == ConversionDriver.ShuntiIME) Icons.Outlined.Keyboard
                else Icons.Outlined.AutoAwesome
                SettingsSection(
                    entries.map { word ->
                        SettingsItem(
                            icon = icon,
                            label = word.text,
                            onClick = { editing = word },
                            onDelete = { weights.remove(word.id) },
                            description = name,
                            value = word.weight.toString(),
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun modelName(model: ConversionDriver) = stringResource(
    if (model == ConversionDriver.ShuntiIME) R.string.shunti_ime_driver else R.string.real_time_driver
)

@Composable
private fun WordField(label: Int, content: @Composable () -> Unit) {
    ListItem(
        headlineContent = content,
        overlineContent = { Text(stringResource(label)) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeightDialog(
    word: WordWeight,
    model: String,
    range: IntRange,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var weight by remember(word) { mutableFloatStateOf(word.weight.toFloat()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(word.text) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                WordField(R.string.model) { Text(model) }
                WordField(R.string.reading) { Text(word.reading) }
                WordField(R.string.word_id) { Text(word.id.toString()) }
                WordField(R.string.tokens) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        word.tokens.forEach { token ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(token.toString(), Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
                WordField(R.string.weight) { Text(weight.roundToInt().toString()) }
                Slider(
                    value = weight,
                    onValueChange = { weight = it },
                    valueRange = range.first.toFloat()..range.last.toFloat(),
                    steps = range.last - range.first - 1,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm(weight.roundToInt())
                onDismiss()
            }) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
