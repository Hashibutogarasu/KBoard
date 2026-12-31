package com.karasu256.kboard.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.karasu256.kboard.R
import com.karasu256.kboard.data.ClipboardEntry
import com.karasu256.kboard.data.Key as DriverKey
import com.karasu256.kboard.data.KeyboardType
import com.karasu256.kboard.data.RecentEmoji
import com.karasu256.kboard.data.Suggestion
import com.karasu256.kboard.features.emoji.EmojiCatalog
import com.karasu256.kboard.ui.components.EmojiSearch
import com.karasu256.kboard.ui.components.KeyboardToolbar
import com.karasu256.kboard.ui.theme.KBoardTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class Page { Keys, Emoji, Search, Symbols, Clipboard }

@Composable
internal fun KeyboardScreen(
    type: KeyboardType,
    composing: Boolean = false,
    suggestions: List<Suggestion> = emptyList(),
    recent: RecentEmoji = RecentEmoji(),
    onKey: (DriverKey) -> Unit = {},
    onSelect: (Suggestion) -> Unit = {},
    onPrioritize: ((Suggestion, Int) -> Unit)? = null,
    onChangeLayout: () -> Unit = {},
    onNumbers: () -> Unit = {},
    onReturn: (() -> Unit)? = null,
    conversion: Boolean = false,
    onToggleConversion: () -> Unit = {},
    recentSymbols: RecentEmoji = RecentEmoji(),
    clips: List<ClipboardEntry> = emptyList(),
    onClearClips: () -> Unit = {},
    onSettings: () -> Unit = {},
    onDeleteClip: (ClipboardEntry) -> Unit = {},
) {
    var page by remember { mutableStateOf(Page.Keys) }
    var query by remember { mutableStateOf("") }
    val assets = LocalContext.current.assets
    val catalog by produceState<EmojiCatalog?>(null, assets) {
        value = withContext(Dispatchers.IO) {
            assets.open("twemoji/emoji.tsv").bufferedReader().useLines { EmojiCatalog(it) }
        }
    }
    val searching = page == Page.Search
    val openEmoji = { page = Page.Emoji }
    val input: (DriverKey) -> Unit = if (!searching) onKey else { key ->
        when (key) {
            is DriverKey.Text -> query += key.value
            DriverKey.Backspace -> query = query.dropLast(1)
            DriverKey.DeleteWord -> query = ""
            DriverKey.Space -> query += ' '
            DriverKey.Enter -> page = Page.Emoji
            else -> Unit
        }
    }
    val keyboardLabel = stringResource(
        when (type) {
            KeyboardType.Japanese -> R.string.kana_keyboard
            KeyboardType.UsQwerty -> R.string.english
        }
    )
    val openKeys = {
        query = ""
        page = Page.Keys
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            color = if (page == Page.Emoji || page == Page.Symbols) KBoardTheme.colors.emojiBackground
            else KBoardTheme.colors.background,
            contentColor = KBoardTheme.colors.content,
        ) {
            if (page == Page.Emoji) {
                EmojiKeyboard(
                    catalog = catalog,
                    recent = recent,
                    query = query,
                    onSearch = { page = Page.Search },
                    onBack = {
                        if (query.isEmpty()) page = Page.Keys else query = ""
                    },
                    keyboardLabel = keyboardLabel,
                    onKeyboard = openKeys,
                    onSymbols = {
                        query = ""
                        page = Page.Symbols
                    },
                    onKey = onKey,
                )
                return@Surface
            }
            if (page == Page.Clipboard) {
                ClipboardKeyboard(
                    entries = clips,
                    onBack = openKeys,
                    onClear = onClearClips,
                    onDelete = onDeleteClip,
                    onKey = onKey,
                )
                return@Surface
            }
            if (page == Page.Symbols) {
                SymbolKeyboard(
                    recent = recentSymbols,
                    onBack = openEmoji,
                    keyboardLabel = keyboardLabel,
                    onKeyboard = openKeys,
                    onEmoji = openEmoji,
                    onKey = onKey,
                )
                return@Surface
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom)),
                verticalArrangement = Arrangement.spacedBy(5.75.dp),
            ) {
                if (searching) {
                    EmojiSearch(catalog, recent, query, onBack = {
                        query = ""
                        page = Page.Emoji
                    }, onKey = onKey)
                }
                KeyboardToolbar(
                    suggestions = if (searching) emptyList() else suggestions,
                    onSelect = onSelect,
                    onPrioritize = onPrioritize,
                    onEmoji = openEmoji,
                    searching = searching,
                    onClipboard = {
                        query = ""
                        page = Page.Clipboard
                    },
                    onSettings = onSettings,
                )
                when (type) {
                    KeyboardType.Japanese -> JapaneseKeyboardScreen(
                        composing = composing,
                        searching = searching,
                        input = input,
                        openEmoji = openEmoji,
                        onChangeLayout = onChangeLayout,
                        onNumbers = onNumbers,
                    )
                    KeyboardType.UsQwerty -> UsQwertyScreen(
                        searching = searching,
                        input = input,
                        openEmoji = openEmoji,
                        onChangeLayout = onChangeLayout,
                        onReturn = onReturn,
                        conversion = conversion,
                        onToggleConversion = onToggleConversion,
                    )
                }
            }
        }
    }
}

@Preview(widthDp = 411, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(widthDp = 411, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun KeyboardPreview() {
    KBoardTheme { KeyboardScreen(KeyboardType.Japanese) }
}

@Preview(widthDp = 411, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(widthDp = 411, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun UsQwertyPreview() {
    KBoardTheme { KeyboardScreen(KeyboardType.UsQwerty) }
}
