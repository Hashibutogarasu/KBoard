package com.karasu256.kboard.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karasu256.kboard.R
import com.karasu256.kboard.features.settings.SettingsRepository
import com.karasu256.kboard.ui.components.ConfirmDialog

internal data class SettingsItem(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val iconTint: Color? = null,
    val checked: Boolean? = null,
    val onDelete: (() -> Unit)? = null,
    val enabled: Boolean = true,
    val description: String? = null,
    val value: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(
    @StringRes title: Int,
    onBack: (() -> Unit)? = null,
    repository: SettingsRepository? = null,
    content: LazyListScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val unsaved = repository?.hasUnsavedChanges == true
    var resetting by remember { mutableStateOf(false) }
    var discarding by remember { mutableStateOf(false) }
    BackHandler(enabled = unsaved) { discarding = true }
    if (repository != null && resetting) {
        ConfirmDialog(
            title = R.string.reset_settings,
            confirm = R.string.reset,
            onConfirm = repository::reset,
            onDismiss = { resetting = false },
        )
    }
    if (repository != null && onBack != null && discarding) {
        ConfirmDialog(
            title = R.string.discard_changes,
            confirm = R.string.discard,
            onConfirm = {
                repository.discard()
                onBack()
            },
            onDismiss = { discarding = false },
        )
    }
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colors.surfaceContainer,
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(title)) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = { if (unsaved) discarding = true else onBack() }) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)
                            )
                        }
                    }
                },
                actions = {
                    if (repository != null) {
                        IconButton(onClick = repository::save, enabled = unsaved) {
                            Icon(Icons.Outlined.Save, stringResource(R.string.save))
                        }
                        IconButton(onClick = { resetting = true }) {
                            Icon(Icons.Outlined.RestartAlt, stringResource(R.string.reset))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surfaceContainer,
                    scrolledContainerColor = colors.surfaceContainer,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@Composable
internal fun SettingsSection(items: List<SettingsItem>) {
    Surface(shape = MaterialTheme.shapes.large, color = Color.Transparent) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items.forEach { item ->
                Surface(
                    onClick = item.onClick,
                    enabled = item.enabled,
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    ListItem(
                        modifier = Modifier.heightIn(min = 72.dp),
                        headlineContent = {
                            Text(
                                item.label, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        },
                        supportingContent = item.description?.let { description -> { Text(description) } },
                        leadingContent = {
                            Icon(
                                item.icon, null, tint = item.iconTint ?: LocalContentColor.current
                            )
                        },
                        trailingContent = item.checked?.let { checked ->
                            {
                                Switch(
                                    checked = checked,
                                    onCheckedChange = { item.onClick() },
                                    enabled = item.enabled,
                                )
                            }
                        } ?: item.onDelete?.let { delete ->
                            {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    item.value?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                                    IconButton(onClick = delete) {
                                        Icon(Icons.Outlined.Delete, stringResource(R.string.delete))
                                    }
                                }
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }
        }
    }
}
