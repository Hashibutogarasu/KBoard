package com.karasu256.kboard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karasu256.kboard.R
import com.karasu256.kboard.data.ConversionDriver
import com.karasu256.kboard.data.RegisteredDriver
import com.karasu256.kboard.data.WordWeight
import com.karasu256.kboard.features.settings.appSettings
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WeightSettingsScreen(onBack: () -> Unit) {
    val settings = LocalContext.current.appSettings
    val weights = settings.weights
    val models = settings.drivers.models.associateBy { it.driver }
    var editing by remember { mutableStateOf<List<WordWeight>?>(null) }
    var filter by remember { mutableStateOf(emptySet<ConversionDriver>()) }
    editing?.let { entry ->
        WeightDialog(
            entry = entry,
            models = models,
            range = weights.range,
            onConfirm = { weights.setWeight(entry.last().id, it) },
            onDismiss = { editing = null },
        )
    }
    SettingsScreen(R.string.weight_settings, onBack, weights) {
        val shared = weights.draft.shared
        val entries = weights.draft.entries().filter { entry ->
            filter.isEmpty() || entry.any { it.model in filter }
        }
        item {
            SettingsSection(
                listOf(
                    SettingsItem(
                        icon = Icons.Outlined.Link,
                        label = stringResource(R.string.share_weights),
                        onClick = { weights.setShared(!shared) },
                        checked = shared,
                    )
                )
            )
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                models.values.forEach { model ->
                    val selected = model.driver in filter
                    FilterChip(
                        selected = selected,
                        onClick = { filter = if (selected) filter - model.driver else filter + model.driver },
                        label = { Text(stringResource(model.label)) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Rounded.Check, null) }
                        } else null,
                    )
                }
            }
        }
        if (entries.isEmpty()) {
            item { Text(stringResource(R.string.weights_empty), style = MaterialTheme.typography.bodyLarge) }
            return@SettingsScreen
        }
        item {
            SettingsSection(
                entries.map { entry ->
                    val word = entry.last()
                    val model = models.getValue(word.model)
                    SettingsItem(
                        icon = model.icon,
                        label = word.text,
                        onClick = { editing = entry },
                        onDelete = { weights.remove(word.id) },
                        description = if (shared) null else stringResource(model.label),
                        value = word.weight.toString(),
                    )
                }
            )
        }
    }
}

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
private fun Values(values: List<String>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        values.forEach { value ->
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer) {
                Text(value, Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
            }
        }
    }
}

@Composable
private fun WeightDialog(
    entry: List<WordWeight>,
    models: Map<ConversionDriver, RegisteredDriver>,
    range: IntRange,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val word = entry.last()
    var weight by remember(entry) { mutableFloatStateOf(word.weight.toFloat()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(word.text) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                entry.forEach { modelWord ->
                    WordField(R.string.model) {
                        Text(stringResource(models.getValue(modelWord.model).label))
                    }
                    WordField(R.string.word_id) { Text(modelWord.id.toString()) }
                    WordField(R.string.tokens) { Values(modelWord.tokens.map(Int::toString)) }
                }
                WordField(R.string.reading) { Text(word.reading) }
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
