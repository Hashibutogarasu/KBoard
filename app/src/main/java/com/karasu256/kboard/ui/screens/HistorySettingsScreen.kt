package com.karasu256.kboard.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.StarOutline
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
internal fun HistorySettingsScreen(onBack: () -> Unit) {
    val settings = LocalContext.current.appSettings
    var clearingEmoji by remember { mutableStateOf(false) }
    var clearingSymbols by remember { mutableStateOf(false) }
    val emoji = stringResource(R.string.emoji_history)
    val symbols = stringResource(R.string.symbol_history)
    SettingsScreen(R.string.history, onBack) {
        item {
            SettingsSection(
                listOf(
                    SettingsItem(
                        Icons.Outlined.EmojiEmotions,
                        emoji,
                        onClick = { clearingEmoji = true },
                        onDelete = { clearingEmoji = true },
                    ),
                    SettingsItem(
                        Icons.Outlined.StarOutline,
                        symbols,
                        onClick = { clearingSymbols = true },
                        onDelete = { clearingSymbols = true },
                    ),
                )
            )
        }
    }
    if (clearingEmoji) {
        ConfirmDialog(
            title = R.string.clear_emoji_history,
            confirm = R.string.delete,
            onConfirm = settings.emojiHistory::clear,
            onDismiss = { clearingEmoji = false },
        )
    }
    if (clearingSymbols) {
        ConfirmDialog(
            title = R.string.clear_symbol_history,
            confirm = R.string.delete,
            onConfirm = settings.symbolHistory::clear,
            onDismiss = { clearingSymbols = false },
        )
    }
}
