package com.karasu256.kboard.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasu256.kboard.R
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.data.RecentEmoji
import com.karasu256.kboard.features.emoji.EmojiCatalog
import com.karasu256.kboard.ui.components.CategoryFooter
import com.karasu256.kboard.ui.components.CategoryKeyboard
import com.karasu256.kboard.ui.components.CategoryPage
import com.karasu256.kboard.ui.components.CategoryTab
import com.karasu256.kboard.ui.components.EmojiCell
import com.karasu256.kboard.ui.components.rememberEmojiPaint
import com.karasu256.kboard.ui.theme.KBoardTheme

@Composable
internal fun EmojiKeyboard(
    catalog: EmojiCatalog?,
    recent: RecentEmoji,
    query: String,
    onSearch: () -> Unit,
    onBack: () -> Unit,
    keyboardLabel: String,
    onKeyboard: () -> Unit,
    onSymbols: () -> Unit,
    onKey: (Key) -> Unit,
) {
    val colors = KBoardTheme.colors
    val icons = remember {
        with(Icons.Rounded) {
            listOf(AccessTimeFilled, EmojiEmotions, EmojiPeople, EmojiNature, EmojiFoodBeverage,
                EmojiTransportation, EmojiEvents, EmojiObjects, EmojiSymbols, Flag)
        }
    }
    val titles = stringArrayResource(R.array.emoji_categories)
    val paint = rememberEmojiPaint()
    val sections = remember(catalog, recent, query) {
        if (catalog == null) emptyMap()
        else if (query.isNotBlank()) mapOf(0 to catalog.search(query))
        else buildMap {
            val history = catalog.recent(recent)
            if (history.isNotEmpty()) put(0, history)
            putAll(catalog.groups)
        }
    }
    val onEmoji: (String) -> Unit = { onKey(Key.Emoji(it)) }
    CategoryKeyboard(
        tabs = icons.mapIndexed { index, icon -> CategoryTab(icon, titles[index]) },
        sections = sections,
        onBack = onBack,
        cell = { entry, modifier -> EmojiCell(entry, paint, modifier, onEmoji) },
        footer = {
            CategoryFooter(
                page = CategoryPage.Emoji,
                keyboardLabel = keyboardLabel,
                onKeyboard = onKeyboard,
                onSelect = { if (it == CategoryPage.Symbols) onSymbols() },
                onKey = onKey,
            )
        },
        search = {
            Row(
                Modifier.fillMaxSize()
                    .clip(CircleShape).background(colors.chip)
                    .clickable(onClick = onSearch).padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Search, stringResource(R.string.search), Modifier.size(18.dp))
                Text(
                    query.ifEmpty { stringResource(R.string.search) },
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        },
        filter = query,
    )
}
